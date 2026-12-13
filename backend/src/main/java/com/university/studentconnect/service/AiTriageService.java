package com.university.studentconnect.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.university.studentconnect.dto.TriageResult;
import com.university.studentconnect.model.enums.Priority;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
@Slf4j
public class AiTriageService {

    private final ChatClient chatClient;
    private final ObjectMapper objectMapper;

    @Value("${app.ai.enabled:true}")
    private boolean aiEnabled;

    public AiTriageService(ObjectProvider<ChatClient.Builder> chatClientBuilderProvider, ObjectMapper objectMapper) {
        ChatClient.Builder builder = chatClientBuilderProvider.getIfAvailable();
        this.chatClient = (builder != null) ? builder.build() : null;
        this.objectMapper = objectMapper;
    }

    public TriageResult analyzeRequest(String subject, String description) {
        if (aiEnabled && chatClient != null) {
            try {
                TriageResult aiResult = invokeSpringAi(subject, description);
                if (aiResult != null) {
                    return aiResult;
                }
            } catch (Exception ex) {
                log.warn("Spring AI LLM unreachable ({}). Using intelligent fallback triage.", ex.getMessage());
            }
        }
        return heuristicFallbackTriage(subject, description);
    }

    private TriageResult invokeSpringAi(String subject, String description) {
        String prompt = "You are an expert university student support triage assistant. "
                + "Analyze the student's support request and classify it into one or more university departments: "
                + "ACADEMIC, FINANCIAL, WELLBEING, CAREER, GENERAL. "
                + "Respond ONLY with valid JSON: "
                + "{\"category\": \"...\", \"primaryDepartmentCode\": \"FINANCIAL\", "
                + "\"secondaryDepartmentCodes\": [], \"priority\": \"HIGH\", "
                + "\"summary\": \"...\", \"sensitive\": false}. "
                + "Subject: " + subject + " | Description: " + description;

        String rawResponse = chatClient.prompt()
                .user(prompt)
                .call()
                .content();

        if (rawResponse == null || rawResponse.isBlank()) {
            return null;
        }

        String cleanedJson = extractJsonObject(rawResponse);
        try {
            JsonNode node = objectMapper.readTree(cleanedJson);
            String primaryCode = normalizeDepartmentCode(node.path("primaryDepartmentCode").asText("GENERAL"));
            List<String> secondary = new ArrayList<>();
            if (node.has("secondaryDepartmentCodes") && node.get("secondaryDepartmentCodes").isArray()) {
                for (JsonNode item : node.get("secondaryDepartmentCodes")) {
                    String code = normalizeDepartmentCode(item.asText());
                    if (!code.equals(primaryCode) && !secondary.contains(code)) {
                        secondary.add(code);
                    }
                }
            }

            Priority priority = parsePriority(node.path("priority").asText("MEDIUM"));
            boolean sensitive = node.path("sensitive").asBoolean(false) || "WELLBEING".equals(primaryCode);

            return TriageResult.builder()
                    .category(node.path("category").asText("General Student Inquiry"))
                    .primaryDepartmentCode(primaryCode)
                    .secondaryDepartmentCodes(secondary)
                    .priority(priority)
                    .summary(node.path("summary").asText(buildDefaultSummary(subject, description)))
                    .sensitive(sensitive)
                    .aiGenerated(true)
                    .build();
        } catch (Exception e) {
            log.warn("Failed to parse Spring AI JSON response: {}", rawResponse);
            return null;
        }
    }

