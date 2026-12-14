package repair.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import repair.application.Workload;
import repair.domain.Status;
import java.io.IOException;
import java.nio.file.*;

@Component
public class CsvReport {
    private final Path directory;

    public CsvReport(@Value("${repair.report-directory}") Path directory) {
        this.directory = directory;
    }

    public void write(Workload report) throws IOException {
        var counts = report.byStatus();
        String csv = "RECEIVED,IN_PROGRESS,READY,ISSUED,overdueCount\n"
                + counts.get(Status.RECEIVED) + "," + counts.get(Status.IN_PROGRESS) + ","
                + counts.get(Status.READY) + "," + counts.get(Status.ISSUED) + ","
                + report.overdueCount() + "\n";

        Files.createDirectories(directory);
        Path temp = Files.createTempFile(directory, "workload-", ".tmp");
        try {
            Files.writeString(temp, csv);
            publish(temp);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    protected void publish(Path temp) throws IOException {
        Files.move(temp, directory.resolve("workload.csv"),
                StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
    }
}
