package ke.co.juana.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "campus_events")
public class CampusEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(length = 2000)
    private String description;

    @Column(nullable = false)
    private String university;

    @Column(nullable = false)
    private String location;

    @Column(nullable = false)
    private LocalDateTime scheduledAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organizer_id", nullable = false)
    private Student organizer;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
            name = "campus_event_attendees",
            joinColumns = @JoinColumn(name = "event_id"),
            inverseJoinColumns = @JoinColumn(name = "student_id")
    )
    private List<Student> attendees = new ArrayList<>();

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected CampusEvent() {
    }

    public CampusEvent(String title, String description, String university, String location, LocalDateTime scheduledAt, Student organizer) {
        this.title = title;
        this.description = description;
        this.university = university;
        this.location = location;
        this.scheduledAt = scheduledAt;
        this.organizer = organizer;
        this.attendees.add(organizer);
    }

    @PrePersist
    void prePersist() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getUniversity() {
        return university;
    }

    public String getLocation() {
        return location;
    }

    public LocalDateTime getScheduledAt() {
        return scheduledAt;
    }

    public Student getOrganizer() {
        return organizer;
    }

    public List<Student> getAttendees() {
        return attendees;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public boolean isAttending(Long studentId) {
        return attendees.stream().anyMatch(student -> student.getId().equals(studentId));
    }

    public void addAttendee(Student student) {
        if (!isAttending(student.getId())) {
            attendees.add(student);
        }
    }
}
