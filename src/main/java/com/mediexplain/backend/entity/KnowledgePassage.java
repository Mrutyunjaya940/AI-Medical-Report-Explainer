package com.mediexplain.backend.entity;

import com.mediexplain.backend.enums.Language;
import jakarta.persistence.*;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "knowledge_passages")
@Getter
@Setter
@NoArgsConstructor
public class KnowledgePassage {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "document_id", nullable = false)
    private UUID documentId;

    @Column(name = "passage_number", nullable = false)
    private Integer passageNumber;

    @Column(name = "language", nullable = false, length = 16)
    private Language language;

    @Column(name = "content", nullable = false, columnDefinition = "text")
    private String content;
}
