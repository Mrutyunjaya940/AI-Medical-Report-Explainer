package com.mediexplain.backend.entity;

import com.mediexplain.backend.enums.ConsentAction;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "consent_events")
@Getter
@Setter
@NoArgsConstructor
public class ConsentEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "purpose", nullable = false, columnDefinition = "text")
    private String purpose;

    @Column(name = "notice_version", nullable = false, columnDefinition = "text")
    private String noticeVersion;

    @Enumerated(EnumType.STRING)
    @Column(name = "action", nullable = false, columnDefinition = "text")
    private ConsentAction action;

    @CreationTimestamp
    @Column(name = "occurred_at", nullable = false, updatable = false)
    private Instant occurredAt;
}
