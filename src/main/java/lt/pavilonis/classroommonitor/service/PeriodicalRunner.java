package lt.pavilonis.classroommonitor.service;

import javafx.application.Platform;
import lt.pavilonis.classroommonitor.dto.ClassroomOccupancy;
import lt.pavilonis.classroommonitor.ui.Footer;
import lt.pavilonis.classroommonitor.ui.MainView;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class PeriodicalRunner {

   private static final Logger LOGGER = LoggerFactory.getLogger(PeriodicalRunner.class);
   private final DoorsService doorsService;
   private final MainView view;
   private final Footer footer;
   private final Duration pollInterval;
   private final Set<String> exclusions;
   private final AtomicBoolean busy = new AtomicBoolean();
   private volatile boolean started;
   private volatile Instant updateFinished = Instant.now();

   public PeriodicalRunner(DoorsService doorsService, MainView view, Footer footer, Duration pollInterval,
                           @Value("${screen.classrooms.exclusions:}") Set<String> exclusions) {
      this.doorsService = doorsService;
      this.view = view;
      this.footer = footer;
      this.pollInterval = pollInterval;
      this.exclusions = exclusions;
   }

   public void start() {
      started = true;
   }

   @Scheduled(fixedDelayString = "#{@pollInterval.toMillis()}", initialDelay = 1000)
   public void refreshDoorsStatuses() {
      if (!started || !busy.compareAndSet(false, true)) {
         return;
      }
      Platform.runLater(() -> {
         view.clearWarnings();
         footer.updateProgress(0.15, true);
      });
      try {
         List<ClassroomOccupancy> doors = doorsService.fetchDoors();
         if (doors.isEmpty()) {
            throw new IllegalStateException("Empty doors response");
         }
         List<ClassroomOccupancy> filtered = doors.stream()
               .filter(door -> !isExcluded(door.getName()))
               .toList();
         Platform.runLater(() -> view.update(filtered));
         LOGGER.info("Request completed [entries={}]", filtered.size());
      } catch (Exception exception) {
         LOGGER.error("Could not refresh classrooms", exception);
         Platform.runLater(() -> view.displayWarning(exception));
      } finally {
         updateFinished = Instant.now();
         busy.set(false);
      }
   }

   @Scheduled(cron = "${api.request.status-update.cron:-}")
   public void forceDoorsStatusUpdate() {
      if (!started || !(doorsService instanceof DoorStatusUpdater updater) || !busy.compareAndSet(false, true)) {
         return;
      }
      try {
         updater.updateStatuses(progress -> Platform.runLater(() -> footer.updateProgress(progress, true)));
      } catch (Exception exception) {
         LOGGER.error("Could not update door statuses", exception);
         Platform.runLater(() -> view.displayWarning(exception));
      } finally {
         updateFinished = Instant.now();
         busy.set(false);
      }
   }

   @Scheduled(fixedRate = 100)
   public void updatePauseProgress() {
      if (started && !busy.get()) {
         double progress = Duration.between(updateFinished, Instant.now()).toMillis() / (double) pollInterval.toMillis();
         Platform.runLater(() -> footer.updateProgress(Math.min(1, progress), false));
      }
   }

   private boolean isExcluded(String name) {
      if (name == null || name.isBlank()) {
         return true;
      }
      String lowerCaseName = name.toLowerCase(Locale.ROOT);
      return exclusions.stream().filter(exclusion -> !exclusion.isBlank())
            .anyMatch(exclusion -> lowerCaseName.contains(exclusion.trim().toLowerCase(Locale.ROOT)));
   }
}
