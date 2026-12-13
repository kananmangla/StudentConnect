package com.university.studentconnect.repository;

import com.university.studentconnect.model.CaseNote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CaseNoteRepository extends JpaRepository<CaseNote, Long> {
    List<CaseNote> findBySupportCaseIdOrderByCreatedAtAsc(Long caseId);
    List<CaseNote> findBySupportCaseIdAndInternalOnlyFalseOrderByCreatedAtAsc(Long caseId);
}
