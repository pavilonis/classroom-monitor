package lt.pavilonis.classroommonitor.service;

import java.util.function.Consumer;

public interface DoorStatusUpdater {

   void updateStatuses(Consumer<Double> progressConsumer);
}
