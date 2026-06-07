package ke.co.juana.service;

import ke.co.juana.domain.Message;
import ke.co.juana.domain.Notification;
import ke.co.juana.domain.CampusEvent;
import ke.co.juana.domain.Student;
import ke.co.juana.domain.StudentGroup;
import ke.co.juana.repository.CampusEventRepository;
import ke.co.juana.repository.MessageRepository;
import ke.co.juana.repository.NotificationRepository;
import ke.co.juana.repository.StudentGroupRepository;
import ke.co.juana.repository.StudentRepository;
import ke.co.juana.web.dto.AuthResponse;
import ke.co.juana.web.dto.CampusEventResponse;
import ke.co.juana.web.dto.ConversationResponse;
import ke.co.juana.web.dto.MessageResponse;
import ke.co.juana.web.dto.MessageRequest;
import ke.co.juana.web.dto.ProfileUpdateRequest;
import ke.co.juana.web.dto.NotificationResponse;
import ke.co.juana.web.dto.RegisterRequest;
import ke.co.juana.web.dto.StudentGroupResponse;
import ke.co.juana.web.dto.StudentResponse;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional
public class CampusService {
    private final StudentRepository studentRepository;
    private final MessageRepository messageRepository;
    private final StudentGroupRepository studentGroupRepository;
    private final CampusEventRepository campusEventRepository;
    private final NotificationRepository notificationRepository;
    private final PasswordEncoder passwordEncoder;

