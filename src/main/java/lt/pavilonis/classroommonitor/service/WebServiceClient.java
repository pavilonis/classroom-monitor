package lt.pavilonis.classroommonitor.service;

import javafx.application.Platform;
import javafx.concurrent.Task;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import static org.springframework.http.MediaType.APPLICATION_JSON;

@Service
public class WebServiceClient {

   private static final Logger LOGGER = LoggerFactory.getLogger(WebServiceClient.class);
   private final String uri;
   private final Set<String> levels;
   private final String building;
   private final boolean testMode;
   private final RestClient restClient;

   public WebServiceClient(@Value("${api.uri}") String uri,
                           @Value("${api.levels}") String[] levels,
                           @Value("${api.building}") String building,
                           @Value("${api.auth.username}") String username,
                           @Value("${api.auth.password}") String password,
                           @Value("${api.test-mode}") boolean testMode) {
      this.uri = uri;
      this.levels = Set.of(levels);
      this.building = building;
      this.testMode = testMode;
      this.restClient = createRestClientBuilder(username, password).build();
   }

   public void load(Consumer<ClassroomOccupancy[]> successConsumer, Consumer<Exception> exceptionConsumer) {
      runInBackground(() -> {
         final LocalDateTime start = LocalDateTime.now();

         try {
            final ClassroomOccupancy[] response = testMode
                  ? new TestDataProvider().load()
                  : request(uri);

            LOGGER.info("Request completed [t={}, entries={}]", TimeUtils.duration(start), response.length);
            Platform.runLater(() -> successConsumer.accept(response));

         } catch (Exception e) {
            LOGGER.error("Failed to get REST service response", e);
            Platform.runLater(() -> exceptionConsumer.accept(e));
         }
      });
   }

   private ClassroomOccupancy[] request(String url) {
      URI requestUri = UriComponentsBuilder.fromUriString(url)
            .queryParam("levels", levels)
            .queryParam("building", building)
            .build()
            .toUri();

      LOGGER.info("Making request [uri={}]", requestUri);
      ResponseEntity<ClassroomOccupancy[]> response = restClient.get()
            .uri(requestUri)
            .retrieve()
            .toEntity(ClassroomOccupancy[].class);

      if (response.getStatusCode().is2xxSuccessful()) {
         return response.getBody();
      }

      throw new HttpStatusCodeException(response.getStatusCode()) {
      };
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

   private void runInBackground(Runnable action) {
      new javafx.concurrent.Service<Boolean>() {
         @Override
         protected Task<Boolean> createTask() {
            return new Task<>() {
               @Override
               protected Boolean call() {
                  action.run();
                  return true;
               }
            };
         }
      }.start();
   }
}
