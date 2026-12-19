package lt.pavilonis.classroommonitor.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.StringUtils;

public class NumberUtils {

   private static final Logger log = LoggerFactory.getLogger(NumberUtils.class);

   private static final String CLASS_NUMBER_UNKNOWN = "-1";

   public static String extractNumber(String classroomName) {
      if (!StringUtils.hasText(classroomName)) {
         log.error("Could not extract number from classroom name: " + classroomName);
         return CLASS_NUMBER_UNKNOWN;
      }
      if (classroomName.length() <= 4) {
         return classroomName.trim();
      }
      return classroomName.substring(0, 4).trim();
   }

}
