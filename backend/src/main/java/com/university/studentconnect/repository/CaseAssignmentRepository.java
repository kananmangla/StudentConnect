package com.university.studentconnect.repository;

import com.university.studentconnect.model.CaseAssignment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CaseAssignmentRepository extends JpaRepository<CaseAssignment, Long> {
    List<CaseAssignment> findBySupportCaseIdOrderByAssignedAtDesc(Long caseId);
}
