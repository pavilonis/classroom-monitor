package lt.pavilonis.classroommonitor.dto;

import java.time.LocalDateTime;

public class ClassroomOccupancy {

   private final String name;
   private final boolean occupied;
   private final LocalDateTime dateTime;

   public ClassroomOccupancy(String name, boolean occupied, LocalDateTime dateTime) {
      this.name = name;
      this.occupied = occupied;
      this.dateTime = dateTime;
   }

   public String getName() {
      return name;
   }

   public boolean isOccupied() {
      return occupied;
   }

   public LocalDateTime getDateTime() {
      return dateTime;
   }
}
