package lt.pavilonis.classroommonitor;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import lt.pavilonis.classroommonitor.service.PeriodicalRunner;
import lt.pavilonis.classroommonitor.ui.MainView;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;

public final class JavaFxApp extends Application {

   private static final Logger LOGGER = LoggerFactory.getLogger(JavaFxApp.class);
   private ConfigurableApplicationContext context;

   @Override
   public void start(Stage stage) {
      try {
         // UI beans must be created on the JavaFX application thread.
         context = SpringApplication.run(ClassroomMonitorApplication.class,
               getParameters().getRaw().toArray(String[]::new));
         var rootPane = new StackPane(context.getBean(MainView.class));
         var scene = new Scene(rootPane, 1280, 720, Color.WHITE);
         scene.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
               Platform.exit();
            }
         });
         stage.setScene(scene);
         stage.setMaximized(true);
         stage.show();
         context.getBean(PeriodicalRunner.class).start();
      } catch (Exception exception) {
         LOGGER.error("Could not start JavaFX app", exception);
         if (context != null) {
            context.close();
         }
         Platform.exit();
         throw exception;
      }
   }

   @Override
   public void stop() {
      if (context != null) {
         context.close();
      }
   }
}
