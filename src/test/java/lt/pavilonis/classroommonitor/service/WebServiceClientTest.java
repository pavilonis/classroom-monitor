package lt.pavilonis.classroommonitor.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class WebServiceClientTest {

   private RestClient rest;
   private MockRestServiceServer server;

   @BeforeEach
   void setUp() {
      RestClient.Builder builder = WebServiceClient.createRestClientBuilder("test-user", "test-password");
      server = MockRestServiceServer.bindTo(builder).build();
      rest = builder.build();
   }

   @Test
   void readsClassroomResponseAndSendsAuthenticationHeaders() {
      var expectedHeaders = new HttpHeaders();
      expectedHeaders.setBasicAuth("test-user", "test-password");

      server.expect(requestTo("http://localhost/classrooms"))
            .andExpect(header(HttpHeaders.AUTHORIZATION, expectedHeaders.getFirst(HttpHeaders.AUTHORIZATION)))
            .andExpect(header(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE))
            .andRespond(withSuccess("""
                  [{"dateTime":"2026-12-19T10:15:30","occupied":true,"classroomNumber":101,"extraField":"ignored"}]
                  """, MediaType.APPLICATION_JSON));

      ClassroomOccupancy[] result = rest.get()
            .uri("http://localhost/classrooms")
            .retrieve()
            .body(ClassroomOccupancy[].class);

      assertThat(result).singleElement().satisfies(classroom -> {
         assertThat(classroom.getClassroomNumber()).isEqualTo(101);
         assertThat(classroom.isOccupied()).isTrue();
         assertThat(classroom.getDateTime()).isEqualTo(LocalDateTime.of(2026, 12, 19, 10, 15, 30));
      });
      server.verify();
   }

   @ParameterizedTest
   @EnumSource(value = HttpStatus.class, names = {"UNAUTHORIZED", "SERVICE_UNAVAILABLE"})
   void reportsHttpErrors(HttpStatus status) {
      server.expect(requestTo("http://localhost/classrooms"))
            .andRespond(withStatus(status));

      assertThatExceptionOfType(RestClientResponseException.class)
            .isThrownBy(() -> rest.get()
                  .uri("http://localhost/classrooms")
                  .retrieve()
                  .body(ClassroomOccupancy[].class))
            .satisfies(exception -> assertThat(exception.getStatusCode()).isEqualTo(status));
      server.verify();
   }
}
