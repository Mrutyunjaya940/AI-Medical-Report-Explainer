package com.mediexplain.backend.repository;

import com.mediexplain.backend.entity.TestCatalogEntry;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TestCatalogEntryRepository extends JpaRepository<TestCatalogEntry, UUID> {

    Optional<TestCatalogEntry> findByCodeAndActiveTrue(String code);
}
