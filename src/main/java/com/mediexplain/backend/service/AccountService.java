package com.mediexplain.backend.service;

import com.mediexplain.backend.dto.*;
import com.mediexplain.backend.entity.*;
import com.mediexplain.backend.enums.*;
import com.mediexplain.backend.exception.*;
import com.mediexplain.backend.mapper.*;
import com.mediexplain.backend.repository.*;
import java.time.Instant;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.data.domain.PageRequest;

@Service
@Transactional
@RequiredArgsConstructor
public class AccountService {
    private final EntityManager em;
    private final AppUserRepository users;
    private final UserMapper mapper;
    private final ConsentEventRepository consents;
    private final ConsentMapper consentMapper;
    public static final String PURPOSE = "REPORT_PROCESSING";
    public static final String NOTICE = "v1";

    // Serialize account changes with upload, consent withdrawal and deletion.
    public AppUser current(boolean allowDeletion) {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) throw new AuthenticationRequiredException();
        String issuer;
        String subject;
        if (auth.getPrincipal() instanceof OidcUser oidc) {
            issuer = oidc.getIssuer().toString();
            subject = oidc.getSubject();
        } else if ("developer".equals(auth.getName()) &&
                auth.getAuthorities().stream().anyMatch(a -> "ROLE_LOCAL".equals(a.getAuthority()))) {
            issuer = "urn:mediexplain:local";
            subject = "developer";
        } else throw new AuthenticationRequiredException();

        em.createNativeQuery("""
                insert into app_users(id,identity_issuer,identity_subject,preferred_language,status,created_at,updated_at)
                values (?1,?2,?3,'en','ACTIVE',now(),now()) on conflict (identity_issuer,identity_subject) do nothing
                """).setParameter(1, UUID.randomUUID()).setParameter(2, issuer).setParameter(3, subject).executeUpdate();
        var user = users.findByIdentityIssuerAndIdentitySubject(issuer, subject).orElseThrow(AuthenticationRequiredException::new);
        em.refresh(user, LockModeType.PESSIMISTIC_WRITE);
        if (user.getStatus() != UserStatus.ACTIVE && !(allowDeletion && user.getStatus() == UserStatus.DELETION_PENDING))
            throw new PermissionDeniedException();
        return user;
    }

    public UUID owner() { return current(false).getId(); }
    public UserResponse me() { return mapper.toResponse(current(false)); }

    public UserResponse preferences(UserPreferenceRequest request) {
        var user = current(false);
        mapper.applyPreferences(user, request);
        return mapper.toResponse(user);
    }

    public ConsentResponse record(ConsentRequest request) {
        if (!PURPOSE.equals(request.purpose()) || !NOTICE.equals(request.noticeVersion()))
            throw new ConsentRequiredException();
        var event = consentMapper.toEntity(owner(), request);
        return consentMapper.toResponse(consents.saveAndFlush(event));
    }

    public boolean allowed(UUID user) {
        return consents.findByUserIdAndPurposeOrderByOccurredAtDesc(user, PURPOSE, PageRequest.of(0, 1))
                .stream().anyMatch(e -> e.getAction() == ConsentAction.GRANTED && NOTICE.equals(e.getNoticeVersion()));
    }

    public void requireConsent(UUID user) {
        if (!allowed(user)) throw new ConsentRequiredException();
    }
}
