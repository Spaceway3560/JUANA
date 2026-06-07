package ke.co.juana.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "students", uniqueConstraints = @UniqueConstraint(name = "uk_students_email", columnNames = "email"))
public class Student {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String fullName;

    @Column(nullable = false)
    private String email;

    @Column(nullable = false)
    private String passwordHash;

    @Column(nullable = false)
    private String university;

    @Column(nullable = false)
    private String course;

    @Column(nullable = false)
    private String yearOfStudy;

    @Column(length = 2000)
    private String bio;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "student_interests", joinColumns = @JoinColumn(name = "student_id"))
    @Column(name = "interest", nullable = false)
    @OrderColumn(name = "interest_order")
    private List<String> interests = new ArrayList<>();

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected Student() {
    }

    public Student(String fullName, String email, String passwordHash, String university, String course, String yearOfStudy, String bio, List<String> interests) {
        this.fullName = fullName;
        this.email = email;
        this.passwordHash = passwordHash;
        this.university = university;
        this.course = course;
        this.yearOfStudy = yearOfStudy;
        this.bio = bio;
        this.interests = new ArrayList<>(interests);
    }

    @PrePersist
    void prePersist() {
        createdAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getUniversity() {
        return university;
    }

    public String getCourse() {
        return course;
    }

    public String getYearOfStudy() {
        return yearOfStudy;
    }

    public String getBio() {
        return bio;
    }

    public List<String> getInterests() {
        return new ArrayList<>(interests);
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void updateProfile(String fullName, String university, String course, String yearOfStudy, String bio, List<String> interests) {
        this.fullName = fullName;
        this.university = university;
        this.course = course;
        this.yearOfStudy = yearOfStudy;
        this.bio = bio;
        this.interests.clear();
        this.interests.addAll(interests);
    }
}
