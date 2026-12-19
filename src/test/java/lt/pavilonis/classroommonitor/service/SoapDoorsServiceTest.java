package lt.pavilonis.classroommonitor.service;

import com.sun.net.httpserver.HttpServer;
import lt.pavilonis.classroommonitor.config.SoapConfig;
import lt.pavilonis.classroommonitor.dto.ClassroomOccupancy;
import lt.pavilonis.classroommonitor.generated.WirelessDoorsService;
import org.apache.cxf.frontend.ClientProxy;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class SoapDoorsServiceTest {

   @Test
   void readsSoapResponseAndTracksOccupancyAcrossPolls() throws Exception {
      var state = new AtomicReference<>("PASSAGE");
      var request = new AtomicReference<String>();
      HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
      server.createContext("/doors", exchange -> {
         request.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
         String response = """
               <s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/">
                 <s:Body><d:doorGetAllResponse xmlns:d="http://soap.ws.ts1000.tesa.es/">
                   <operationResultAssignedRFModules>
                     <type>RESULT_OK</type><recordCount>1</recordCount>
                     <wirelessDoor>
                       <doorId>7</doorId><doorName>101 Room</doorName>
                       <doorStateInfo><state>%s</state></doorStateInfo>
                     </wirelessDoor>
                   </operationResultAssignedRFModules>
                 </d:doorGetAllResponse></s:Body>
               </s:Envelope>
               """.formatted(state.get());
         byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
         exchange.getResponseHeaders().set("Content-Type", "text/xml; charset=UTF-8");
         exchange.sendResponseHeaders(200, bytes.length);
         try (exchange) {
            exchange.getResponseBody().write(bytes);
         }
      });
      server.start();
      WirelessDoorsService client = null;
      try {
         client = SoapConfig.createClient("http://127.0.0.1:" + server.getAddress().getPort() + "/doors");
         var service = new SoapDoorsService("test-user", "test-password", client);
         List<ClassroomOccupancy> first = service.fetchDoors();
         assertThat(first).singleElement().satisfies(door -> {
            assertThat(door.getName()).isEqualTo("101");
            assertThat(door.isOccupied()).isTrue();
            assertThat(door.getDateTime()).isNotNull();
         });
         assertThat(request.get()).contains("test-user", "test-password", "doorGetAll");
         LocalDateTime occupiedSince = first.getFirst().getDateTime();
         assertThat(service.fetchDoors().getFirst().getDateTime()).isEqualTo(occupiedSince);
         state.set("CARD");
         assertThat(service.fetchDoors()).singleElement().satisfies(door -> {
            assertThat(door.isOccupied()).isFalse();
            assertThat(door.getDateTime()).isNull();
         });
         state.set("PASSAGE");
         assertThat(service.fetchDoors().getFirst().getDateTime()).isAfterOrEqualTo(occupiedSince);
      } finally {
         if (client != null) {
            ClientProxy.getClient(client).destroy();
         }
         server.stop(0);
      }
   }
}
