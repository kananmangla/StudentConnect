package com.university.studentconnect;

import com.university.studentconnect.dto.CaseDtos.CreateCaseRequest;
import com.university.studentconnect.dto.TriageResult;
import com.university.studentconnect.model.Department;
import com.university.studentconnect.model.SupportCase;
import com.university.studentconnect.model.User;
import com.university.studentconnect.model.enums.Priority;
import com.university.studentconnect.model.enums.Role;
import com.university.studentconnect.repository.*;
import com.university.studentconnect.service.AiTriageService;
import com.university.studentconnect.service.NotificationService;
import com.university.studentconnect.service.SupportCaseService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SupportCaseServiceTest {

    @Mock private SupportCaseRepository caseRepository;
    @Mock private DepartmentRepository departmentRepository;
    @Mock private UserRepository userRepository;
    @Mock private CaseAssignmentRepository assignmentRepository;
    @Mock private CaseNoteRepository noteRepository;
    @Mock private CaseHistoryRepository historyRepository;
    @Mock private FeedbackRepository feedbackRepository;
    @Mock private AiTriageService aiTriageService;
    @Mock private NotificationService notificationService;

    @InjectMocks
    private SupportCaseService supportCaseService;

    @Test
    void submitStudentRequestRoutesToRecommendedDepartment() {
        User student = User.builder().id(1L).fullName("Aarav").role(Role.STUDENT).build();
        Department finDept = Department.builder().id(2L).name("Financial Aid").code("FINANCIAL").slaHours(24).build();

        CreateCaseRequest req = new CreateCaseRequest();
        req.setSubject("Scholarship Delay");
        req.setDescription("My scholarship has not arrived, and I am unable to pay my semester fee.");

        when(aiTriageService.analyzeRequest(any(), any())).thenReturn(
                TriageResult.builder()
                        .category("Tuition & Billing")
                        .primaryDepartmentCode("FINANCIAL")
                        .secondaryDepartmentCodes(List.of())
                        .priority(Priority.HIGH)
                        .summary("Scholarship delay")
                        .sensitive(false)
                        .aiGenerated(true)
                        .build()
        );
        when(departmentRepository.findByCodeIgnoreCase("FINANCIAL")).thenReturn(Optional.of(finDept));
        when(caseRepository.save(any(SupportCase.class))).thenAnswer(inv -> {
            SupportCase sc = inv.getArgument(0);
            sc.setId(100L);
            return sc;
        });
        when(userRepository.findByDepartmentIdAndRole(2L, Role.STAFF)).thenReturn(List.of());

        List<SupportCase> result = supportCaseService.submitStudentRequest(student, req);

        assertEquals(1, result.size());
        assertEquals("Financial Aid", result.get(0).getDepartment().getName());
        assertEquals(Priority.HIGH, result.get(0).getPriority());
        verify(notificationService, times(1)).notifyUser(eq(student), any(), any(), any());
    }

    @Test
    void studentCannotAccessAnotherStudentsCase() {
        User owner = User.builder().id(1L).role(Role.STUDENT).build();
        User intruder = User.builder().id(2L).role(Role.STUDENT).build();
        SupportCase sc = SupportCase.builder().id(10L).student(owner).build();

        assertThrows(AccessDeniedException.class, () -> supportCaseService.validateAccess(sc, intruder));
    }
}
