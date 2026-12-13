package com.university.studentconnect;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.university.studentconnect.dto.TriageResult;
import com.university.studentconnect.model.enums.Priority;
import com.university.studentconnect.service.AiTriageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AiTriageServiceTest {

    private AiTriageService aiTriageService;

    @BeforeEach
    void setUp() {
        @SuppressWarnings("unchecked")
        ObjectProvider<org.springframework.ai.chat.client.ChatClient.Builder> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(null);
        aiTriageService = new AiTriageService(provider, new ObjectMapper());
    }

    @Test
    void shouldClassifyScholarshipAndFeeConcernToFinancialAid() {
        TriageResult result = aiTriageService.analyzeRequest(
                "Semester Fee Issue",
                "My scholarship has not arrived, and I am unable to pay my semester fee."
        );

        assertEquals("FINANCIAL", result.getPrimaryDepartmentCode());
        assertEquals(Priority.URGENT, result.getPriority());
        assertFalse(result.isSensitive());
    }

    @Test
    void shouldDetectMultiNeedConcernAcrossFinancialAndWellbeing() {
        TriageResult result = aiTriageService.analyzeRequest(
                "Overwhelmed by Tuition Hold and Exams",
                "I am having severe anxiety and panic because my scholarship delay is blocking my exam registration."
        );

        assertTrue(
                result.getPrimaryDepartmentCode().equals("FINANCIAL") ||
                result.getPrimaryDepartmentCode().equals("WELLBEING")
        );
        assertFalse(result.getSecondaryDepartmentCodes().isEmpty());
        assertTrue(result.isSensitive());
    }
}
