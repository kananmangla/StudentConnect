package com.university.studentconnect.dto;

import com.university.studentconnect.model.enums.Priority;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TriageResult {
    private String category;
    private String primaryDepartmentCode;
    @Builder.Default
    private List<String> secondaryDepartmentCodes = new ArrayList<>();
    private Priority priority;
    private String summary;
    private boolean sensitive;
    private boolean aiGenerated;
}
