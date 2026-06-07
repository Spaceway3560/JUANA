package ke.co.juana.repository;

import ke.co.juana.domain.CampusEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CampusEventRepository extends JpaRepository<CampusEvent, Long> {
    List<CampusEvent> findAllByOrderByScheduledAtAsc();
}
