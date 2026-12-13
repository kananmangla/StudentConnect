package com.university.studentconnect.service;

import com.university.studentconnect.model.SupportCase;
import com.university.studentconnect.model.User;
import com.university.studentconnect.model.enums.CaseStatus;
import com.university.studentconnect.model.enums.Priority;
import com.university.studentconnect.model.enums.Role;
import com.university.studentconnect.repository.SupportCaseRepository;
import com.university.studentconnect.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class EscalationSchedulerService {

    private final SupportCaseRepository caseRepository;
    private final UserRepository userRepository;
    private final SupportCaseService supportCaseService;
    private final NotificationService notificationService;

    @Scheduled(fixedDelayString = "${app.escalation.check-interval-ms:60000}")
    @Transactional
    public void escalateOverdueCases() {
        List<CaseStatus> terminalStatuses = List.of(CaseStatus.RESOLVED, CaseStatus.CLOSED);
        List<SupportCase> overdueCases = caseRepository.findByStatusNotInAndDueAtBeforeAndEscalatedFalse(
                terminalStatuses, LocalDateTime.now());

        if (overdueCases.isEmpty()) {
            return;
        }

        List<User> admins = userRepository.findByRole(Role.ADMIN);

        for (SupportCase sc : overdueCases) {
            sc.setEscalated(true);
            sc.setEscalationReason("SLA deadline (" + sc.getDepartment().getSlaHours() + "h) exceeded without resolution.");
            if (sc.getPriority() == Priority.LOW || sc.getPriority() == Priority.MEDIUM) {
                sc.setPriority(Priority.HIGH);
            }
            caseRepository.save(sc);

            supportCaseService.recordHistory(sc, null, "AUTO_ESCALATED",
                    "Smart Escalation triggered: SLA deadline exceeded.");

            for (User admin : admins) {
                notificationService.notifyUser(
                        admin,
                        sc,
                        "SLA Escalation: " + sc.getCaseNumber(),
                        "Case " + sc.getCaseNumber() + " in " + sc.getDepartment().getName() + " has exceeded its SLA deadline."
                );
            }
            log.info("Escalated overdue case {}", sc.getCaseNumber());
        }
    }
}
