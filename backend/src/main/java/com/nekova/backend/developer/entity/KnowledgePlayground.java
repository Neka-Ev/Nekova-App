package com.nekova.backend.developer.entity;

import jakarta.persistence.*;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "knowledge_playgrounds")
public class KnowledgePlayground {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "knowledge_key", nullable = false, unique = true)
    private String knowledgeKey;

    @Column(name = "skill_id")
    private Long skillId;

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "source_type", nullable = false)
    private String sourceType;

    @Column(name = "source_generated_by", nullable = false)
    private String sourceGeneratedBy;

    @Column(name = "source_files_json", columnDefinition = "json")
    private String sourceFilesJson;

    @Column(name = "source_documents_json", columnDefinition = "json")
    private String sourceDocumentsJson;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive;
}

