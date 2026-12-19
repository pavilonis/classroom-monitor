package lt.pavilonis.classroommonitor.service;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;

@JsonIgnoreProperties(ignoreUnknown = true)
public class RestClassroomOccupancy {

   private final LocalDateTime dateTime;
   private final int classroomNumber;
   private final boolean occupied;

   public RestClassroomOccupancy(@JsonProperty("dateTime") LocalDateTime dateTime,
                                 @JsonProperty("occupied") boolean occupied,
                                 @JsonProperty("classroomNumber") int classroomNumber) {

      this.dateTime = dateTime;
      this.classroomNumber = classroomNumber;
      this.occupied = occupied;
   }

   public boolean isOccupied() {
      return occupied;
   }

   public int getClassroomNumber() {
      return classroomNumber;
   }

   public LocalDateTime getDateTime() {
      return dateTime;
   }
}