    public TriageResult heuristicFallbackTriage(String subject, String description) {
        String text = (subject + " " + description).toLowerCase();

        Map<String, Integer> scores = new LinkedHashMap<>();
        scores.put("FINANCIAL", countMatches(text, List.of(
                "scholarship", "fee", "fees", "tuition", "financial", "loan", "stipend", "payment", "refund", "bursary", "grant", "invoice", "hold"
        )));
        scores.put("WELLBEING", countMatches(text, List.of(
                "stress", "anxiety", "depressed", "depression", "mental", "counseling", "counselling", "overwhelmed", "panic", "crisis", "burnout", "harassment", "lonely", "self-harm", "wellbeing"
        )));
        scores.put("ACADEMIC", countMatches(text, List.of(
                "exam", "grade", "course", "credit", "registration", "enroll", "professor", "assignment", "attendance", "syllabus", "academic", "thesis", "gpa", "backlog"
        )));
        scores.put("CAREER", countMatches(text, List.of(
                "internship", "job", "career", "placement", "resume", "cv", "interview", "recruiter", "offer letter", "portfolio"
        )));
        scores.put("GENERAL", countMatches(text, List.of(
                "id card", "hostel", "dorm", "wifi", "wi-fi", "library", "transcript", "parking", "bus", "portal", "login"
        )));

        List<Map.Entry<String, Integer>> matched = scores.entrySet().stream()
                .filter(e -> e.getValue() > 0)
                .sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))
                .toList();

        String primaryDept = matched.isEmpty() ? "GENERAL" : matched.get(0).getKey();
        List<String> secondaryDepts = new ArrayList<>();
        if (matched.size() > 1) {
            for (int i = 1; i < matched.size(); i++) {
                if (matched.get(i).getValue() >= 1) {
                    secondaryDepts.add(matched.get(i).getKey());
                }
            }
        }

        Priority priority = Priority.MEDIUM;
        if (containsAny(text, List.of("urgent", "emergency", "immediately", "today", "tomorrow", "deadline", "self-harm", "crisis", "blocked", "unable to pay"))) {
            priority = Priority.URGENT;
        } else if (containsAny(text, List.of("missed", "overdue", "anxious", "panic", "scholarship", "exam", "failing"))) {
            priority = Priority.HIGH;
        } else if (containsAny(text, List.of("question", "wondering", "general", "update info", "curious"))) {
            priority = Priority.LOW;
        }

        boolean sensitive = "WELLBEING".equals(primaryDept) || secondaryDepts.contains("WELLBEING")
                || containsAny(text, List.of("harassment", "mental", "depression", "anxiety", "crisis", "medical"));

        String category = switch (primaryDept) {
            case "FINANCIAL" -> "Tuition, Scholarship & Billing";
            case "WELLBEING" -> "Student Wellbeing & Counseling";
            case "ACADEMIC" -> "Academic Advising & Coursework";
            case "CAREER" -> "Career & Internship Support";
            default -> "Campus & General Administration";
        };

        return TriageResult.builder()
                .category(category)
                .primaryDepartmentCode(primaryDept)
                .secondaryDepartmentCodes(secondaryDepts)
                .priority(priority)
                .summary(buildDefaultSummary(subject, description))
                .sensitive(sensitive)
                .aiGenerated(false)
                .build();
    }

    private int countMatches(String text, List<String> keywords) {
        int score = 0;
        for (String kw : keywords) {
            if (text.contains(kw)) {
                score++;
            }
        }
        return score;
    }

    private boolean containsAny(String text, List<String> keywords) {
        return keywords.stream().anyMatch(text::contains);
    }

    private String normalizeDepartmentCode(String code) {
        if (code == null) return "GENERAL";
        String upper = code.trim().toUpperCase();
        return switch (upper) {
            case "ACADEMIC", "FINANCIAL", "WELLBEING", "CAREER", "GENERAL" -> upper;
            default -> "GENERAL";
        };
    }

    private Priority parsePriority(String raw) {
        try {
            return Priority.valueOf(raw.trim().toUpperCase());
        } catch (Exception e) {
            return Priority.MEDIUM;
        }
    }

    private String buildDefaultSummary(String subject, String description) {
        String trimmed = description.trim();
        if (trimmed.length() <= 140) {
            return subject + ": " + trimmed;
        }
        return subject + ": " + trimmed.substring(0, 137) + "...";
    }

    private String extractJsonObject(String raw) {
        int start = raw.indexOf('{');
        int end = raw.lastIndexOf('}');
        if (start >= 0 && end > start) {
            return raw.substring(start, end + 1);
        }
        return raw;
    }
}
