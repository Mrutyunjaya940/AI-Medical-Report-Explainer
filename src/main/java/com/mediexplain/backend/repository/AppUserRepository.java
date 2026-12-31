package com.mediexplain.backend.repository;

import com.mediexplain.backend.entity.AppUser;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppUserRepository extends JpaRepository<AppUser, UUID> {

    Optional<AppUser> findByIdentityIssuerAndIdentitySubject(String issuer, String subject);
}
