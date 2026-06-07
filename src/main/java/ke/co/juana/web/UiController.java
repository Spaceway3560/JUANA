package ke.co.juana.web;

import ke.co.juana.service.CampusService;
import ke.co.juana.web.dto.MessageRequest;
import ke.co.juana.web.dto.ProfileUpdateRequest;
import ke.co.juana.web.dto.StudentResponse;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpSession;
import java.time.LocalDateTime;
import java.util.StringJoiner;

@Controller
public class UiController {
    private static final String SESSION_STUDENT_ID = "studentId";

    private final CampusService campusService;

    public UiController(CampusService campusService) {
        this.campusService = campusService;
    }

    @GetMapping("/")
    public String home(HttpSession session, Model model) {
        Long studentId = currentStudentId(session);
        if (studentId != null) {
            return "redirect:/dashboard";
        }

        model.addAttribute("totalStudents", campusService.totalStudents());
        model.addAttribute("totalUniversities", campusService.totalUniversities());
        model.addAttribute("totalMessages", campusService.totalMessages());
        model.addAttribute("totalGroups", campusService.totalGroups());
        model.addAttribute("totalEvents", campusService.totalEvents());
        return "index";
    }

    @GetMapping("/register")
    public String registerPage(HttpSession session) {
        if (currentStudentId(session) != null) {
            return "redirect:/dashboard";
        }
        return "register";
    }