    public CampusService(
            StudentRepository studentRepository,
            MessageRepository messageRepository,
            StudentGroupRepository studentGroupRepository,
            CampusEventRepository campusEventRepository,
            NotificationRepository notificationRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.studentRepository = studentRepository;
        this.messageRepository = messageRepository;
        this.studentGroupRepository = studentGroupRepository;
        this.campusEventRepository = campusEventRepository;
        this.notificationRepository = notificationRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public StudentResponse register(RegisterRequest request) {
        String fullName = required(request.fullName(), "Full name");
        String email = required(request.email(), "Email").toLowerCase(Locale.ROOT);
        String password = required(request.password(), "Password");
        String university = required(request.university(), "University");
        String course = required(request.course(), "Course");
        String yearOfStudy = required(request.yearOfStudy(), "Year of study");
        if (studentRepository.existsByEmailIgnoreCase(email)) {
            throw new IllegalArgumentException("Email is already registered");
        }

        Student student = new Student(
                fullName,
                email,
                passwordEncoder.encode(password),
                university,
                course,
                yearOfStudy,
                normalizeOptional(request.bio()),
                parseInterests(request.interestsCsv())
        );

        Student saved = studentRepository.save(student);
        return toStudentResponse(saved);
    }

    public AuthResponse login(String email, String password) {
        if (email == null || email.trim().isEmpty() || password == null || password.trim().isEmpty()) {
            throw new IllegalArgumentException("Invalid email or password");
        }
        Student student = studentRepository.findByEmailIgnoreCase(email.trim())
                .orElseThrow(() -> new IllegalArgumentException("Invalid email or password"));

        if (!passwordEncoder.matches(password, student.getPasswordHash())) {
            throw new IllegalArgumentException("Invalid email or password");
        }

        return new AuthResponse(true, "Welcome back, " + student.getFullName(), toStudentResponse(student));
    }

    @Transactional(readOnly = true)
    public Student getStudentEntity(Long id) {
        return studentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Student not found"));
    }

    @Transactional(readOnly = true)
    public StudentResponse getStudent(Long id) {
        return toStudentResponse(getStudentEntity(id));
    }

    @Transactional(readOnly = true)
    public List<StudentResponse> listStudents() {
        return studentRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toStudentResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<StudentResponse> searchStudents(String query) {
        return filterStudents(query, null, null, null, null);
    }

    @Transactional(readOnly = true)
    public List<StudentResponse> filterStudents(String query, String university, String course, String yearOfStudy, String interest) {
        String normalizedQuery = normalizeFilter(query);
        String normalizedUniversity = normalizeFilter(university);
        String normalizedCourse = normalizeFilter(course);
        String normalizedYear = normalizeFilter(yearOfStudy);
        String normalizedInterest = normalizeFilter(interest);

        return studentRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt")).stream()
                .filter(student -> normalizedQuery.isEmpty() || matches(student, normalizedQuery))
                .filter(student -> normalizedUniversity.isEmpty() || contains(student.getUniversity(), normalizedUniversity))
                .filter(student -> normalizedCourse.isEmpty() || contains(student.getCourse(), normalizedCourse))
                .filter(student -> normalizedYear.isEmpty() || contains(student.getYearOfStudy(), normalizedYear))
                .filter(student -> normalizedInterest.isEmpty() || student.getInterests().stream().anyMatch(item -> contains(item, normalizedInterest)))
                .map(this::toStudentResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<StudentResponse> suggestMatches(Long studentId, int limit) {
        Student source = getStudentEntity(studentId);
        return studentRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt")).stream()
                .filter(candidate -> !candidate.getId().equals(studentId))
                .sorted(Comparator
                        .comparingInt((Student candidate) -> matchScore(source, candidate)).reversed()
                        .thenComparing(candidate -> candidate.getUniversity().equalsIgnoreCase(source.getUniversity()) ? 0 : 1)
                        .thenComparing(Student::getFullName))
                .limit(limit)
                .map(this::toStudentResponse)
                .collect(Collectors.toList());
    }

    public MessageResponse sendMessage(MessageRequest request) {
        Student sender = getStudentEntity(request.senderId());
        Student recipient = getStudentEntity(request.recipientId());
        if (request.body() == null || request.body().trim().isEmpty()) {
            throw new IllegalArgumentException("Message body is required");
        }

        Message saved = messageRepository.save(new Message(sender, recipient, request.body().trim()));
        createNotification(
                recipient,
                "message",
                "New message from " + sender.getFullName(),
                truncate(request.body().trim(), 140)
        );
        return toMessageResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<ConversationResponse> conversations(Long studentId) {
        Map<Long, ConversationAccumulator> summaries = new LinkedHashMap<>();
        for (Message message : messageRepository.findAll(Sort.by(Sort.Direction.DESC, "sentAt"))) {
            if (!inConversation(message, studentId)) {
                continue;
            }
            Student peer = message.getSender().getId().equals(studentId) ? message.getRecipient() : message.getSender();
            ConversationAccumulator summary = summaries.computeIfAbsent(
                    peer.getId(),
                    id -> new ConversationAccumulator(peer.getId(), peer.getFullName(), peer.getUniversity())
            );
            summary.include(message, studentId);
        }

        return summaries.values().stream()
                .map(ConversationAccumulator::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<MessageResponse> conversation(Long studentId, Long peerId) {
        if (peerId == null) {
            return List.of();
        }

        List<Message> sent = messageRepository.findBySender_IdAndRecipient_IdOrderBySentAtAsc(studentId, peerId);
        List<Message> received = messageRepository.findBySender_IdAndRecipient_IdOrderBySentAtAsc(peerId, studentId);
        return java.util.stream.Stream.concat(sent.stream(), received.stream())
                .sorted(Comparator.comparing(Message::getSentAt))
                .map(this::toMessageResponse)
                .collect(Collectors.toList());
    }

    public void markConversationAsRead(Long studentId, Long peerId) {
        if (peerId == null) {
            return;
        }
        List<Message> unread = messageRepository.findBySender_IdAndRecipient_IdAndReadFlagFalse(peerId, studentId);
        if (unread.isEmpty()) {
            return;
        }
        for (Message message : unread) {
            message.markAsRead();
        }
        messageRepository.saveAll(unread);
    }

    public StudentResponse updateProfile(Long studentId, ProfileUpdateRequest request) {
        Student student = getStudentEntity(studentId);
        student.updateProfile(
                required(request.fullName(), "Full name"),
                required(request.university(), "University"),
                required(request.course(), "Course"),
                required(request.yearOfStudy(), "Year of study"),
                normalizeOptional(request.bio()),
                parseInterests(request.interestsCsv())
        );
        return toStudentResponse(studentRepository.save(student));
    }

    @Transactional(readOnly = true)
    public List<StudentGroupResponse> listGroups(Long studentId, String query, String university) {
        String normalizedQuery = normalizeFilter(query);
        String normalizedUniversity = normalizeFilter(university);

        return studentGroupRepository.findAllByOrderByCreatedAtDesc().stream()
                .filter(group -> normalizedQuery.isEmpty()
                        || contains(group.getName(), normalizedQuery)
                        || contains(group.getDescription(), normalizedQuery))
                .filter(group -> normalizedUniversity.isEmpty() || contains(group.getUniversity(), normalizedUniversity))
                .map(group -> toGroupResponse(group, studentId))
                .collect(Collectors.toList());
    }

    public StudentGroupResponse createGroup(Long studentId, String name, String description, String university) {
        Student creator = getStudentEntity(studentId);
        StudentGroup group = new StudentGroup(
                required(name, "Group name"),
                normalizeOptional(description),
                required(university, "University"),
                creator
        );
        StudentGroup saved = studentGroupRepository.save(group);
        return toGroupResponse(saved, studentId);
    }

    public StudentGroupResponse joinGroup(Long studentId, Long groupId) {
        Student student = getStudentEntity(studentId);
        StudentGroup group = studentGroupRepository.findById(groupId)
                .orElseThrow(() -> new IllegalArgumentException("Group not found"));
        boolean alreadyMember = group.isMember(studentId);
        group.addMember(student);
        StudentGroup saved = studentGroupRepository.save(group);

        if (!alreadyMember && !group.getCreatedBy().getId().equals(studentId)) {
            createNotification(
                    group.getCreatedBy(),
                    "group",
                    student.getFullName() + " joined " + group.getName(),
                    student.getUniversity()
            );
        }

        return toGroupResponse(saved, studentId);
    }

    @Transactional(readOnly = true)
    public List<CampusEventResponse> listEvents(Long studentId, String query, String university) {
        String normalizedQuery = normalizeFilter(query);
        String normalizedUniversity = normalizeFilter(university);

        return campusEventRepository.findAllByOrderByScheduledAtAsc().stream()
                .filter(event -> normalizedQuery.isEmpty()
                        || contains(event.getTitle(), normalizedQuery)
                        || contains(event.getDescription(), normalizedQuery)
                        || contains(event.getLocation(), normalizedQuery))
                .filter(event -> normalizedUniversity.isEmpty() || contains(event.getUniversity(), normalizedUniversity))
                .map(event -> toEventResponse(event, studentId))
                .collect(Collectors.toList());
    }

    public CampusEventResponse createEvent(Long studentId, String title, String description, String university, String location, LocalDateTime scheduledAt) {
        Student organizer = getStudentEntity(studentId);
        CampusEvent event = new CampusEvent(
                required(title, "Event title"),
                normalizeOptional(description),
                required(university, "University"),
                required(location, "Location"),
                scheduledAt,
                organizer
        );
        CampusEvent saved = campusEventRepository.save(event);
        return toEventResponse(saved, studentId);
    }

    public CampusEventResponse attendEvent(Long studentId, Long eventId) {
        Student student = getStudentEntity(studentId);
        CampusEvent event = campusEventRepository.findById(eventId)
                .orElseThrow(() -> new IllegalArgumentException("Event not found"));
        boolean alreadyAttending = event.isAttending(studentId);
        event.addAttendee(student);
        CampusEvent saved = campusEventRepository.save(event);

        if (!alreadyAttending && !event.getOrganizer().getId().equals(studentId)) {
            createNotification(
                    event.getOrganizer(),
                    "event",
                    student.getFullName() + " is attending " + event.getTitle(),
                    event.getLocation()
            );
        }

        return toEventResponse(saved, studentId);
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> notifications(Long studentId) {
        return notificationRepository.findByRecipient_IdOrderByCreatedAtDesc(studentId).stream()
                .map(this::toNotificationResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public long unreadNotificationCount(Long studentId) {
        return notificationRepository.countByRecipient_IdAndReadFlagFalse(studentId);
    }

    public void markNotificationsAsRead(Long studentId) {
        List<Notification> unread = notificationRepository.findByRecipient_IdAndReadFlagFalse(studentId);
        for (Notification notification : unread) {
            notification.markAsRead();
        }
        notificationRepository.saveAll(unread);
    }

    @Transactional(readOnly = true)
    public List<String> universityOptions() {
        return studentRepository.findAll().stream()
                .map(Student::getUniversity)
                .filter(value -> value != null && !value.trim().isEmpty())
                .map(String::trim)
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<String> courseOptions() {
        return studentRepository.findAll().stream()
                .map(Student::getCourse)
                .filter(value -> value != null && !value.trim().isEmpty())
                .map(String::trim)
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<MessageResponse> inbox(Long studentId) {
        return messageRepository.findByRecipient_IdOrderBySentAtDesc(studentId).stream()
                .map(this::toMessageResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public long unreadCount(Long studentId) {
        return messageRepository.countByRecipient_IdAndReadFlagFalse(studentId);
    }

    public void markInboxAsRead(Long studentId) {
        List<Message> unread = messageRepository.findByRecipient_IdAndReadFlagFalse(studentId);
        for (Message message : unread) {
            message.markAsRead();
        }
        messageRepository.saveAll(unread);
    }

    @Transactional(readOnly = true)
    public long totalStudents() {
        return studentRepository.count();
    }

    @Transactional(readOnly = true)
    public long totalMessages() {
        return messageRepository.count();
    }

    @Transactional(readOnly = true)
    public long totalGroups() {
        return studentGroupRepository.count();
    }

    @Transactional(readOnly = true)
    public long totalEvents() {
        return campusEventRepository.count();
    }

    @Transactional(readOnly = true)
    public long totalUniversities() {
        return studentRepository.findAll().stream()
                .map(Student::getUniversity)
                .map(value -> value.trim().toLowerCase(Locale.ROOT))
                .distinct()
                .count();
    }

    public int seedDemoData() {
        if (studentRepository.count() > 0) {
            return 0;
        }

        Student a = studentRepository.save(new Student(
                "Amina Wanjiru",
                "amina@uon.ac.ke",
                passwordEncoder.encode("password123"),
                "University of Nairobi",
                "Computer Science",
                "3",
                "Building apps for student communities.",
                List.of("coding", "design", "startups")
        ));
        Student b = studentRepository.save(new Student(
                "Brian Otieno",
                "brian@ku.ac.ke",
                passwordEncoder.encode("password123"),
                "Kenyatta University",
                "Mass Communication",
                "2",
                "Interested in media, campus events, and storytelling.",
                List.of("media", "public speaking", "events")
        ));
        Student c = studentRepository.save(new Student(
                "Faith Njeri",
                "faith@strathmore.edu",
                passwordEncoder.encode("password123"),
                "Strathmore University",
                "Business Information Technology",
                "4",
                "Passionate about product design and entrepreneurship.",
                List.of("startups", "product", "design")
        ));
        Student d = studentRepository.save(new Student(
                "Kevin Mwangi",
                "kevin@jkuat.ac.ke",
                passwordEncoder.encode("password123"),
                "Jomo Kenyatta University of Agriculture and Technology",
                "Electrical Engineering",
                "3",
                "Likes robotics, hackathons, and engineering clubs.",
                List.of("robotics", "coding", "innovation")
        ));
        Student e = studentRepository.save(new Student(
                "Mary Atieno",
                "mary@moi.ac.ke",
                passwordEncoder.encode("password123"),
                "Moi University",
                "Education",
                "1",
                "Interested in clubs, mentoring, and leadership.",
                List.of("leadership", "mentoring", "events")
        ));
        Student f = studentRepository.save(new Student(
                "Samir Ali",
                "samir@mmust.ac.ke",
                passwordEncoder.encode("password123"),
                "Masinde Muliro University of Science and Technology",
                "Information Technology",
                "4",
                "Building tools for collaboration.",
                List.of("coding", "cloud", "community")
        ));

        messageRepository.save(new Message(a, c, "Your product/design profile looks like a strong fit for a campus startup team."));
        messageRepository.save(new Message(c, a, "Let's compare notes on student app ideas this week."));
        messageRepository.save(new Message(d, f, "We should build a hackathon team across universities."));
        messageRepository.save(new Message(b, e, "Can you share how your leadership club runs campus events?"));

        StudentGroup groupA = studentGroupRepository.save(new StudentGroup(
                "UoN Builders Circle",
                "A home for app builders, designers, and founders.",
                "University of Nairobi",
                a
        ));
        groupA.addMember(c);
        groupA.addMember(f);
        studentGroupRepository.save(groupA);

        StudentGroup groupB = studentGroupRepository.save(new StudentGroup(
                "Campus Creators Network",
                "Students sharing ideas across creative and technical tracks.",
                "Kenyatta University",
                b
        ));
        groupB.addMember(e);
        studentGroupRepository.save(groupB);

        campusEventRepository.save(new CampusEvent(
                "Cross-Campus Hack Night",
                "Build something useful with students from other universities.",
                "University of Nairobi",
                "Innovation Hub",
                LocalDateTime.now().plusDays(3).withHour(18).withMinute(0).withSecond(0).withNano(0),
                a
        ));
        campusEventRepository.save(new CampusEvent(
                "Career & Startup Mixer",
                "Meet founders, campus leaders, and future teammates.",
                "Strathmore University",
                "Conference Hall B",
                LocalDateTime.now().plusDays(7).withHour(16).withMinute(30).withSecond(0).withNano(0),
                c
        ));

        return 6;
    }

    private boolean matches(Student student, String query) {
        return contains(student.getFullName(), query)
                || contains(student.getUniversity(), query)
                || contains(student.getCourse(), query)
                || contains(student.getYearOfStudy(), query)
                || contains(student.getBio(), query)
                || student.getInterests().stream().anyMatch(interest -> contains(interest, query));
    }

    private boolean contains(String value, String query) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(query);
    }

    private int matchScore(Student source, Student candidate) {
        int score = 0;
        Set<String> sourceInterests = new LinkedHashSet<>(normalizeList(source.getInterests()));
        Set<String> candidateInterests = new LinkedHashSet<>(normalizeList(candidate.getInterests()));

        for (String interest : sourceInterests) {
            if (candidateInterests.contains(interest)) {
                score += 5;
            }
        }

        if (source.getUniversity().equalsIgnoreCase(candidate.getUniversity())) {
            score += 3;
        }

        if (source.getCourse().equalsIgnoreCase(candidate.getCourse())) {
            score += 2;
        }

        if (source.getYearOfStudy().equalsIgnoreCase(candidate.getYearOfStudy())) {
            score += 1;
        }

        return score;
    }

    private List<String> normalizeList(List<String> values) {
        return values.stream()
                .map(this::normalizeInterest)
                .filter(value -> !value.isEmpty())
                .collect(Collectors.toCollection(ArrayList::new));
    }

    private List<String> parseInterests(String interestsCsv) {
        if (interestsCsv == null || interestsCsv.trim().isEmpty()) {
            return List.of("campus life");
        }

        return Arrays.stream(interestsCsv.split(","))
                .map(this::normalizeInterest)
                .filter(value -> !value.isEmpty())
                .distinct()
                .collect(Collectors.toList());
    }

    private String normalizeInterest(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizeOptional(String value) {
        return value == null ? "" : value.trim();
    }

    private String normalizeFilter(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private String required(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " is required");
        }
        return value.trim();
    }

    private void createNotification(Student recipient, String type, String title, String body) {
        notificationRepository.save(new Notification(recipient, type, title, normalizeOptional(body)));
    }

    private static String truncate(String value, int maxLength) {
        if (value == null) {
            return "";
        }
        String trimmed = value.trim();
        if (trimmed.length() <= maxLength) {
            return trimmed;
        }
        return trimmed.substring(0, Math.max(0, maxLength - 3)) + "...";
    }

    private StudentGroupResponse toGroupResponse(StudentGroup group, Long viewerId) {
        return new StudentGroupResponse(
                group.getId(),
                group.getName(),
                group.getDescription(),
                group.getUniversity(),
                group.getCreatedBy().getFullName(),
                group.getMembers().size(),
                group.isMember(viewerId),
                group.getCreatedAt()
        );
    }

    private CampusEventResponse toEventResponse(CampusEvent event, Long viewerId) {
        return new CampusEventResponse(
                event.getId(),
                event.getTitle(),
                event.getDescription(),
                event.getUniversity(),
                event.getLocation(),
                event.getScheduledAt(),
                event.getOrganizer().getFullName(),
                event.getAttendees().size(),
                event.isAttending(viewerId)
        );
    }

    private NotificationResponse toNotificationResponse(Notification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getType(),
                notification.getTitle(),
                notification.getBody(),
                notification.isReadFlag(),
                notification.getCreatedAt()
        );
    }

    private StudentResponse toStudentResponse(Student student) {
        return new StudentResponse(
                student.getId(),
                student.getFullName(),
                student.getEmail(),
                student.getUniversity(),
                student.getCourse(),
                student.getYearOfStudy(),
                student.getBio(),
                student.getInterests(),
                student.getCreatedAt()
        );
    }

    private MessageResponse toMessageResponse(Message message) {
        return new MessageResponse(
                message.getId(),
                message.getSender().getId(),
                message.getSender().getFullName(),
                message.getRecipient().getId(),
                message.getRecipient().getFullName(),
                message.getBody(),
                message.getSentAt(),
                message.isReadFlag()
        );
    }

    private boolean inConversation(Message message, Long studentId) {
        return message.getSender().getId().equals(studentId) || message.getRecipient().getId().equals(studentId);
    }

    private static final class ConversationAccumulator {
        private final Long peerId;
        private final String peerName;
        private final String peerUniversity;
        private String preview = "";
        private LocalDateTime lastMessageAt;
        private long unreadCount;
        private boolean lastFromMe;

        private ConversationAccumulator(Long peerId, String peerName, String peerUniversity) {
            this.peerId = peerId;
            this.peerName = peerName;
            this.peerUniversity = peerUniversity;
        }

        private void include(Message message, Long viewerId) {
            if (lastMessageAt == null) {
                preview = truncate(message.getBody(), 92);
                lastMessageAt = message.getSentAt();
                lastFromMe = message.getSender().getId().equals(viewerId);
            }
            if (message.getRecipient().getId().equals(viewerId) && !message.isReadFlag()) {
                unreadCount++;
            }
        }

        private ConversationResponse toResponse() {
            return new ConversationResponse(peerId, peerName, peerUniversity, preview, lastMessageAt, unreadCount, lastFromMe);
        }
    }
}
