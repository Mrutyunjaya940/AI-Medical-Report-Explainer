package com.mediexplain.backend.entity;

import jakarta.persistence.*;
import java.io.Serializable;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "explanation_sources")
@IdClass(ExplanationSource.ExplanationSourceId.class)
@Getter
@Setter
@NoArgsConstructor
public class ExplanationSource {

    @Id
    @Column(name = "explanation_id", nullable = false, updatable = false)
    private UUID explanationId;

    @Column(name = "passage_id", nullable = false)
    private UUID passageId;

    @Id
    @Column(name = "citation_key", nullable = false, updatable = false, columnDefinition = "text")
    private String citationKey;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @EqualsAndHashCode
    public static class ExplanationSourceId implements Serializable {
        private static final long serialVersionUID = 1L;

        private UUID explanationId;
        private String citationKey;
    }
}
