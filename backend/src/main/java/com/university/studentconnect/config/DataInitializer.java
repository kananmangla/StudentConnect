package com.university.studentconnect.config;

import com.university.studentconnect.model.*;
import com.university.studentconnect.model.enums.CaseStatus;
import com.university.studentconnect.model.enums.Priority;
import com.university.studentconnect.model.enums.Role;
import com.university.studentconnect.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final SupportCaseRepository caseRepository;
    private final CaseNoteRepository noteRepository;
    private final CaseHistoryRepository historyRepository;
    private final NotificationRepository notificationRepository;
    private final FeedbackRepository feedbackRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        if (departmentRepository.count() > 0) {
            return;
        }

        log.info("Seeding StudentConnect realistic sample departments, users, and cases...");

        Department academic = departmentRepository.save(Department.builder()
                .name("Academic Support")
                .code("ACADEMIC")
                .description("Course registration, exam schedules, grading appeals, and academic advising.")
                .slaHours(48)
                .build());

        Department financial = departmentRepository.save(Department.builder()
                .name("Financial Aid")
                .code("FINANCIAL")
                .description("Scholarships, semester fee deferrals, student loans, and tuition billing.")
                .slaHours(24)
                .build());

        Department wellbeing = departmentRepository.save(Department.builder()
                .name("Student Wellbeing")
                .code("WELLBEING")
                .description("Confidential counseling, mental health support, stress management, and crisis intervention.")
                .slaHours(12)
                .build());

        Department career = departmentRepository.save(Department.builder()
                .name("Career Services")
                .code("CAREER")
                .description("Internships, campus placements, resume reviews, and employer connections.")
                .slaHours(72)
                .build());

        Department general = departmentRepository.save(Department.builder()
                .name("General Support")
                .code("GENERAL")
                .description("Campus ID cards, hostel facilities, library access, and general administration.")
                .slaHours(48)
                .build());

        String defaultPwd = passwordEncoder.encode("password123");

        userRepository.save(User.builder()
                .fullName("Dr. Kavita Rao")
                .email("admin@university.edu")
                .password(defaultPwd)
                .role(Role.ADMIN)
                .build());

        User aarav = userRepository.save(User.builder()
                .fullName("Aarav Sharma")
                .email("aarav.sharma@university.edu")
                .password(defaultPwd)
                .role(Role.STUDENT)
                .studentId("STU-2026-1042")
                .build());

        User priya = userRepository.save(User.builder()
                .fullName("Priya Patel")
                .email("priya.patel@university.edu")
                .password(defaultPwd)
                .role(Role.STUDENT)
                .studentId("STU-2026-1089")
                .build());

        User financeStaff = userRepository.save(User.builder()
                .fullName("Meera Nair")
                .email("finance.staff@university.edu")
                .password(defaultPwd)
                .role(Role.STAFF)
                .department(financial)
                .build());

        User academicStaff = userRepository.save(User.builder()
                .fullName("Prof. Vikram Mehta")
                .email("academic.staff@university.edu")
                .password(defaultPwd)
                .role(Role.STAFF)
                .department(academic)
                .build());

        User wellbeingStaff = userRepository.save(User.builder()
                .fullName("Dr. Ananya Sen")
                .email("wellbeing.staff@university.edu")
                .password(defaultPwd)
                .role(Role.STAFF)
                .department(wellbeing)
                .build());

        userRepository.save(User.builder()
                .fullName("Rohan Verma")
                .email("career.staff@university.edu")
                .password(defaultPwd)
                .role(Role.STAFF)
                .department(career)
                .build());

        userRepository.save(User.builder()
                .fullName("Suresh Iyer")
                .email("general.staff@university.edu")
                .password(defaultPwd)
                .role(Role.STAFF)
                .department(general)
                .build());

        SupportCase case1 = caseRepository.save(SupportCase.builder()
                .caseNumber("SC-20261210-4821")
                .student(aarav)
                .department(financial)
                .assignedStaff(financeStaff)
                .subject("Merit Scholarship Disbursement Delay")
                .description("My merit scholarship has not arrived yet, and the portal shows a fee hold preventing me from registering for next semester's electives.")
                .aiCategory("Tuition, Scholarship & Billing")
                .aiSummary("Merit scholarship delay causing a semester fee hold on course registration.")
                .aiRecommendedDepartment("Financial Aid")
                .aiRecommendedPriority(Priority.HIGH)
                .sensitiveFlag(false)
                .aiReviewedByStaff(true)
                .priority(Priority.HIGH)
                .status(CaseStatus.IN_PROGRESS)
                .dueAt(LocalDateTime.now().plusHours(16))
                .createdAt(LocalDateTime.now().minusHours(8))
                .updatedAt(LocalDateTime.now().minusHours(2))
                .build());

        historyRepository.save(CaseHistory.builder()
                .supportCase(case1)
                .actor(aarav)
                .action("CASE_SUBMITTED")
                .details("Submitted by student. Routed to Financial Aid (Priority: HIGH).")
                .timestamp(LocalDateTime.now().minusHours(8))
                .build());

        noteRepository.save(CaseNote.builder()
                .supportCase(case1)
                .author(financeStaff)
                .content("Hello Aarav, I have verified your scholarship approval letter. We are placing a temporary 14-day fee hold waiver so you can register for classes today while funds clear.")
                .internalOnly(false)
                .createdAt(LocalDateTime.now().minusHours(2))
                .build());

        SupportCase case2 = caseRepository.save(SupportCase.builder()
                .caseNumber("SC-20261211-1934")
                .student(priya)
                .department(wellbeing)
                .subject("Severe Exam Anxiety & Burnout")
                .description("I have been experiencing severe anxiety and insomnia ahead of final exams and am struggling to keep up with coursework.")
                .aiCategory("Student Wellbeing & Counseling")
                .aiSummary("Student experiencing severe exam-related anxiety and sleep disruption.")
                .aiRecommendedDepartment("Student Wellbeing")
                .aiRecommendedPriority(Priority.HIGH)
                .sensitiveFlag(true)
                .aiReviewedByStaff(false)
                .priority(Priority.HIGH)
                .status(CaseStatus.SUBMITTED)
                .dueAt(LocalDateTime.now().plusHours(10))
                .createdAt(LocalDateTime.now().minusHours(2))
                .updatedAt(LocalDateTime.now().minusHours(2))
                .build());

        SupportCase case3 = caseRepository.save(SupportCase.builder()
                .caseNumber("SC-20261208-7710")
                .student(priya)
                .department(academic)
                .subject("Lab Credit Transfer Discrepancy")
                .description("My summer exchange lab credits are still showing as pending on my degree audit.")
                .aiCategory("Academic Advising & Coursework")
                .aiSummary("Exchange lab credits missing from student degree audit.")
                .aiRecommendedDepartment("Academic Support")
                .aiRecommendedPriority(Priority.MEDIUM)
                .sensitiveFlag(false)
                .aiReviewedByStaff(true)
                .priority(Priority.HIGH)
                .status(CaseStatus.ASSIGNED)
                .assignedStaff(academicStaff)
                .escalated(true)
                .escalationReason("SLA deadline (48h) exceeded without resolution.")
                .dueAt(LocalDateTime.now().minusHours(5))
                .createdAt(LocalDateTime.now().minusHours(53))
                .updatedAt(LocalDateTime.now().minusHours(5))
                .build());

        SupportCase case4 = caseRepository.save(SupportCase.builder()
                .caseNumber("SC-20261205-3302")
                .student(aarav)
                .department(academic)
                .assignedStaff(academicStaff)
                .subject("Elective Course Add/Drop Permission")
                .description("Need departmental approval to enroll in CS-402 Distributed Systems.")
                .aiCategory("Academic Advising & Coursework")
                .aiSummary("Requesting prerequisite override for CS-402 Distributed Systems.")
                .aiRecommendedDepartment("Academic Support")
                .aiRecommendedPriority(Priority.LOW)
                .sensitiveFlag(false)
                .aiReviewedByStaff(true)
                .priority(Priority.LOW)
                .status(CaseStatus.RESOLVED)
                .dueAt(LocalDateTime.now().minusDays(3))
                .createdAt(LocalDateTime.now().minusDays(5))
                .updatedAt(LocalDateTime.now().minusDays(4))
                .resolvedAt(LocalDateTime.now().minusDays(4))
                .build());

        feedbackRepository.save(Feedback.builder()
                .supportCase(case4)
                .student(aarav)
                .rating(5)
                .comment("Quick override approval! Thank you Prof. Mehta.")
                .submittedAt(LocalDateTime.now().minusDays(4))
                .build());

        notificationRepository.save(Notification.builder()
                .recipient(aarav)
                .caseId(case1.getId())
                .caseNumber(case1.getCaseNumber())
                .title("New Message on " + case1.getCaseNumber())
                .message("Meera Nair sent a message regarding 'Merit Scholarship Disbursement Delay'.")
                .isRead(false)
                .build());

        notificationRepository.save(Notification.builder()
                .recipient(wellbeingStaff)
                .caseId(case2.getId())
                .caseNumber(case2.getCaseNumber())
                .title("Sensitive Case Requires Review: " + case2.getCaseNumber())
                .message("New high-priority wellbeing request submitted by Priya Patel.")
                .isRead(false)
                .build());

        log.info("Database seeding completed successfully.");
    }
}
