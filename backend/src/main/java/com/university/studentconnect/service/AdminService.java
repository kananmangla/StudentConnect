package com.university.studentconnect.service;

import com.university.studentconnect.dto.AdminDtos.*;
import com.university.studentconnect.model.Department;
import com.university.studentconnect.model.Feedback;
import com.university.studentconnect.model.SupportCase;
import com.university.studentconnect.model.User;
import com.university.studentconnect.model.enums.CaseStatus;
import com.university.studentconnect.model.enums.Priority;
import com.university.studentconnect.model.enums.Role;
import com.university.studentconnect.repository.DepartmentRepository;
import com.university.studentconnect.repository.FeedbackRepository;
import com.university.studentconnect.repository.SupportCaseRepository;
import com.university.studentconnect.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.*;

@Service
@RequiredArgsConstructor
public class AdminService {

    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final SupportCaseRepository caseRepository;
    private final FeedbackRepository feedbackRepository;
    private final PasswordEncoder passwordEncoder;

    public AnalyticsResponse getAnalytics() {
        List<SupportCase> allCases = caseRepository.findAll();
        List<Department> departments = departmentRepository.findAll();
        List<Feedback> feedbacks = feedbackRepository.findAll();

        long total = allCases.size();
        long open = allCases.stream().filter(c -> c.getStatus() == CaseStatus.SUBMITTED || c.getStatus() == CaseStatus.ASSIGNED).count();
        long inProgress = allCases.stream().filter(c -> c.getStatus() == CaseStatus.IN_PROGRESS || c.getStatus() == CaseStatus.AWAITING_STUDENT).count();
        long resolved = allCases.stream().filter(c -> c.getStatus() == CaseStatus.RESOLVED || c.getStatus() == CaseStatus.CLOSED).count();
        long overdue = allCases.stream().filter(c -> c.isEscalated() && c.getStatus() != CaseStatus.RESOLVED && c.getStatus() != CaseStatus.CLOSED).count();

        double avgResolutionHours = allCases.stream()
                .filter(c -> c.getResolvedAt() != null && c.getCreatedAt() != null)
                .mapToDouble(c -> Duration.between(c.getCreatedAt(), c.getResolvedAt()).toMinutes() / 60.0)
                .average()
                .orElse(0.0);

        double avgRating = feedbacks.stream()
                .mapToInt(Feedback::getRating)
                .average()
                .orElse(0.0);

        List<DepartmentStat> deptStats = new ArrayList<>();
        for (Department d : departments) {
            List<SupportCase> deptCases = allCases.stream()
                    .filter(c -> c.getDepartment().getId().equals(d.getId()))
                    .toList();

            long dTotal = deptCases.size();
            long dResolved = deptCases.stream().filter(c -> c.getStatus() == CaseStatus.RESOLVED || c.getStatus() == CaseStatus.CLOSED).count();
            long dActive = dTotal - dResolved;
            long dEscalated = deptCases.stream().filter(c -> c.isEscalated() && c.getStatus() != CaseStatus.RESOLVED && c.getStatus() != CaseStatus.CLOSED).count();

            deptStats.add(DepartmentStat.builder()
                    .departmentId(d.getId())
                    .departmentName(d.getName())
                    .departmentCode(d.getCode())
                    .totalCases(dTotal)
                    .activeCases(dActive)
                    .resolvedCases(dResolved)
                    .escalatedCases(dEscalated)
                    .build());
        }

        Map<String, Long> priorityBreakdown = new LinkedHashMap<>();
        for (Priority p : Priority.values()) {
            long count = allCases.stream().filter(c -> c.getPriority() == p).count();
            priorityBreakdown.put(p.name(), count);
        }

        return AnalyticsResponse.builder()
                .totalCases(total)
                .openCases(open)
                .inProgressCases(inProgress)
                .resolvedCases(resolved)
                .overdueCases(overdue)
                .averageResolutionHours(Math.round(avgResolutionHours * 10.0) / 10.0)
                .averageFeedbackRating(Math.round(avgRating * 10.0) / 10.0)
                .departmentStats(deptStats)
                .priorityBreakdown(priorityBreakdown)
                .build();
    }

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    public User createUser(CreateUserRequest request) {
        if (userRepository.existsByEmailIgnoreCase(request.getEmail())) {
            throw new IllegalArgumentException("Email already registered");
        }
        Role role = Role.valueOf(request.getRole().toUpperCase());
        Department dept = null;
        if (request.getDepartmentId() != null) {
            dept = departmentRepository.findById(request.getDepartmentId())
                    .orElseThrow(() -> new IllegalArgumentException("Department not found"));
        }

        User user = User.builder()
                .fullName(request.getFullName().trim())
                .email(request.getEmail().trim().toLowerCase())
                .password(passwordEncoder.encode(request.getPassword() != null && !request.getPassword().isBlank() ? request.getPassword() : "password123"))
                .role(role)
                .studentId(role == Role.STUDENT ? request.getStudentId() : null)
                .department(role == Role.STAFF ? dept : null)
                .active(true)
                .build();

        return userRepository.save(user);
    }

    public User updateUser(Long id, UpdateUserRequest request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        if (request.getFullName() != null && !request.getFullName().isBlank()) {
            user.setFullName(request.getFullName().trim());
        }
        if (request.getRole() != null) {
            user.setRole(Role.valueOf(request.getRole().toUpperCase()));
        }
        if (request.getDepartmentId() != null) {
            Department dept = departmentRepository.findById(request.getDepartmentId())
                    .orElseThrow(() -> new IllegalArgumentException("Department not found"));
            user.setDepartment(dept);
        }
        if (request.getActive() != null) {
            user.setActive(request.getActive());
        }
        return userRepository.save(user);
    }

    public List<Department> getAllDepartments() {
        return departmentRepository.findAll();
    }

    public Department createDepartment(DepartmentRequest request) {
        Department dept = Department.builder()
                .name(request.getName().trim())
                .code(request.getCode().trim().toUpperCase())
                .description(request.getDescription())
                .slaHours(request.getSlaHours() > 0 ? request.getSlaHours() : 48)
                .active(request.getActive() == null || request.getActive())
                .build();
        return departmentRepository.save(dept);
    }

    public Department updateDepartment(Long id, DepartmentRequest request) {
        Department dept = departmentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Department not found"));
        if (request.getName() != null && !request.getName().isBlank()) dept.setName(request.getName().trim());
        if (request.getCode() != null && !request.getCode().isBlank()) dept.setCode(request.getCode().trim().toUpperCase());
        if (request.getDescription() != null) dept.setDescription(request.getDescription());
        if (request.getSlaHours() > 0) dept.setSlaHours(request.getSlaHours());
        if (request.getActive() != null) dept.setActive(request.getActive());
        return departmentRepository.save(dept);
    }
}
