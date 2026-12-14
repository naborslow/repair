package repair.application;

import repair.domain.Status;
import java.util.Map;

public record Workload(Map<Status, Long> byStatus, long overdueCount) {}
