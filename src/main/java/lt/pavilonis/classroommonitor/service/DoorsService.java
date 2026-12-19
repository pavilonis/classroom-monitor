package lt.pavilonis.classroommonitor.service;

import lt.pavilonis.classroommonitor.dto.ClassroomOccupancy;

import java.util.List;

public interface DoorsService {

   List<ClassroomOccupancy> fetchDoors();
}
