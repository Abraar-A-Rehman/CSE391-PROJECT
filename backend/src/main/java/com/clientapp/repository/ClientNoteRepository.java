package com.clientapp.repository;

import com.clientapp.entity.ClientNote;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ClientNoteRepository extends JpaRepository<ClientNote, Long> {

    @EntityGraph(attributePaths = {"author"})
    List<ClientNote> findAllByFirmIdAndClientIdOrderByCreatedAtDescIdDesc(Long firmId, Long clientId);

    @EntityGraph(attributePaths = {"author"})
    @Query("""
            select n from ClientNote n
            where n.firmId = :firmId
              and n.clientId in (select c.id from Client c where c.firmId = :firmId and c.archivedAt is null)
            order by n.createdAt desc, n.id desc""")
    List<ClientNote> findLatestForActiveClients(@Param("firmId") Long firmId, Pageable pageable);

    @Query("""
            select count(n) from ClientNote n
            where n.firmId = :firmId and n.createdAt >= :since
              and n.clientId in (select c.id from Client c where c.firmId = :firmId and c.archivedAt is null)""")
    long countForActiveClientsSince(@Param("firmId") Long firmId, @Param("since") Instant since);

    @EntityGraph(attributePaths = {"author"})
    Optional<ClientNote> findByIdAndFirmIdAndClientId(Long id, Long firmId, Long clientId);
}
