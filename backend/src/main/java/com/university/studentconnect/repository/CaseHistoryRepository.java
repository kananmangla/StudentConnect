package com.university.studentconnect.repository;

import com.university.studentconnect.model.CaseHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CaseHistoryRepository extends JpaRepository<CaseHistory, Long> {
    List<CaseHistory> findBySupportCaseIdOrderByTimestampAsc(Long caseId);
}
