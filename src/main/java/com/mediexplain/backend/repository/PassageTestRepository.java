package com.mediexplain.backend.repository;

import com.mediexplain.backend.entity.PassageTest;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PassageTestRepository extends JpaRepository<PassageTest, PassageTest.PassageTestId> {

    List<PassageTest> findByTestId(UUID testId);
}
