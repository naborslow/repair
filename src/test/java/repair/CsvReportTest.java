package repair;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import repair.application.Workload;
import repair.storage.CsvReport;
import java.io.IOException;
import java.nio.file.*;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static repair.domain.Status.*;

class CsvReportTest {
    @Test
    void keepsLastReport(@TempDir Path directory) throws IOException {
        var counts = Map.of(RECEIVED, 2L, IN_PROGRESS, 1L, READY, 0L, ISSUED, 0L);
        new CsvReport(directory).write(new Workload(counts, 1));
        var broken = new CsvReport(directory) {
            @Override
            protected void publish(Path temp) throws IOException {
                throw new AtomicMoveNotSupportedException(temp.toString(), "workload.csv", "Test");
            }
        };
        assertThrows(AtomicMoveNotSupportedException.class, () -> broken.write(new Workload(counts, 0)));
        assertEquals("RECEIVED,IN_PROGRESS,READY,ISSUED,overdueCount\n2,1,0,0,1\n",
                Files.readString(directory.resolve("workload.csv")));
    }
}
