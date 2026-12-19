package lt.pavilonis.classroommonitor.config;

import lt.pavilonis.classroommonitor.service.MockDoorsService;
import lt.pavilonis.classroommonitor.service.SoapDoorsService;
import lt.pavilonis.classroommonitor.service.WebServiceClient;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.core.convert.ConversionFailedException;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class ProviderConfigTest {

   private final ProviderConfig config = new ProviderConfig();

   @Test
   void defaultsToRestWithoutRequiringSoapSettings() {
      var environment = new MockEnvironment()
            .withProperty("api.uri", "http://localhost")
            .withProperty("api.levels", "1")
            .withProperty("api.building", "school")
            .withProperty("api.auth.username", "test-user")
            .withProperty("api.auth.password", "test-password");
      assertThat(config.doorsService(environment)).isInstanceOf(WebServiceClient.class);
      assertThat(config.pollInterval(environment)).isEqualTo(Duration.ofSeconds(5));
   }

   @Test
   void selectsSoapWithoutRequiringRestSettings() {
      var environment = new MockEnvironment()
            .withProperty("data.source", "soap")
            .withProperty("soap.endpoint.url", "http://localhost:1")
            .withProperty("soap.username", "test-user")
            .withProperty("soap.password", "test-password");
      assertThat(config.doorsService(environment)).isInstanceOf(SoapDoorsService.class);
   }

   @Test
   void testModeRequiresNoServiceSettings() {
      for (String source : new String[]{"rest", "soap"}) {
         var environment = new MockEnvironment()
               .withProperty("data.source", source).withProperty("api.test-mode", "TRUE");
         assertThat(config.doorsService(environment)).isInstanceOf(MockDoorsService.class);
      }
   }

   @Test
   void usesSecondsAndTheSameDefaultForBothSources() {
      for (String source : new String[]{"rest", "soap"}) {
         var environment = new MockEnvironment().withProperty("data.source", source);
         assertThat(config.pollInterval(environment)).isEqualTo(Duration.ofSeconds(5));
         environment.withProperty("poll.interval.seconds", "10");
         assertThat(config.pollInterval(environment)).isEqualTo(Duration.ofSeconds(10));
      }
   }

   @Test
   void rejectsLegacyIntervalEvenWhenTheNewPropertyIsPresent() {
      var environment = new MockEnvironment().withProperty("api.request.interval", "5000");
      assertThatIllegalArgumentException().isThrownBy(() -> config.pollInterval(environment))
            .withMessageContaining("Replace api.request.interval with poll.interval.seconds");
      environment.withProperty("poll.interval.seconds", "5");
      assertThatIllegalArgumentException().isThrownBy(() -> config.pollInterval(environment))
            .withMessageContaining("Replace api.request.interval with poll.interval.seconds");
   }

   @Test
   void rejectsInvalidSourceEvenInTestModeAndTooShortIntervals() {
      var environment = new MockEnvironment().withProperty("data.source", "typo")
            .withProperty("api.test-mode", "true");
      assertThatIllegalArgumentException().isThrownBy(() -> config.doorsService(environment));
      environment.withProperty("data.source", "rest").withProperty("poll.interval.seconds", "0");
      assertThatIllegalArgumentException().isThrownBy(() -> config.pollInterval(environment));
      environment.withProperty("poll.interval.seconds", "-1");
      assertThatIllegalArgumentException().isThrownBy(() -> config.pollInterval(environment));
      environment.withProperty("poll.interval.seconds", "1.5");
      assertThatExceptionOfType(ConversionFailedException.class).isThrownBy(() -> config.pollInterval(environment));
   }
}
