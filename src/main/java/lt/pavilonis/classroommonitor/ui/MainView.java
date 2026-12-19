package lt.pavilonis.classroommonitor.ui;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import javafx.collections.ObservableList;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.Border;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.BorderStroke;
import javafx.scene.layout.BorderStrokeStyle;
import javafx.scene.layout.BorderWidths;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import lt.pavilonis.classroommonitor.dto.ClassroomOccupancy;
import lt.pavilonis.classroommonitor.service.GridComposerService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static lt.pavilonis.classroommonitor.util.LabelUtils.createLabel;

@Component
public final class MainView extends BorderPane {

   private static final Logger log = LoggerFactory.getLogger(MainView.class);

   private static final double CONTENT_TO_PADDING_RATIO = 0.9;
   private static final double GAP_TO_NODE_WIDTH_RATIO = GridComposerService.GAP_RATIO;
   private static final double FONT_TO_NODE_WIDTH_RATIO = 0.35;
   private static final double FONT_SMALL_TO_NODE_WIDTH_RATIO = 0.25;
   private static final Color RED = Color.web("rgba(255, 0, 0, .66)", 1);
   private static final Color GREEN = Color.web("rgba(0, 255, 0, .66)", 1);
   private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

   private final String messageOccupied;
   private final String messageFree;
   private final int classroomLimit;
   private final StackPane content = new StackPane();
   private List<ClassroomOccupancy> displayItems = List.of();

   public MainView(MessageSource messages, Footer footer, Header header,
                   @Value("${screen.classrooms.limit:24}") int classroomLimit) {

      if (classroomLimit < 1) {
         throw new IllegalArgumentException("screen.classrooms.limit must be positive");
      }
      this.classroomLimit = classroomLimit;
      this.messageOccupied = messages.getMessage("MainView.occupied", null, null);
      this.messageFree = messages.getMessage("MainView.free", null, null);

      setTop(header);
      setBottom(footer);
      content.setMinSize(0, 0);
      setCenter(content);
      content.widthProperty().addListener((observable, oldValue, newValue) -> render());
      content.heightProperty().addListener((observable, oldValue, newValue) -> render());
   }

   public void update(List<ClassroomOccupancy> items) {

      displayItems = items.stream()
            .limit(classroomLimit)
            .toList();

      if (displayItems.size() < items.size()) {
         log.warn("Displaying only {}/{} classes because of configured limit", displayItems.size(), items.size());
      }

      render();
   }

   private void render() {
      double width = content.getWidth() * CONTENT_TO_PADDING_RATIO;
      double height = content.getHeight() * CONTENT_TO_PADDING_RATIO;
      if (displayItems.isEmpty() || width <= 0 || height <= 0) {
         content.getChildren().clear();
         return;
      }
      List<List<Integer>> gridModel = GridComposerService.createGrid(width, height, displayItems.size());
      int longestRowSize = gridModel.stream().mapToInt(List::size).max().orElse(1);

      int itemIndex = 0;

      double nodeWidth = Math.min(
            width / (longestRowSize + (longestRowSize - 1) * GAP_TO_NODE_WIDTH_RATIO),
            height / (gridModel.size() + (gridModel.size() - 1) * GAP_TO_NODE_WIDTH_RATIO));

      GridPane grid = new GridPane();
      double gap = nodeWidth * GAP_TO_NODE_WIDTH_RATIO;
      grid.setHgap(gap);
      grid.setVgap(gap);
      grid.setAlignment(Pos.CENTER);

      for (int rowIndex = 0; rowIndex < gridModel.size(); rowIndex++) {
         List<Integer> row = gridModel.get(rowIndex);

         for (int columnIndex = 0; columnIndex < row.size(); columnIndex++) {
            ClassroomOccupancy classroomOccupancy = displayItems.get(itemIndex++);
            ClassroomNode node = createNode(classroomOccupancy, nodeWidth);
            grid.add(node, columnIndex, rowIndex);
         }
      }

      content.getChildren().setAll(grid);
   }

   private ClassroomNode createNode(ClassroomOccupancy classroom, double nodeWidth) {
      ClassroomNode boxNode = new ClassroomNode(nodeWidth);
      ObservableList<Node> contents = boxNode.getChildren();
      contents.clear();

      double fontSize = nodeWidth * FONT_TO_NODE_WIDTH_RATIO;
      double fontSizeSmall = nodeWidth * FONT_SMALL_TO_NODE_WIDTH_RATIO;

      Node labelClassroomNumber = createLabel(classroom.getName(), fontSize);
      var radius = new CornerRadii(nodeWidth * 0.13);
      var stroke = new BorderStroke(Color.BLACK, BorderStrokeStyle.SOLID, radius, new BorderWidths(nodeWidth * 0.018));
      boxNode.setBorder(new Border(stroke));

      if (classroom.isOccupied()) {
         boxNode.setBackground(new Background(new BackgroundFill(RED, radius, null)));

         LocalDateTime occupancyPeriodStart = classroom.getDateTime();
         String time = occupancyPeriodStart == null ? "" : TIME_FORMAT.format(occupancyPeriodStart);

         Node labelTime = createLabel(time, fontSizeSmall);
         Node labelState = createLabel(messageOccupied, fontSizeSmall);

         contents.addAll(labelTime, labelClassroomNumber, labelState);

      } else {
         boxNode.setBackground(new Background(new BackgroundFill(GREEN, radius, null)));

         Node labelState = createLabel(messageFree, fontSizeSmall);
         contents.addAll(createLabel("", fontSizeSmall), labelClassroomNumber, labelState);
      }

      return boxNode;
   }

   public void displayWarning(Exception exception) {
      var warningBox = new WarningBox(extractMessage(exception));

      warningBox.setOnMouseClicked(click -> getElements().remove(warningBox));
      getElements().add(warningBox);
   }

   private String extractMessage(Exception e) {
      if (e instanceof HttpClientErrorException) {
         return "Unexpected HTTP response code: " + ((HttpClientErrorException) e).getStatusCode();

      } else if (e instanceof ResourceAccessException) {
         return "Could not access resource: " + (e.getCause() == null ? e.getMessage() : e.getCause().getMessage());

      } else {
         return "Unknown error: " + (e == null ? "" : e.getMessage());
      }
   }

   public void clearWarnings() {
      List<Node> elements = getElements();
      if (!elements.isEmpty()) {
         elements.removeIf(child -> child instanceof WarningBox);
      }
   }

   private List<Node> getElements() {
      StackPane rootPane = (StackPane) getParent();
      return rootPane == null ? List.of() : rootPane.getChildren();
   }
}
