package ke.co.juana.repository;

import ke.co.juana.domain.Message;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MessageRepository extends JpaRepository<Message, Long> {
    List<Message> findByRecipient_IdOrderBySentAtDesc(Long recipientId);

    List<Message> findByRecipient_IdAndReadFlagFalse(Long recipientId);

    List<Message> findBySender_IdAndRecipient_IdOrderBySentAtAsc(Long senderId, Long recipientId);

    List<Message> findBySender_IdAndRecipient_IdAndReadFlagFalse(Long senderId, Long recipientId);

    long countByRecipient_IdAndReadFlagFalse(Long recipientId);
}
