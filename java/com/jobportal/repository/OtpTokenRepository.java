package com.jobportal.repository;

import com.jobportal.model.AppUser;
import com.jobportal.model.OtpToken;
import com.jobportal.model.OtpPurpose;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository for OTP token operations.
 */
@Repository
public interface OtpTokenRepository extends JpaRepository<OtpToken, String> {

    /**
     * Finds all OTP tokens for a user by purpose.
     */
    List<OtpToken> findByUserAndPurpose(AppUser user, OtpPurpose purpose);

    /**
     * Finds active (not validated, not invalidated, not expired) tokens for a user.
     */
    List<OtpToken> findByUserAndValidatedFalseAndInvalidatedFalseAndExpiresAtAfter(
            AppUser user, LocalDateTime currentTime);

    /**
     * Finds tokens created after a specific time for rate limiting.
     */
    List<OtpToken> findByUserAndCreatedAtAfter(AppUser user, LocalDateTime since);

    /**
     * Counts tokens created after a specific time for rate limiting.
     */
    long countByUserIdAndCreatedAtAfter(Long userId, LocalDateTime since);

    /**
     * Deletes expired tokens (cleanup task).
     */
    void deleteByExpiresAtBefore(LocalDateTime expiryTime);
}
