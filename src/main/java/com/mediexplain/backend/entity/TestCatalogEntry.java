package com.mediexplain.backend.entity;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "test_catalog")
@Getter
@Setter
@NoArgsConstructor
public class TestCatalogEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "code", nullable = false, columnDefinition = "text")
    private String code;

    @Column(name = "display_name", nullable = false, columnDefinition = "text")
    private String displayName;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "aliases", nullable = false, columnDefinition = "jsonb")
    private List<String> aliases = new ArrayList<>();

    @Column(name = "active", nullable = false)
    private Boolean active = true;
}
