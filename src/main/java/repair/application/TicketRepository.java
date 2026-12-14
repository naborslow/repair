package repair.application;

import repair.domain.Ticket;
import java.util.List;
import java.util.Optional;

public interface TicketRepository {
    long nextId();
    void save(Ticket ticket);
    Optional<Ticket> find(long id);
    List<Ticket> all();
}
