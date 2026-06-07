package ke.co.juana.web.dto;

import java.time.LocalDateTime;

public record ConversationResponse(
        Long peerId,
        String peerName,
        String peerUniversity,
        String preview,
        LocalDateTime lastMessageAt,
        long unreadCount,
        boolean lastFromMe
) {
}
