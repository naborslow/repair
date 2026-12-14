package repair.web;

import org.springframework.stereotype.Component;
import repair.domain.*;
import java.time.Instant;

@Component
public class TicketMapper {
    public record Response(long id, String deviceName, String issueDescription, Priority priority,
                           Status status, Instant receivedAt, Instant deadline,
                           Long technicianId, String resolution) {}

    public Response map(Ticket t) {
        return new Response(t.id(), t.deviceName(), t.issueDescription(), t.priority(),
                t.status(), t.receivedAt(), t.deadline(), t.technicianId(), t.resolution());
    }
}
