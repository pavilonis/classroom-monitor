package lt.pavilonis.classroommonitor.service;

import java.util.ArrayList;
import java.util.List;

public final class GridComposerService {

   public static final double GAP_RATIO = 0.08;

   private GridComposerService() {
   }

   public static List<List<Integer>> createGrid(double width, double height, int count) {
      if (count < 0 || !Double.isFinite(width) || !Double.isFinite(height) || width <= 0 || height <= 0) {
         throw new IllegalArgumentException("Grid dimensions must be positive and item count nonnegative");
      }
      if (count == 0) {
         return List.of();
      }
      int bestColumns = 1;
      double bestSize = 0;
      for (int columns = 1; columns <= count; columns++) {
         int rows = (int) Math.ceil(count / (double) columns);
         double size = Math.min(width / (columns + (columns - 1) * GAP_RATIO),
               height / (rows + (rows - 1) * GAP_RATIO));
         if (size > bestSize) {
            bestSize = size;
            bestColumns = columns;
         }
      }
      List<List<Integer>> grid = new ArrayList<>();
      for (int index = 0; index < count;) {
         List<Integer> row = new ArrayList<>();
         for (int column = 0; column < bestColumns && index < count; column++) {
            row.add(index++);
         }
         grid.add(row);
      }
      return grid;
   }
}
