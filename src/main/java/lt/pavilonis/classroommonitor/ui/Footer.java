package lt.pavilonis.classroommonitor.ui;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.info.BuildProperties;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneId;

@Component
public final class Footer extends HBox {

   private final ProgressBar progressBar = new ProgressBar(0);

   Footer(ObjectProvider<BuildProperties> buildProperties, MessageSource messages) {
      setSpacing(10);
      HBox.setHgrow(progressBar, Priority.ALWAYS);
      progressBar.setMaxWidth(Double.MAX_VALUE);
      getChildren().addAll(createVersionLabel(buildProperties.getIfAvailable(), messages), progressBar);
      setAlignment(Pos.CENTER_LEFT);
   }

   public void updateProgress(double progress, boolean busy) {
      progressBar.setProgress(progress);
      progressBar.setStyle(busy ? "-fx-accent: rgba(255, 0, 0, .66);" : "-fx-accent: rgba(0, 255, 0, .66);");
   }

   private Label createVersionLabel(BuildProperties buildProperties, MessageSource messages) {
      if (buildProperties == null || buildProperties.getVersion() == null || buildProperties.getTime() == null) {
         return new Label(messages.getMessage("Footer.development", null, null));
      }
      Object[] parameters = {
            buildProperties.getVersion(), LocalDate.ofInstant(buildProperties.getTime(), ZoneId.systemDefault())
      };
      return new Label(messages.getMessage("Footer.version", parameters, null));
   }
}
