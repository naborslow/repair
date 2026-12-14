package repair.application;

import repair.domain.*;
import java.time.*;
import java.util.*;

import static repair.domain.RepairException.Code.*;

public class RepairService {
    private final TicketRepository tickets;
    private final TechnicianRepository technicians;
    private final Clock clock;
    private final Duration normal;
    private final Duration urgent;

    public RepairService(TicketRepository tickets, TechnicianRepository technicians,
                         Clock clock, Duration normal, Duration urgent) {
        this.tickets = tickets;
        this.technicians = technicians;
        this.clock = clock;
        this.normal = normal;
        this.urgent = urgent;
    }

    public Ticket create(String device, String issue, Priority priority) {
        if (blank(device) || blank(issue)) throw new RepairException(INVALID_REQUEST);
        if (priority == null) priority = Priority.NORMAL;
        Instant now = clock.instant();
        Duration limit = priority == Priority.URGENT ? urgent : normal;
        Ticket ticket = new Ticket(tickets.nextId(), device, issue, priority, Status.RECEIVED,
                now, now.plus(limit), null, null);
        tickets.save(ticket);
        return ticket;
    }

    private boolean blank(String text) {
        return text == null || text.isBlank();
    }

    public Ticket get(long id) {
        return tickets.find(id).orElseThrow(() -> new RepairException(TICKET_NOT_FOUND));
    }

    // One service instance guards the entire read-check-save operation.
    public synchronized Ticket change(long id, Status status, Long technicianId, String resolution) {
        if (status == null || (status == Status.IN_PROGRESS && technicianId == null)
                || (status == Status.READY && blank(resolution))) {
            throw new RepairException(INVALID_REQUEST);
        }
        Ticket updated = get(id).change(status, technicianId, resolution);
        if (status == Status.IN_PROGRESS && !technicians.exists(technicianId)) {
            throw new RepairException(TECHNICIAN_NOT_FOUND);
        }
        tickets.save(updated);
        return updated;
    }

    public List<Ticket> list(Status status, Priority priority) {
        return tickets.all().stream()
                .filter(t -> status == null || t.status() == status)
                .filter(t -> priority == null || t.priority() == priority)
                .sorted(Comparator.comparing(Ticket::priority)
                        .thenComparing(Ticket::receivedAt).thenComparingLong(Ticket::id))
                .toList();
    }

    public Workload report() {
        var all = tickets.all();
        var counts = new EnumMap<Status, Long>(Status.class);
        for (Status status : Status.values()) {
            counts.put(status, all.stream().filter(t -> t.status() == status).count());
        }
        Instant now = clock.instant();
        return new Workload(counts, all.stream().filter(t -> t.overdue(now)).count());
    }
}
