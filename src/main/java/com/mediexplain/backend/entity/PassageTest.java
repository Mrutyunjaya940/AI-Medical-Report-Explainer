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
@Table(name = "passage_tests")
@IdClass(PassageTest.PassageTestId.class)
@Getter
@Setter
@NoArgsConstructor
public class PassageTest {

    @Id
    @Column(name = "passage_id", nullable = false, updatable = false)
    private UUID passageId;

    @Id
    @Column(name = "test_id", nullable = false, updatable = false)
    private UUID testId;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @EqualsAndHashCode
    public static class PassageTestId implements Serializable {
        private static final long serialVersionUID = 1L;

        private UUID passageId;
        private UUID testId;
    }
}
