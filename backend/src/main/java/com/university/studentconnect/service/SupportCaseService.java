package com.university.studentconnect.service;

import com.university.studentconnect.dto.CaseDtos.*;
import com.university.studentconnect.dto.TriageResult;
import com.university.studentconnect.model.*;
import com.university.studentconnect.model.enums.CaseStatus;
import com.university.studentconnect.model.enums.Role;
import com.university.studentconnect.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class SupportCaseService {

    private final SupportCaseRepository caseRepository;
    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final CaseAssignmentRepository assignmentRepository;
    private final CaseNoteRepository noteRepository;
    private final CaseHistoryRepository historyRepository;
    private final FeedbackRepository feedbackRepository;
    private final AiTriageService aiTriageService;
    private final NotificationService notificationService;

    @Transactional
    public List<SupportCase> submitStudentRequest(User student, CreateCaseRequest request) {
        TriageResult triage = aiTriageService.analyzeRequest(request.getSubject(), request.getDescription());

        Department primaryDept = departmentRepository.findByCodeIgnoreCase(triage.getPrimaryDepartmentCode())
                .orElseGet(() -> departmentRepository.findByCodeIgnoreCase("GENERAL")
                        .orElseThrow(() -> new IllegalStateException("Default GENERAL department missing")));

        List<Department> targetDepartments = new ArrayList<>();
        targetDepartments.add(primaryDept);

        if (triage.getSecondaryDepartmentCodes() != null) {
            for (String secCode : triage.getSecondaryDepartmentCodes()) {
                departmentRepository.findByCodeIgnoreCase(secCode).ifPresent(dept -> {
                    if (targetDepartments.stream().noneMatch(d -> d.getId().equals(dept.getId()))) {
                        targetDepartments.add(dept);
                    }
                });
            }
        }

        String linkedGroupId = targetDepartments.size() > 1
                ? "GRP-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase()
                : null;

        List<SupportCase> createdCases = new ArrayList<>();

        for (int i = 0; i < targetDepartments.size(); i++) {
            Department dept = targetDepartments.get(i);
            boolean isPrimary = (i == 0);
            String caseNumber = generateCaseNumber();

            SupportCase supportCase = SupportCase.builder()
                    .caseNumber(caseNumber)
                    .student(student)
                    .department(dept)
                    .subject(isPrimary ? request.getSubject() : "[Linked - " + dept.getName() + "] " + request.getSubject())
                    .description(request.getDescription())
                    .aiCategory(triage.getCategory())
                    .aiSummary(triage.getSummary())
                    .aiRecommendedDepartment(dept.getName())
                    .aiRecommendedPriority(triage.getPriority())
                    .sensitiveFlag(triage.isSensitive() || "WELLBEING".equalsIgnoreCase(dept.getCode()))
                    .aiReviewedByStaff(false)
                    .linkedCaseGroupId(linkedGroupId)
                    .priority(triage.getPriority())
                    .status(CaseStatus.SUBMITTED)
                    .dueAt(LocalDateTime.now().plusHours(dept.getSlaHours()))
                    .build();

            SupportCase saved = caseRepository.save(supportCase);
            createdCases.add(saved);

            String triageSource = triage.isAiGenerated() ? "Spring AI" : "Smart Triage Engine";
            recordHistory(saved, student, "CASE_SUBMITTED",
                    "Submitted by student. Routed to " + dept.getName() + " (" + triageSource + ", Priority: " + triage.getPriority() + ").");

            notificationService.notifyUser(
                    student,
                    saved,
                    "Request Submitted: " + saved.getCaseNumber(),
                    "Your request has been routed to " + dept.getName() + " with priority " + saved.getPriority() + "."
            );

            List<User> deptStaff = userRepository.findByDepartmentIdAndRole(dept.getId(), Role.STAFF);
            for (User staffMember : deptStaff) {
                notificationService.notifyUser(
                        staffMember,
                        saved,
                        "New " + saved.getPriority() + " Case: " + saved.getCaseNumber(),
                        "New request in " + dept.getName() + ": " + saved.getSubject()
                );
            }
        }

        return createdCases;
    }

    public List<SupportCase> getCasesForStudent(User student) {
        return caseRepository.findByStudentIdOrderByCreatedAtDesc(student.getId());
    }

    public List<SupportCase> getCasesForStaff(User staff) {
        if (staff.getRole() == Role.ADMIN) {
            return caseRepository.findAllByOrderByCreatedAtDesc();
        }
        if (staff.getDepartment() == null) {
            return List.of();
        }
        return caseRepository.findByDepartmentIdOrderByCreatedAtDesc(staff.getDepartment().getId());
    }

    public CaseDetailResponse getCaseDetail(Long caseId, User requester) {
        SupportCase supportCase = caseRepository.findById(caseId)
                .orElseThrow(() -> new IllegalArgumentException("Support case not found"));

        validateAccess(supportCase, requester);

        List<CaseNote> notes = (requester.getRole() == Role.STUDENT)
                ? noteRepository.findBySupportCaseIdAndInternalOnlyFalseOrderByCreatedAtAsc(caseId)
                : noteRepository.findBySupportCaseIdOrderByCreatedAtAsc(caseId);

        List<CaseHistory> history = historyRepository.findBySupportCaseIdOrderByTimestampAsc(caseId);
        List<CaseAssignment> assignments = assignmentRepository.findBySupportCaseIdOrderByAssignedAtDesc(caseId);
        Feedback feedback = feedbackRepository.findBySupportCaseId(caseId).orElse(null);

        List<SupportCase> linkedCases = List.of();
        if (supportCase.getLinkedCaseGroupId() != null) {
            linkedCases = caseRepository.findByLinkedCaseGroupId(supportCase.getLinkedCaseGroupId()).stream()
                    .filter(c -> !c.getId().equals(supportCase.getId()))
                    .toList();
        }

        return CaseDetailResponse.builder()
                .supportCase(supportCase)
                .notes(notes)
                .history(history)
                .assignments(assignments)
                .linkedCases(linkedCases)
                .feedback(feedback)
                .build();
    }

    @Transactional
    public SupportCase assignCase(Long caseId, AssignCaseRequest request, User actor) {
        SupportCase supportCase = caseRepository.findById(caseId)
                .orElseThrow(() -> new IllegalArgumentException("Support case not found"));

        validateStaffOrAdminAccess(supportCase, actor);

        Long targetStaffId = (request.getStaffId() != null) ? request.getStaffId() : actor.getId();
        User assignee = userRepository.findById(targetStaffId)
                .orElseThrow(() -> new IllegalArgumentException("Target staff member not found"));

        supportCase.setAssignedStaff(assignee);
        if (supportCase.getStatus() == CaseStatus.SUBMITTED) {
            supportCase.setStatus(CaseStatus.ASSIGNED);
        }
        supportCase.setAiReviewedByStaff(true);

        SupportCase saved = caseRepository.save(supportCase);

        CaseAssignment assignment = CaseAssignment.builder()
                .supportCase(saved)
                .assignedTo(assignee)
                .assignedBy(actor)
                .assignmentNote(request.getNote())
                .build();
        assignmentRepository.save(assignment);

        recordHistory(saved, actor, "CASE_ASSIGNED",
                "Assigned to " + assignee.getFullName() + (request.getNote() != null && !request.getNote().isBlank() ? " (" + request.getNote() + ")" : ""));

        notificationService.notifyUser(
                saved.getStudent(),
                saved,
                "Case Assigned: " + saved.getCaseNumber(),
                "Your case is now assigned to " + assignee.getFullName() + " (" + saved.getDepartment().getName() + ")."
        );

        if (!assignee.getId().equals(actor.getId())) {
            notificationService.notifyUser(
                    assignee,
                    saved,
                    "Case Assigned to You: " + saved.getCaseNumber(),
                    actor.getFullName() + " assigned case " + saved.getCaseNumber() + " to you."
            );
        }

        return saved;
    }

    @Transactional
    public SupportCase updateCase(Long caseId, UpdateCaseStatusRequest request, User actor) {
        SupportCase supportCase = caseRepository.findById(caseId)
                .orElseThrow(() -> new IllegalArgumentException("Support case not found"));

        validateStaffOrAdminAccess(supportCase, actor);

        List<String> changes = new ArrayList<>();

        if (request.getDepartmentId() != null && !request.getDepartmentId().equals(supportCase.getDepartment().getId())) {
            Department newDept = departmentRepository.findById(request.getDepartmentId())
                    .orElseThrow(() -> new IllegalArgumentException("Target department not found"));
            String oldDeptName = supportCase.getDepartment().getName();
            supportCase.setDepartment(newDept);
            supportCase.setAssignedStaff(null);
            supportCase.setDueAt(LocalDateTime.now().plusHours(newDept.getSlaHours()));
            changes.add("Re-routed from " + oldDeptName + " to " + newDept.getName());
        }

        if (request.getPriority() != null && request.getPriority() != supportCase.getPriority()) {
            changes.add("Priority changed from " + supportCase.getPriority() + " to " + request.getPriority());
            supportCase.setPriority(request.getPriority());
        }

        if (request.getAiReviewedByStaff() != null && request.getAiReviewedByStaff()) {
            supportCase.setAiReviewedByStaff(true);
            changes.add("AI triage classification verified by staff");
        }

        if (request.getStatus() != null && request.getStatus() != supportCase.getStatus()) {
            CaseStatus oldStatus = supportCase.getStatus();
            supportCase.setStatus(request.getStatus());
            changes.add("Status changed from " + oldStatus + " to " + request.getStatus());

            if (request.getStatus() == CaseStatus.RESOLVED || request.getStatus() == CaseStatus.CLOSED) {
                supportCase.setResolvedAt(LocalDateTime.now());
                supportCase.setEscalated(false);
            }
        }

        SupportCase saved = caseRepository.save(supportCase);

        if (request.getNote() != null && !request.getNote().isBlank()) {
            CaseNote note = CaseNote.builder()
                    .supportCase(saved)
                    .author(actor)
                    .content(request.getNote().trim())
                    .internalOnly(false)
                    .build();
            noteRepository.save(note);
            changes.add("Added response note");
        }

        String summaryDetail = changes.isEmpty() ? "Case details updated" : String.join("; ", changes);
        recordHistory(saved, actor, "CASE_UPDATED", summaryDetail);

        String notifTitle = (saved.getStatus() == CaseStatus.RESOLVED)
                ? "Case Resolved: " + saved.getCaseNumber()
                : "Case Updated: " + saved.getCaseNumber();

        String notifMsg = (saved.getStatus() == CaseStatus.RESOLVED)
                ? "Your request '" + saved.getSubject() + "' has been marked as RESOLVED. Please share your feedback!"
                : "Update on '" + saved.getSubject() + "': " + summaryDetail;

        notificationService.notifyUser(saved.getStudent(), saved, notifTitle, notifMsg);

        return saved;
    }

    @Transactional
    public CaseNote addNote(Long caseId, AddNoteRequest request, User actor) {
        SupportCase supportCase = caseRepository.findById(caseId)
                .orElseThrow(() -> new IllegalArgumentException("Support case not found"));

        validateAccess(supportCase, actor);

        boolean internal = (actor.getRole() != Role.STUDENT) && request.isInternalOnly();

        CaseNote note = CaseNote.builder()
                .supportCase(supportCase)
                .author(actor)
                .content(request.getContent().trim())
                .internalOnly(internal)
                .build();

        CaseNote savedNote = noteRepository.save(note);

        recordHistory(supportCase, actor, internal ? "INTERNAL_NOTE_ADDED" : "MESSAGE_POSTED",
                actor.getFullName() + " posted a " + (internal ? "internal note" : "message") + ".");

        if (actor.getRole() == Role.STUDENT) {
            if (supportCase.getStatus() == CaseStatus.AWAITING_STUDENT) {
                supportCase.setStatus(CaseStatus.IN_PROGRESS);
                caseRepository.save(supportCase);
            }
            if (supportCase.getAssignedStaff() != null) {
                notificationService.notifyUser(
                        supportCase.getAssignedStaff(),
                        supportCase,
                        "Student Reply on " + supportCase.getCaseNumber(),
                        actor.getFullName() + " replied on case " + supportCase.getCaseNumber()
                );
            }
        } else if (!internal) {
            notificationService.notifyUser(
                    supportCase.getStudent(),
                    supportCase,
                    "New Message on " + supportCase.getCaseNumber(),
                    actor.getFullName() + " sent a message regarding '" + supportCase.getSubject() + "'."
            );
        }

        return savedNote;
    }

    @Transactional
    public Feedback submitFeedback(Long caseId, FeedbackRequest request, User student) {
        SupportCase supportCase = caseRepository.findById(caseId)
                .orElseThrow(() -> new IllegalArgumentException("Support case not found"));

        if (!supportCase.getStudent().getId().equals(student.getId())) {
            throw new AccessDeniedException("You can only submit feedback for your own cases.");
        }

        if (supportCase.getStatus() != CaseStatus.RESOLVED && supportCase.getStatus() != CaseStatus.CLOSED) {
            throw new IllegalStateException("Feedback can only be submitted after a case is resolved.");
        }

        if (feedbackRepository.findBySupportCaseId(caseId).isPresent()) {
            throw new IllegalStateException("Feedback has already been submitted for this case.");
        }

        Feedback feedback = Feedback.builder()
                .supportCase(supportCase)
                .student(student)
                .rating(request.getRating())
                .comment(request.getComment())
                .build();

        Feedback saved = feedbackRepository.save(feedback);
        recordHistory(supportCase, student, "FEEDBACK_SUBMITTED",
                "Student rated support " + request.getRating() + "/5.");

        return saved;
    }

    public void validateAccess(SupportCase supportCase, User user) {
        if (user.getRole() == Role.ADMIN) {
            return;
        }
        if (user.getRole() == Role.STUDENT) {
            if (!supportCase.getStudent().getId().equals(user.getId())) {
                throw new AccessDeniedException("Students can only access their own support cases.");
            }
            return;
        }
        if (user.getRole() == Role.STAFF) {
            if (user.getDepartment() == null || !supportCase.getDepartment().getId().equals(user.getDepartment().getId())) {
                throw new AccessDeniedException("Staff can only access cases assigned to their department.");
            }
        }
    }

    private void validateStaffOrAdminAccess(SupportCase supportCase, User user) {
        if (user.getRole() == Role.STUDENT) {
            throw new AccessDeniedException("Students cannot perform staff case management actions.");
        }
        validateAccess(supportCase, user);
    }

    public void recordHistory(SupportCase supportCase, User actor, String action, String details) {
        CaseHistory history = CaseHistory.builder()
                .supportCase(supportCase)
                .actor(actor)
                .action(action)
                .details(details)
                .build();
        historyRepository.save(history);
    }

    private String generateCaseNumber() {
        String datePart = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        int rand = ThreadLocalRandom.current().nextInt(1000, 9999);
        return "SC-" + datePart + "-" + rand;
    }
}
