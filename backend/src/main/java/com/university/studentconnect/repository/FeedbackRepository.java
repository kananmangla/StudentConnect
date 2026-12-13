package com.university.studentconnect.repository;

import com.university.studentconnect.model.Feedback;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface FeedbackRepository extends JpaRepository<Feedback, Long> {
    Optional<Feedback> findBySupportCaseId(Long caseId);
}