    @PostMapping("/register")
    public String register(
            @RequestParam String fullName,
            @RequestParam String email,
            @RequestParam String password,
            @RequestParam String university,
            @RequestParam String course,
            @RequestParam String yearOfStudy,
            @RequestParam(required = false) String bio,
            @RequestParam(required = false) String interestsCsv,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {
        try {
            StudentResponse student = campusService.register(new ke.co.juana.web.dto.RegisterRequest(
                    fullName,
                    email,
                    password,
                    university,
                    course,
                    yearOfStudy,
                    bio,
                    interestsCsv
            ));
            session.setAttribute(SESSION_STUDENT_ID, student.id());
            return "redirect:/dashboard";
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            return "redirect:/register";
        }
    }

    @GetMapping("/login")
    public String loginPage(HttpSession session) {
        if (currentStudentId(session) != null) {
            return "redirect:/dashboard";
        }
        return "login";
    }

    @PostMapping("/login")
    public String login(
            @RequestParam String email,
            @RequestParam String password,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {
        try {
            StudentResponse result = campusService.login(email, password).student();
            session.setAttribute(SESSION_STUDENT_ID, result.id());
            return "redirect:/dashboard";
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            return "redirect:/login";
        }
    }

    @PostMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/";
    }

    @GetMapping("/dashboard")
    public String dashboard(HttpSession session, Model model) {
        Long studentId = currentStudentId(session);
        if (studentId == null) {
            return "redirect:/login";
        }
        StudentResponse current = campusService.getStudent(studentId);
        model.addAttribute("currentStudent", current);
        model.addAttribute("totalStudents", campusService.totalStudents());
        model.addAttribute("totalMessages", campusService.totalMessages());
        model.addAttribute("totalGroups", campusService.totalGroups());
        model.addAttribute("totalEvents", campusService.totalEvents());
        model.addAttribute("totalUniversities", campusService.totalUniversities());
        model.addAttribute("unreadCount", campusService.unreadCount(studentId));
        model.addAttribute("notificationCount", campusService.unreadNotificationCount(studentId));
        model.addAttribute("suggestions", campusService.suggestMatches(studentId, 5));
        model.addAttribute("inboxPreview", campusService.inbox(studentId).stream().limit(3).toList());
        model.addAttribute("groupsPreview", campusService.listGroups(studentId, null, null).stream().limit(3).toList());
        model.addAttribute("eventsPreview", campusService.listEvents(studentId, null, null).stream().limit(3).toList());
        return "dashboard";
    }

    @GetMapping("/students")
    public String students(
            HttpSession session,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String university,
            @RequestParam(required = false) String course,
            @RequestParam(required = false) String yearOfStudy,
            @RequestParam(required = false) String interest,
            Model model
    ) {
        Long studentId = currentStudentId(session);
        if (studentId == null) {
            return "redirect:/login";
        }
        model.addAttribute("currentStudent", campusService.getStudent(studentId));
        model.addAttribute("query", q == null ? "" : q);
        model.addAttribute("university", university == null ? "" : university);
        model.addAttribute("course", course == null ? "" : course);
        model.addAttribute("yearOfStudy", yearOfStudy == null ? "" : yearOfStudy);
        model.addAttribute("interest", interest == null ? "" : interest);
        model.addAttribute("students", campusService.filterStudents(q, university, course, yearOfStudy, interest));
        model.addAttribute("universities", campusService.universityOptions());
        model.addAttribute("courses", campusService.courseOptions());
        model.addAttribute("notificationCount", campusService.unreadNotificationCount(studentId));
        return "students";
    }

    @GetMapping("/matches")
    public String matches(HttpSession session, Model model) {
        Long studentId = currentStudentId(session);
        if (studentId == null) {
            return "redirect:/login";
        }
        model.addAttribute("currentStudent", campusService.getStudent(studentId));
        model.addAttribute("matches", campusService.suggestMatches(studentId, 12));
        model.addAttribute("notificationCount", campusService.unreadNotificationCount(studentId));
        return "matches";
    }

    @GetMapping("/inbox")
    public String inbox(HttpSession session, @RequestParam(required = false) Long peerId, Model model) {
        Long studentId = currentStudentId(session);
        if (studentId == null) {
            return "redirect:/login";
        }
        var conversations = campusService.conversations(studentId);
        Long selectedPeerId = peerId;
        if (selectedPeerId == null && !conversations.isEmpty()) {
            selectedPeerId = conversations.get(0).peerId();
        }
        if (selectedPeerId != null) {
            campusService.markConversationAsRead(studentId, selectedPeerId);
        }
        model.addAttribute("currentStudent", campusService.getStudent(studentId));
        model.addAttribute("conversations", conversations);
        model.addAttribute("messages", campusService.conversation(studentId, selectedPeerId));
        model.addAttribute("selectedPeerId", selectedPeerId);
        model.addAttribute("selectedPeer", selectedPeerId == null ? null : campusService.getStudent(selectedPeerId));
        model.addAttribute("unreadCount", campusService.unreadCount(studentId));
        model.addAttribute("notificationCount", campusService.unreadNotificationCount(studentId));
        model.addAttribute("suggestions", campusService.suggestMatches(studentId, 5));
        return "inbox";
    }

    @GetMapping("/profile")
    public String profile(HttpSession session, Model model) {
        Long studentId = currentStudentId(session);
        if (studentId == null) {
            return "redirect:/login";
        }
        StudentResponse current = campusService.getStudent(studentId);
        model.addAttribute("currentStudent", current);
        model.addAttribute("interestsCsv", joinInterests(current));
        model.addAttribute("notificationCount", campusService.unreadNotificationCount(studentId));
        return "profile";
    }

    @PostMapping("/profile")
    public String updateProfile(
            HttpSession session,
            @RequestParam String fullName,
            @RequestParam String university,
            @RequestParam String course,
            @RequestParam String yearOfStudy,
            @RequestParam(required = false) String bio,
            @RequestParam(required = false) String interestsCsv,
            RedirectAttributes redirectAttributes
    ) {
        Long studentId = currentStudentId(session);
        if (studentId == null) {
            return "redirect:/login";
        }
        try {
            campusService.updateProfile(studentId, new ProfileUpdateRequest(
                    fullName,
                    university,
                    course,
                    yearOfStudy,
                    bio,
                    interestsCsv
            ));
            redirectAttributes.addFlashAttribute("success", "Profile updated");
            return "redirect:/profile";
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            return "redirect:/profile";
        }
    }

    @GetMapping("/messages/new")
    public String newMessage(
            HttpSession session,
            @RequestParam(required = false) Long recipientId,
            Model model
    ) {
        Long studentId = currentStudentId(session);
        if (studentId == null) {
            return "redirect:/login";
        }
        return recipientId == null ? "redirect:/inbox" : "redirect:/inbox?peerId=" + recipientId;
    }

    @PostMapping("/messages")
    public String sendMessage(
            HttpSession session,
            @RequestParam Long recipientId,
            @RequestParam String body,
            RedirectAttributes redirectAttributes
    ) {
        Long studentId = currentStudentId(session);
        if (studentId == null) {
            redirectAttributes.addFlashAttribute("error", "Please sign in first");
            return "redirect:/login";
        }
        try {
            campusService.sendMessage(new MessageRequest(studentId, recipientId, body));
            redirectAttributes.addFlashAttribute("success", "Message sent");
            return "redirect:/inbox?peerId=" + recipientId;
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            return "redirect:/inbox?peerId=" + recipientId;
        }
    }

    @GetMapping("/groups")
    public String groups(
            HttpSession session,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String university,
            Model model
    ) {
        Long studentId = currentStudentId(session);
        if (studentId == null) {
            return "redirect:/login";
        }
        model.addAttribute("currentStudent", campusService.getStudent(studentId));
        model.addAttribute("notificationCount", campusService.unreadNotificationCount(studentId));
        model.addAttribute("groups", campusService.listGroups(studentId, q, university));
        model.addAttribute("query", q == null ? "" : q);
        model.addAttribute("university", university == null ? "" : university);
        model.addAttribute("universities", campusService.universityOptions());
        return "groups";
    }

    @PostMapping("/groups")
    public String createGroup(
            HttpSession session,
            @RequestParam String name,
            @RequestParam(required = false) String description,
            @RequestParam String university,
            RedirectAttributes redirectAttributes
    ) {
        Long studentId = currentStudentId(session);
        if (studentId == null) {
            return "redirect:/login";
        }
        try {
            campusService.createGroup(studentId, name, description, university);
            redirectAttributes.addFlashAttribute("success", "Group created");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/groups";
    }

    @PostMapping("/groups/{id}/join")
    public String joinGroup(HttpSession session, @org.springframework.web.bind.annotation.PathVariable Long id, RedirectAttributes redirectAttributes) {
        Long studentId = currentStudentId(session);
        if (studentId == null) {
            return "redirect:/login";
        }
        try {
            campusService.joinGroup(studentId, id);
            redirectAttributes.addFlashAttribute("success", "Joined group");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/groups";
    }

    @GetMapping("/events")
    public String events(
            HttpSession session,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String university,
            Model model
    ) {
        Long studentId = currentStudentId(session);
        if (studentId == null) {
            return "redirect:/login";
        }
        model.addAttribute("currentStudent", campusService.getStudent(studentId));
        model.addAttribute("notificationCount", campusService.unreadNotificationCount(studentId));
        model.addAttribute("events", campusService.listEvents(studentId, q, university));
        model.addAttribute("query", q == null ? "" : q);
        model.addAttribute("university", university == null ? "" : university);
        model.addAttribute("universities", campusService.universityOptions());
        return "events";
    }

    @PostMapping("/events")
    public String createEvent(
            HttpSession session,
            @RequestParam String title,
            @RequestParam(required = false) String description,
            @RequestParam String university,
            @RequestParam String location,
            @RequestParam String scheduledAt,
            RedirectAttributes redirectAttributes
    ) {
        Long studentId = currentStudentId(session);
        if (studentId == null) {
            return "redirect:/login";
        }
        try {
            campusService.createEvent(studentId, title, description, university, location, LocalDateTime.parse(scheduledAt));
            redirectAttributes.addFlashAttribute("success", "Event created");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("error", "Could not create event");
        }
        return "redirect:/events";
    }

    @PostMapping("/events/{id}/attend")
    public String attendEvent(HttpSession session, @org.springframework.web.bind.annotation.PathVariable Long id, RedirectAttributes redirectAttributes) {
        Long studentId = currentStudentId(session);
        if (studentId == null) {
            return "redirect:/login";
        }
        try {
            campusService.attendEvent(studentId, id);
            redirectAttributes.addFlashAttribute("success", "Marked as attending");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/events";
    }

    @GetMapping("/notifications")
    public String notifications(HttpSession session, Model model) {
        Long studentId = currentStudentId(session);
        if (studentId == null) {
            return "redirect:/login";
        }
        campusService.markNotificationsAsRead(studentId);
        model.addAttribute("currentStudent", campusService.getStudent(studentId));
        model.addAttribute("notificationCount", campusService.unreadNotificationCount(studentId));
        model.addAttribute("notifications", campusService.notifications(studentId));
        return "notifications";
    }

    private Long currentStudentId(HttpSession session) {
        Object value = session.getAttribute(SESSION_STUDENT_ID);
        if (value instanceof Long) {
            return (Long) value;
        }
        if (value instanceof Integer) {
            return ((Integer) value).longValue();
        }
        return null;
    }

    private String joinInterests(StudentResponse student) {
        StringJoiner joiner = new StringJoiner(", ");
        for (String interest : student.interests()) {
            joiner.add(interest);
        }
        return joiner.toString();
    }

}
