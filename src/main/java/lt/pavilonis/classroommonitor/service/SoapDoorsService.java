package lt.pavilonis.classroommonitor.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import lt.pavilonis.classroommonitor.dto.ClassroomOccupancy;
import lt.pavilonis.classroommonitor.generated.StateType;
import lt.pavilonis.classroommonitor.generated.WirelessDoor;
import lt.pavilonis.classroommonitor.generated.WirelessDoorsService;
import lt.pavilonis.classroommonitor.generated.WirelessResultDoorList;
import lt.pavilonis.classroommonitor.util.TimeUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

import static lt.pavilonis.classroommonitor.util.NumberUtils.extractNumber;

public class SoapDoorsService implements DoorsService, DoorStatusUpdater {

   private static final Logger log = LoggerFactory.getLogger(SoapDoorsService.class);

   private final Map<String, LocalDateTime> occupancyStartTimes = new ConcurrentHashMap<>();
   private final String username;
   private final String password;
   private final WirelessDoorsService soapService;

   public SoapDoorsService(String username,
                           String password,
                           WirelessDoorsService soapService) {
      this.username = username;
      this.password = password;
      this.soapService = soapService;
      log.info("Using {}", this.getClass().getSimpleName());
   }

   @Override
   public void updateStatuses(Consumer<Double> progressConsumer) {
      LocalDateTime start = LocalDateTime.now();
      log.info("Starting doors status update");
      List<WirelessDoor> doors = requestDoors();

      int counter = 0;
      int successCounter = 0;
      for (WirelessDoor door : doors) {
         try {
            LocalDateTime doorUpdateStart = LocalDateTime.now();
            soapService.doorUpdate(username, password, door.getDoorId(), door.getDoorName());
            successCounter++;
            log.info("{}/{} door {} updated in {}",
                  counter + 1, doors.size(), door.getDoorName(), TimeUtils.duration(doorUpdateStart));

         } catch (Exception e) {
            log.error("Could not update door {}", door.getDoorName(), e);

         } finally {
            progressConsumer.accept(++counter / (double) doors.size());
         }
      }
      log.info("Updated {}/{} doors in {}", successCounter, doors.size(), TimeUtils.duration(start));

      log.info("Request completed [entries={}, t={}]", doors.size(), TimeUtils.duration(start));
   }

   private List<WirelessDoor> requestDoors() {
      LocalDateTime start = LocalDateTime.now();
      WirelessResultDoorList doorList = soapService.doorGetAll(username, password);
      List<WirelessDoor> doors = doorList.getWirelessDoor();

      if (doors.isEmpty()) {
         log.warn("Received empty doors response in {}. " +
               "This can happen because of incorrect service username/password", TimeUtils.duration(start));
      } else  {
         log.info("Received {} doors in {}", doors.size(), TimeUtils.duration(start));
      }
      return doors;
   }

   @Override
   public List<ClassroomOccupancy> fetchDoors() {
      log.info("Fetching updated doors");
      List<ClassroomOccupancy> result = new ArrayList<>();
      List<WirelessDoor> updatedDoors = requestDoors();

      for (WirelessDoor door : updatedDoors) {
         ClassroomOccupancy occupancy = createClassroomOccupancy(door);
         result.add(occupancy);
      }
      log.info("Updated doors fetching: FINISHED");
      result.sort(java.util.Comparator.comparing(ClassroomOccupancy::getName));
      return result;
   }

   private ClassroomOccupancy createClassroomOccupancy(WirelessDoor door) {
      if (door.getDoorStateInfo() == null || door.getDoorStateInfo().getState() == null) {
         throw new IllegalStateException("Missing state for door " + door.getDoorId());
      }
      boolean occupied = door.getDoorStateInfo().getState() == StateType.PASSAGE;
      String doorName = door.getDoorName();
      String label = extractNumber(doorName);
      LocalDateTime occupancyStartTime = resolveOccupancyStartTime(String.valueOf(door.getDoorId()), occupied);

      return new ClassroomOccupancy(label, occupied, occupancyStartTime);
   }

   private synchronized LocalDateTime resolveOccupancyStartTime(String doorName, boolean occupied) {
      boolean known = occupancyStartTimes.containsKey(doorName);
      LocalDateTime now = LocalDateTime.now();

      if (occupied) {
         if (!known) {
            occupancyStartTimes.put(doorName, now);
         }
         return occupancyStartTimes.get(doorName);

      }

      if (known) {
         occupancyStartTimes.remove(doorName);
      }
      return null;
   }
}
