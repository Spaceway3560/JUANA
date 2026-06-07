package ke.co.juana.web;

import ke.co.juana.service.CampusService;
import ke.co.juana.web.dto.AuthResponse;
import ke.co.juana.web.dto.LoginRequest;
import ke.co.juana.web.dto.MessageRequest;
import ke.co.juana.web.dto.MessageResponse;
import ke.co.juana.web.dto.ProfileUpdateRequest;
import ke.co.juana.web.dto.RegisterRequest;
import ke.co.juana.web.dto.StudentResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api")
@Validated
public class ApiController {
    private final CampusService campusService;

    public ApiController(CampusService campusService) {
        this.campusService = campusService;
    }

    @PostMapping("/auth/register")
    public ResponseEntity<StudentResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(campusService.register(request));
    }

    @PostMapping("/auth/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return campusService.login(request.email(), request.password());
    }

    @GetMapping("/students")
    public List<StudentResponse> students() {
        return campusService.listStudents();
    }

    @GetMapping("/students/{id}")
    public StudentResponse student(@PathVariable Long id) {
        return campusService.getStudent(id);
    }

    @PutMapping("/students/{id}")
    public StudentResponse updateStudent(@PathVariable Long id, @Valid @RequestBody ProfileUpdateRequest request) {
        return campusService.updateProfile(id, request);
    }

    @GetMapping("/students/search")
    public List<StudentResponse> search(@RequestParam(required = false) String q) {
        return campusService.searchStudents(q);
    }

    @GetMapping("/students/{id}/matches")
    public List<StudentResponse> matches(@PathVariable Long id, @RequestParam(defaultValue = "8") int limit) {
        return campusService.suggestMatches(id, limit);
    }

    @GetMapping("/messages/inbox/{studentId}")
    public List<MessageResponse> inbox(@PathVariable Long studentId) {
        return campusService.inbox(studentId);
    }

    @PostMapping("/messages")
    public ResponseEntity<MessageResponse> sendMessage(@Valid @RequestBody MessageRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(campusService.sendMessage(request));
    }
}
