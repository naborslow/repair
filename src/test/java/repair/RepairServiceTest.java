package repair;

import org.junit.jupiter.api.Test;
import repair.application.*;
import repair.domain.*;
import repair.storage.MemoryTickets;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;
import static repair.domain.Priority.*;
import static repair.domain.Status.*;
import static repair.domain.RepairException.Code.INVALID_TRANSITION;

class RepairServiceTest {
    final Instant now = Instant.parse("2026-01-01T00:00:00Z");
    final TicketRepository tickets = new MemoryTickets();
    final RepairService service = at(now);

    RepairService at(Instant time) {
        return new RepairService(tickets, id -> id == 1 || id == 2,
                Clock.fixed(time, ZoneOffset.UTC), Duration.ofHours(48), Duration.ofHours(8));
    }

    @Test
    void deadlinesAndReport() {
        Ticket a = service.create("A", "Sound", null);
        Ticket b = service.create("B", "Screen", URGENT);
        assertEquals(NORMAL, a.priority());
        assertEquals(now.plus(Duration.ofHours(48)), a.deadline());
        assertEquals(now.plus(Duration.ofHours(8)), b.deadline());
        assertEquals(0, at(b.deadline()).report().overdueCount());
        var later = at(b.deadline().plusNanos(1));
        assertEquals(1, later.report().overdueCount());
        assertEquals(Map.of(RECEIVED, 2L, IN_PROGRESS, 0L, READY, 0L, ISSUED, 0L),
                later.report().byStatus());
        later.change(b.id(), IN_PROGRESS, 1L, null);
        assertEquals(1, later.report().overdueCount());
        later.change(b.id(), READY, null, "Fixed");
        assertEquals(0, later.report().overdueCount());
    }

    @Test
    void lifecycle() {
        long id = service.create("Phone", "Battery", NORMAL).id();
        var error = assertThrows(RepairException.class, () -> service.change(id, ISSUED, null, null));
        assertEquals(INVALID_TRANSITION, error.code);
        service.change(id, IN_PROGRESS, 1L, null);
        service.change(id, READY, null, "Replaced battery");
        service.change(id, ISSUED, null, null);
        Ticket issued = service.get(id);
        assertEquals(ISSUED, issued.status());
        assertEquals(1L, issued.technicianId());
        assertEquals("Replaced battery", issued.resolution());
    }

    @Test
    void queue() {
        Ticket a = service.create("A", "Sound", NORMAL);
        Ticket b = service.create("B", "Sound", URGENT);
        Ticket c = service.create("C", "Sound", URGENT);
        Ticket d = at(now.minusSeconds(1)).create("D", "Sound", URGENT);
        assertEquals(List.of(d, b, c, a), service.list(null, null));
        service.change(a.id(), IN_PROGRESS, 1L, null);
        Ticket assigned = service.change(b.id(), IN_PROGRESS, 2L, null);
        assertEquals(List.of(assigned), service.list(IN_PROGRESS, URGENT));
    }

    @Test
    void onlyOneAssignmentWins() throws Exception {
        long id = service.create("Phone", "Screen", NORMAL).id();
        var start = new CyclicBarrier(2);
        var pool = Executors.newFixedThreadPool(2);
        try {
            List<Future<Long>> results = new ArrayList<>();
            for (long master : List.of(1L, 2L)) {
                results.add(pool.submit(() -> {
                    start.await(3, TimeUnit.SECONDS);
                    try {
                        service.change(id, IN_PROGRESS, master, null);
                        return master;
                    } catch (RepairException e) {
                        assertEquals(INVALID_TRANSITION, e.code);
                        return null;
                    }
                }));
            }
            List<Long> winners = new ArrayList<>();
            for (var result : results) {
                Long winner = result.get(5, TimeUnit.SECONDS);
                if (winner != null) winners.add(winner);
            }
            assertEquals(1, winners.size());
            assertEquals(winners.getFirst(), service.get(id).technicianId());
        } finally {
            pool.shutdownNow();
        }
    }
}
