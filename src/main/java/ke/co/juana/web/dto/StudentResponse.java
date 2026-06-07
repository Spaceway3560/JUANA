package ke.co.juana.web.dto;

import java.time.LocalDateTime;
import java.util.List;

public record StudentResponse(
        Long id,
        String fullName,
        String email,
        String university,
        String course,
        String yearOfStudy,
        String bio,
        List<String> interests,
        LocalDateTime createdAt
) {
}
