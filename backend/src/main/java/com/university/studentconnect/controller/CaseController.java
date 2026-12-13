package com.university.studentconnect.controller;

import com.university.studentconnect.dto.CaseDtos.*;
import com.university.studentconnect.model.*;
import com.university.studentconnect.model.enums.Role;
import com.university.studentconnect.repository.DepartmentRepository;
import com.university.studentconnect.repository.UserRepository;
import com.university.studentconnect.service.SupportCaseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CaseController {

    private final SupportCaseService caseService;
    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;

    private User getAuthenticatedUser(Authentication auth) {
        return userRepository.findByEmailIgnoreCase(auth.getName())
                .orElseThrow(() -> new IllegalArgumentException("Authenticated user not found"));
    }

    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("StudentConnect API is running");
    }

    @GetMapping("/departments/public")
    public ResponseEntity<List<Department>> getDepartments() {
        return ResponseEntity.ok(departmentRepository.findAll());
    }

    @PostMapping("/student/cases")
    public ResponseEntity<List<SupportCase>> submitRequest(
            @Valid @RequestBody CreateCaseRequest request,
            Authentication auth
    ) {
        User student = getAuthenticatedUser(auth);
        return ResponseEntity.ok(caseService.submitStudentRequest(student, request));
    }

    @GetMapping("/student/cases")
    public ResponseEntity<List<SupportCase>> getStudentCases(Authentication auth) {
        User student = getAuthenticatedUser(auth);
        return ResponseEntity.ok(caseService.getCasesForStudent(student));
    }

    @GetMapping("/staff/cases")
    public ResponseEntity<List<SupportCase>> getStaffCases(Authentication auth) {
        User staff = getAuthenticatedUser(auth);
        return ResponseEntity.ok(caseService.getCasesForStaff(staff));
    }

    @GetMapping("/staff/colleagues")
    public ResponseEntity<List<User>> getDepartmentColleagues(Authentication auth) {
        User user = getAuthenticatedUser(auth);
        if (user.getRole() == Role.ADMIN) {
            return ResponseEntity.ok(userRepository.findByRole(Role.STAFF));
        }
        if (user.getDepartment() == null) {
            return ResponseEntity.ok(List.of());
        }
        return ResponseEntity.ok(userRepository.findByDepartmentIdAndRole(user.getDepartment().getId(), Role.STAFF));
    }

    @GetMapping("/cases/{id}")
    public ResponseEntity<CaseDetailResponse> getCaseDetails(@PathVariable Long id, Authentication auth) {
        User user = getAuthenticatedUser(auth);
        return ResponseEntity.ok(caseService.getCaseDetail(id, user));
    }

    @PostMapping("/staff/cases/{id}/assign")
    public ResponseEntity<SupportCase> assignCase(
            @PathVariable Long id,
            @RequestBody AssignCaseRequest request,
            Authentication auth
    ) {
        User actor = getAuthenticatedUser(auth);
        return ResponseEntity.ok(caseService.assignCase(id, request, actor));
    }

    @PutMapping("/staff/cases/{id}")
    public ResponseEntity<SupportCase> updateCase(
            @PathVariable Long id,
            @RequestBody UpdateCaseStatusRequest request,
            Authentication auth
    ) {
        User actor = getAuthenticatedUser(auth);
        return ResponseEntity.ok(caseService.updateCase(id, request, actor));
    }

    @PostMapping("/cases/{id}/notes")
    public ResponseEntity<CaseNote> addNote(
            @PathVariable Long id,
            @Valid @RequestBody AddNoteRequest request,
            Authentication auth
    ) {
        User actor = getAuthenticatedUser(auth);
        return ResponseEntity.ok(caseService.addNote(id, request, actor));
    }

    @PostMapping("/student/cases/{id}/feedback")
    public ResponseEntity<Feedback> submitFeedback(
            @PathVariable Long id,
            @Valid @RequestBody FeedbackRequest request,
            Authentication auth
    ) {
        User student = getAuthenticatedUser(auth);
        return ResponseEntity.ok(caseService.submitFeedback(id, request, student));
    }
}
