package lt.pavilonis.classroommonitor.config;

import lt.pavilonis.classroommonitor.generated.WirelessDoorsService;
import org.apache.cxf.jaxws.JaxWsProxyFactoryBean;
import org.apache.cxf.frontend.ClientProxy;
import org.apache.cxf.transport.http.HTTPConduit;
import org.apache.cxf.transports.http.configuration.HTTPClientPolicy;

public final class SoapConfig {

   private SoapConfig() {
   }

   public static WirelessDoorsService createClient(String endpoint) {
      var factory = new JaxWsProxyFactoryBean();
      factory.setAddress(endpoint);
      WirelessDoorsService service = factory.create(WirelessDoorsService.class);
      HTTPConduit conduit = (HTTPConduit) ClientProxy.getClient(service).getConduit();
      var policy = new HTTPClientPolicy();
      policy.setConnectionTimeout(10_000);
      policy.setReceiveTimeout(30_000);
      conduit.setClient(policy);
      return service;
   }
}
