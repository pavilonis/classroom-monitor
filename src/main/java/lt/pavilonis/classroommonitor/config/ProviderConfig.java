package lt.pavilonis.classroommonitor.config;

import lt.pavilonis.classroommonitor.service.DoorsService;
import lt.pavilonis.classroommonitor.service.MockDoorsService;
import lt.pavilonis.classroommonitor.service.SoapDoorsService;
import lt.pavilonis.classroommonitor.service.WebServiceClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

import java.time.Duration;
import java.util.Locale;

@Configuration
public class ProviderConfig {

   @Bean
   public DoorsService doorsService(Environment environment) {
      String source = source(environment);
      if (environment.getProperty("api.test-mode", Boolean.class, false)) {
         return new MockDoorsService();
      }
      return switch (source) {
         case "rest" -> new WebServiceClient(
               environment.getRequiredProperty("api.uri"),
               environment.getRequiredProperty("api.levels").split(","),
               environment.getRequiredProperty("api.building"),
               environment.getRequiredProperty("api.auth.username"),
               environment.getRequiredProperty("api.auth.password"));
         case "soap" -> new SoapDoorsService(
               environment.getRequiredProperty("soap.username"),
               environment.getRequiredProperty("soap.password"),
               SoapConfig.createClient(environment.getRequiredProperty("soap.endpoint.url")));
         default -> throw new IllegalStateException("Unsupported data source: " + source);
      };
   }

   @Bean
   public Duration pollInterval(Environment environment) {
      if (environment.containsProperty("api.request.interval")) {
         throw new IllegalArgumentException(
               "Replace api.request.interval with poll.interval.seconds: "
                     + "convert old REST milliseconds to seconds; SOAP values already used seconds.");
      }
      Duration interval = Duration.ofSeconds(environment.getProperty("poll.interval.seconds", Long.class, 5L));
      if (interval.compareTo(Duration.ofSeconds(1)) < 0) {
         throw new IllegalArgumentException("Poll interval must be at least one second");
      }
      return interval;
   }

   private String source(Environment environment) {
      String source = environment.getProperty("data.source", "rest").trim().toLowerCase(Locale.ROOT);
      if (!source.equals("rest") && !source.equals("soap")) {
         throw new IllegalArgumentException("data.source must be rest or soap");
      }
      return source;
   }
}
