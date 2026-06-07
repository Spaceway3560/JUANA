package ke.co.juana.repository;

import ke.co.juana.domain.StudentGroup;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StudentGroupRepository extends JpaRepository<StudentGroup, Long> {
    List<StudentGroup> findAllByOrderByCreatedAtDesc();
}
