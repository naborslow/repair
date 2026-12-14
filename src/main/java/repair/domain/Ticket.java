package repair.domain;

import java.time.Instant;

import static repair.domain.RepairException.Code.*;
import static repair.domain.Status.*;

public record Ticket(long id, String deviceName, String issueDescription, Priority priority,
                     Status status, Instant receivedAt, Instant deadline,
                     Long technicianId, String resolution) {

    public boolean overdue(Instant now) {
        return (status == RECEIVED || status == IN_PROGRESS) && now.isAfter(deadline);
    }

    public Ticket change(Status next, Long master, String work) {
        boolean allowed = switch (status) {
            case RECEIVED -> next == IN_PROGRESS;
            case IN_PROGRESS -> next == READY;
            case READY -> next == ISSUED;
            case ISSUED -> false;
        };
        if (!allowed) throw new RepairException(INVALID_TRANSITION);

        return new Ticket(id, deviceName, issueDescription, priority, next, receivedAt, deadline,
                next == IN_PROGRESS ? master : technicianId,
                next == READY ? work : resolution);
    }
}
