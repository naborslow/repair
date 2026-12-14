package repair.storage;

import org.springframework.stereotype.Repository;
import repair.application.TicketRepository;
import repair.domain.Ticket;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Repository
public class MemoryTickets implements TicketRepository {
    private final Map<Long, Ticket> data = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    public long nextId() { return sequence.incrementAndGet(); }
    public void save(Ticket ticket) { data.put(ticket.id(), ticket); }
    public Optional<Ticket> find(long id) { return Optional.ofNullable(data.get(id)); }
    public List<Ticket> all() { return List.copyOf(data.values()); }
}
