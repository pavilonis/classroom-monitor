package lt.pavilonis.classroommonitor.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import lt.pavilonis.classroommonitor.dto.ClassroomOccupancy;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.Month;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Random;
import java.util.stream.IntStream;

public class MockDoorsService implements DoorsService {

   private static final Logger log = LoggerFactory.getLogger(MockDoorsService.class);

   private static final Random RANDOM = new Random();

   public MockDoorsService() {
      log.info("Using {}", this.getClass().getSimpleName());
   }

   @Override
   public List<ClassroomOccupancy> fetchDoors() {
      return IntStream.range(0, 80)
            .map(i -> 100 + i)
            .mapToObj(String::valueOf)
            .map(number -> new ClassroomOccupancy(number, randomBoolean(), randomLocalDateTime()))
            .toList();
   }

      private LocalDateTime randomLocalDateTime() {
      LocalDate start = LocalDate.of(1970, Month.JANUARY, 1);
      long days = ChronoUnit.DAYS.between(start, LocalDate.now());
      LocalDate randomDate = start.plusDays(RANDOM.nextInt((int) days + 1));
      LocalTime randomTime = LocalTime.MIN.plusMinutes(randomInt(480, 1250));
      return randomDate.atTime(randomTime);
   }

   private boolean randomBoolean() {
      return randomInt(1, 3) == 1;
   }

   public int randomInt(int min, int max) {
      return RANDOM.nextInt(max - min) + min;
   }
}
