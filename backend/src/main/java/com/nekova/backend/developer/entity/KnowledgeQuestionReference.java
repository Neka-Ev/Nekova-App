package com.nekova.backend.developer.entity;

import jakarta.persistence.*;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "knowledge_question_references")
public class KnowledgeQuestionReference {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "question_id", nullable = false)
    private Long questionId;

    @Column(name = "ref_no", nullable = false)
    private Integer refNo;

    private String title;

    @Column(name = "file_path")
    private String filePath;

    private String anchor;

    @Column(name = "line_start")
    private Integer lineStart;

    @Column(name = "line_end")
    private Integer lineEnd;

    @Column(columnDefinition = "TEXT")
    private String snippet;

    @Column(name = "source_url")
    private String sourceUrl;
}

