package com.university.studentconnect.repository;

import com.university.studentconnect.model.SupportCase;
import com.university.studentconnect.model.enums.CaseStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface SupportCaseRepository extends JpaRepository<SupportCase, Long> {
    List<SupportCase> findByStudentIdOrderByCreatedAtDesc(Long studentId);
    List<SupportCase> findByDepartmentIdOrderByCreatedAtDesc(Long departmentId);
    List<SupportCase> findAllByOrderByCreatedAtDesc();
    List<SupportCase> findByLinkedCaseGroupId(String linkedCaseGroupId);
    List<SupportCase> findByStatusNotInAndDueAtBeforeAndEscalatedFalse(
            List<CaseStatus> terminalStatuses, LocalDateTime now);
    long countByStatus(CaseStatus status);
    long countByEscalatedTrueAndStatusNotIn(List<CaseStatus> terminalStatuses);
}
