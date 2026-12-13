package com.university.studentconnect.dto;

import com.university.studentconnect.model.*;
import com.university.studentconnect.model.enums.CaseStatus;
import com.university.studentconnect.model.enums.Priority;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

public class CaseDtos {

    @Data
    public static class CreateCaseRequest {
        @NotBlank(message = "Subject is required")
        private String subject;

        @NotBlank(message = "Description is required")
        private String description;
    }

    @Data
    public static class UpdateCaseStatusRequest {
        private CaseStatus status;
        private Priority priority;
        private Long departmentId;
        private Boolean aiReviewedByStaff;
        private String note;
    }

    @Data
    public static class AssignCaseRequest {
        private Long staffId;
        private String note;
    }

    @Data
    public static class AddNoteRequest {
        @NotBlank(message = "Note content is required")
        private String content;
        private boolean internalOnly;
    }

    @Data
    public static class FeedbackRequest {
        @Min(1)
        @Max(5)
        private int rating;
        private String comment;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CaseDetailResponse {
        private SupportCase supportCase;
        private List<CaseNote> notes;
        private List<CaseHistory> history;
        private List<CaseAssignment> assignments;
        private List<SupportCase> linkedCases;
        private Feedback feedback;
    }
}
