package lt.pavilonis.classroommonitor;

import javafx.application.Application;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.PropertySource;
import org.springframework.context.support.ReloadableResourceBundleMessageSource;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.util.Locale;

@SpringBootApplication
@EnableScheduling
@PropertySource(value = "file:${propertiesLocation:app.properties}", encoding = "UTF-8")
public class ClassroomMonitorApplication {

   static void main(String[] args) {
      Application.launch(JavaFxApp.class, args);
   }

   @Bean
   public MessageSource messageSource() {
      var messages = new ReloadableResourceBundleMessageSource();
      messages.setUseCodeAsDefaultMessage(true);
      messages.setBasename("classpath:lang/messages");
      messages.setCacheSeconds(0);
      messages.setDefaultEncoding("UTF-8");
      messages.setDefaultLocale(Locale.forLanguageTag("lt"));
      return messages;
   }
}
