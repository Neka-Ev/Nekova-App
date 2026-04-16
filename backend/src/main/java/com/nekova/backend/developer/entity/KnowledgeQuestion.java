package com.nekova.backend.developer.entity;

import jakarta.persistence.*;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "knowledge_questions")
public class KnowledgeQuestion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "knowledge_id", nullable = false)
    private Long knowledgeId;

    @Column(name = "question_no", nullable = false)
    private Integer questionNo;

    @Column(name = "question_type", nullable = false)
    private String questionType;

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "options_json", columnDefinition = "json")
    private String optionsJson;

    @Column(name = "answer_key_json", columnDefinition = "json")
    private String answerKeyJson;

    @Column(name = "code_template", columnDefinition = "TEXT")
    private String codeTemplate;

    @Column(name = "code_language")
    private String codeLanguage;

    @Column(name = "rubric_json", columnDefinition = "json")
    private String rubricJson;

    @Column(name = "rubric_hint")
    private String rubricHint;
}

