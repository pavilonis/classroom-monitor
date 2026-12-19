package lt.pavilonis.classroommonitor.service;

import lt.pavilonis.classroommonitor.dto.ClassroomOccupancy;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import static org.springframework.http.MediaType.APPLICATION_JSON;

public class WebServiceClient implements DoorsService {

   private final URI uri;
   private final RestClient restClient;

   public WebServiceClient(String uri, String[] levels, String building, String username, String password) {
      this(uri, levels, building, createRestClientBuilder(username, password).build());
   }

   WebServiceClient(String uri, String[] levels, String building, RestClient restClient) {
      this.uri = UriComponentsBuilder.fromUriString(uri)
            .queryParam("levels", Arrays.asList(levels))
            .queryParam("building", building)
            .build().encode().toUri();
      this.restClient = restClient;
   }

   @Override
   public List<ClassroomOccupancy> fetchDoors() {
      RestClassroomOccupancy[] response = restClient.get().uri(uri).retrieve().body(RestClassroomOccupancy[].class);
      if (response == null) {
         throw new IllegalStateException("Empty classroom response");
      }
      return Arrays.stream(response)
            .sorted(Comparator.comparingInt(RestClassroomOccupancy::getClassroomNumber))
            .map(item -> new ClassroomOccupancy(
                  formatNumber(item.getClassroomNumber()), item.isOccupied(), item.getDateTime()))
            .toList();
   }

   private static String formatNumber(int number) {
      return number < 100 ? "0" + number : String.valueOf(number);
   }

   static RestClient.Builder createRestClientBuilder(String username, String password) {
      return RestClient.builder()
            .configureMessageConverters(converters -> converters.disableDefaults()
                  .withJsonConverter(new JacksonJsonHttpMessageConverter()))
            .defaultHeaders(headers -> {
               headers.setBasicAuth(username, password);
               headers.setAccept(List.of(APPLICATION_JSON));
            });
   }
}
