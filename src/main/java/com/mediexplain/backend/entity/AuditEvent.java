package com.mediexplain.backend.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "audit_events")
@Getter
@Setter
@NoArgsConstructor
public class AuditEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "actor_reference")
    private UUID actorReference;

    @Column(name = "action", nullable = false, columnDefinition = "text")
    private String action;

    @Column(name = "resource_type", nullable = false, columnDefinition = "text")
    private String resourceType;

    @Column(name = "resource_reference")
    private UUID resourceReference;

    @Column(name = "request_id")
    private UUID requestId;

    @CreationTimestamp
    @Column(name = "occurred_at", nullable = false, updatable = false)
    private Instant occurredAt;

    @Column(name = "outcome", nullable = false, columnDefinition = "text")
    private String outcome;
}
