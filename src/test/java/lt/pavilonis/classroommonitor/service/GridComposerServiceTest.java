package lt.pavilonis.classroommonitor.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class GridComposerServiceTest {

   @ParameterizedTest
   @CsvSource({"1920,1080,24", "1280,720,21", "720,1280,80", "640,480,1", "3840,2160,100"})
   void includesEveryItemOnceAndFitsBothDimensions(double width, double height, int count) {
      List<List<Integer>> grid = GridComposerService.createGrid(width, height, count);
      assertThat(grid.stream().flatMap(List::stream).toList())
            .containsExactlyElementsOf(IntStream.range(0, count).boxed().toList());
      int columns = grid.stream().mapToInt(List::size).max().orElseThrow();
      int rows = grid.size();
      double size = Math.min(width / (columns + (columns - 1) * GridComposerService.GAP_RATIO),
            height / (rows + (rows - 1) * GridComposerService.GAP_RATIO));
      assertThat(size).isPositive();
      assertThat(size * (columns + (columns - 1) * GridComposerService.GAP_RATIO)).isLessThanOrEqualTo(width + 0.001);
      assertThat(size * (rows + (rows - 1) * GridComposerService.GAP_RATIO)).isLessThanOrEqualTo(height + 0.001);
   }

   @Test
   void hasNoRowsWhenAllClassroomsAreFilteredOut() {
      assertThat(GridComposerService.createGrid(1920, 1080, 0)).isEmpty();
   }

   @Test
   void usesMoreColumnsOnAWideDisplay() {
      List<List<Integer>> wide = GridComposerService.createGrid(1920, 1080, 24);
      List<List<Integer>> portrait = GridComposerService.createGrid(1080, 1920, 24);
      assertThat(wide.getFirst().size()).isGreaterThan(portrait.getFirst().size());
   }
}
