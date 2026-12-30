package com.mediexplain.backend.entity;

import com.mediexplain.backend.enums.KnowledgeDocumentStatus;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "knowledge_documents")
@Getter
@Setter
@NoArgsConstructor
public class KnowledgeDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "source_url", nullable = false, columnDefinition = "text")
    private String sourceUrl;

    @Column(name = "title", nullable = false, columnDefinition = "text")
    private String title;

    @Column(name = "publisher", columnDefinition = "text")
    private String publisher;

    @Column(name = "version", nullable = false, columnDefinition = "text")
    private String version;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "content_sha256", nullable = false, length = 64)
    private String contentSha256;

    @Column(name = "reuse_permission", nullable = false, columnDefinition = "text")
    private String reusePermission;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, columnDefinition = "text")
    private KnowledgeDocumentStatus status = KnowledgeDocumentStatus.DRAFT;

    @Column(name = "reviewed_by_reference", columnDefinition = "text")
    private String reviewedByReference;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
