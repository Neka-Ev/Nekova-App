package com.nekova.backend.developer.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "user_knowledge_answers")
public class UserKnowledgeAnswer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "session_id", nullable = false)
    private Long sessionId;

    @Column(name = "question_id", nullable = false)
    private Long questionId;

    @Column(name = "answer_json", columnDefinition = "json")
    private String answerJson;

    @Column(name = "is_correct")
    private Boolean isCorrect;

    private BigDecimal score;

    @Column(columnDefinition = "TEXT")
    private String feedback;

    @Column(name = "suggestions_json", columnDefinition = "json")
    private String suggestionsJson;

    @Column(name = "evaluation_meta_json", columnDefinition = "json")
    private String evaluationMetaJson;

    @Column(name = "evaluated_at")
    private LocalDateTime evaluatedAt;
}

