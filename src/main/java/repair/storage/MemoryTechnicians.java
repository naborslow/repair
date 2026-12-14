package repair.storage;

import org.springframework.stereotype.Repository;
import repair.application.TechnicianRepository;
import java.util.Map;

@Repository
public class MemoryTechnicians implements TechnicianRepository {
    private final Map<Long, String> names = Map.of(1L, "Ivan", 2L, "Anna");

    public boolean exists(long id) {
        return names.containsKey(id);
    }
}
