package ke.co.juana.repository;

import ke.co.juana.domain.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByRecipient_IdOrderByCreatedAtDesc(Long recipientId);

    List<Notification> findByRecipient_IdAndReadFlagFalse(Long recipientId);

    long countByRecipient_IdAndReadFlagFalse(Long recipientId);
}
