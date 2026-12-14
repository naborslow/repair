package repair.web;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import repair.application.*;
import repair.domain.*;
import repair.storage.CsvReport;
import repair.web.TicketMapper.Response;
import java.io.IOException;
import java.net.URI;
import java.util.List;

@RestController
public class RepairController {
    private final RepairService service;
    private final TicketMapper mapper;
    private final CsvReport csv;

    public RepairController(RepairService service, TicketMapper mapper, CsvReport csv) {
        this.service = service;
        this.mapper = mapper;
        this.csv = csv;
    }

    record Create(String deviceName, String issueDescription, String priority) {}
    record Change(String status, Long technicianId, String resolution) {}

    @PostMapping("/tickets")
    ResponseEntity<Response> create(@RequestBody Create body) {
        var ticket = service.create(body.deviceName(), body.issueDescription(), priority(body.priority()));
        return ResponseEntity.created(URI.create("/tickets/" + ticket.id())).body(mapper.map(ticket));
    }

    @GetMapping("/tickets/{id}")
    Response get(@PathVariable long id) {
        return mapper.map(service.get(id));
    }

    @GetMapping("/tickets")
    List<Response> list(@RequestParam(required = false) String status,
                        @RequestParam(required = false) String priority) {
        Status filter = status == null ? null : Status.valueOf(status);
        return service.list(filter, priority(priority)).stream().map(mapper::map).toList();
    }

    private Priority priority(String value) {
        return value == null ? null : Priority.valueOf(value);
    }

    @PatchMapping("/tickets/{id}/status")
    Response change(@PathVariable long id, @RequestBody Change body) {
        if (body.status() == null) throw new RepairException(RepairException.Code.INVALID_REQUEST);
        return mapper.map(service.change(id, Status.valueOf(body.status()), body.technicianId(), body.resolution()));
    }

    @GetMapping("/reports/workload")
    Workload workload() {
        return service.report();
    }

    @PostMapping("/reports/workload/csv")
    ResponseEntity<Void> export() throws IOException {
        csv.write(service.report());
        return ResponseEntity.noContent().build();
    }
}
