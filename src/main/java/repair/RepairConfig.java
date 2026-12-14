package repair;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.context.properties.*;
import org.springframework.context.annotation.*;
import repair.application.*;
import repair.domain.*;
import java.time.*;

@Configuration
@EnableConfigurationProperties(RepairConfig.Sla.class)
public class RepairConfig {
    @ConfigurationProperties("repair.sla")
    public record Sla(Duration normal, Duration urgent) {
        public Sla {
            if (normal == null || urgent == null || !urgent.isPositive() || normal.compareTo(urgent) <= 0) {
                throw new IllegalArgumentException("Expected 0 < repair.sla.urgent < repair.sla.normal");
            }
        }
    }

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    RepairService service(TicketRepository tickets, TechnicianRepository technicians, Clock clock, Sla sla) {
        return new RepairService(tickets, technicians, clock, sla.normal(), sla.urgent());
    }

    @Bean
    CommandLineRunner demo(RepairService service) {
        return args -> {
            service.create("Laptop", "No sound", Priority.NORMAL);
            Ticket phone = service.create("Phone", "Broken screen", Priority.URGENT);
            service.change(phone.id(), Status.IN_PROGRESS, 1L, null);
            Ticket tablet = service.create("Tablet", "Dead battery", Priority.NORMAL);
            service.change(tablet.id(), Status.IN_PROGRESS, 2L, null);
            service.change(tablet.id(), Status.READY, null, "Replaced battery");
        };
    }
}
