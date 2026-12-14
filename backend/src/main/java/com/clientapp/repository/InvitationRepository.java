package com.clientapp.repository;

import com.clientapp.entity.Invitation;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InvitationRepository extends JpaRepository<Invitation, Long> {

    /** Global lookup by token hash: used by the public accept flow (token is the credential). */
    Optional<Invitation> findByTokenHash(String tokenHash);

    Optional<Invitation> findByIdAndFirmId(Long id, Long firmId);

    @Query("""
            select i from Invitation i join fetch i.invitedBy
            where i.firmId = :firmId and i.acceptedAt is null and i.revokedAt is null and i.expiresAt > :now
            order by i.createdAt desc""")
    List<Invitation> findPending(@Param("firmId") Long firmId, @Param("now") Instant now);

    @Query("""
            select i from Invitation i
            where i.firmId = :firmId and lower(i.email) = lower(:email)
              and i.acceptedAt is null and i.revokedAt is null""")
    List<Invitation> findOpenForEmail(@Param("firmId") Long firmId, @Param("email") String email);

    /** Removes every invitation linked to a client (used before a client is permanently deleted). */
    @Modifying
    @Query("delete from Invitation i where i.firmId = :firmId and i.clientId = :clientId")
    int deleteAllForClient(@Param("firmId") Long firmId, @Param("clientId") Long clientId);

    @Modifying
    @Query("delete from Invitation i where i.acceptedAt is null and i.expiresAt < :cutoff")
    int deleteExpiredBefore(@Param("cutoff") Instant cutoff);
}
