package repair;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import repair.application.RepairService;
import repair.domain.Priority;
import repair.storage.*;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "repair.sla.urgent=4h")
class ConfigTest {
    @Autowired RepairService service;

    @Test
    void overrideUrgentOnly() {
        var urgent = service.create("A", "Noise", Priority.URGENT);
        var normal = service.create("B", "Noise", Priority.NORMAL);
        assertEquals(urgent.receivedAt().plus(Duration.ofHours(4)), urgent.deadline());
        assertEquals(normal.receivedAt().plus(Duration.ofHours(48)), normal.deadline());
    }

    @Test
    void invalidSettingsStopStartup() {
        new ApplicationContextRunner()
                .withUserConfiguration(RepairConfig.class, MemoryTickets.class, MemoryTechnicians.class)
                .withPropertyValues("repair.sla.normal=48h", "repair.sla.urgent=48h")
                .run(context -> assertThat(context.getStartupFailure())
                        .hasRootCauseMessage("Expected 0 < repair.sla.urgent < repair.sla.normal"));
    }
}
