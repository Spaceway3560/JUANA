package ke.co.juana.web.dto;

public record AuthResponse(
        boolean success,
        String message,
        StudentResponse student
) {
}
