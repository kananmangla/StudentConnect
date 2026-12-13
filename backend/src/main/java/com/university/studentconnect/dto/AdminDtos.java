package com.university.studentconnect.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

public class AdminDtos {

    @Data
    public static class CreateUserRequest {
        private String fullName;
        private String email;
        private String password;
        private String role;
        private String studentId;
        private Long departmentId;
    }

    @Data
    public static class UpdateUserRequest {
        private String fullName;
        private String role;
        private Long departmentId;
        private Boolean active;
    }

    @Data
    public static class DepartmentRequest {
        private String name;
        private String code;
        private String description;
        private int slaHours;
        private Boolean active;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AnalyticsResponse {
        private long totalCases;
        private long openCases;
        private long inProgressCases;
        private long resolvedCases;
        private long overdueCases;
        private double averageResolutionHours;
        private double averageFeedbackRating;
        private List<DepartmentStat> departmentStats;
        private Map<String, Long> priorityBreakdown;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DepartmentStat {
        private Long departmentId;
        private String departmentName;
        private String departmentCode;
        private long totalCases;
        private long activeCases;
        private long resolvedCases;
        private long escalatedCases;
    }
}
