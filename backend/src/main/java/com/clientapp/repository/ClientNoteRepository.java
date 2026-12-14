package com.clientapp.repository;

import com.clientapp.entity.ClientNote;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClientNoteRepository extends JpaRepository<ClientNote, Long> {

    @EntityGraph(attributePaths = {"author"})
    List<ClientNote> findAllByFirmIdAndClientIdOrderByCreatedAtDescIdDesc(Long firmId, Long clientId);

    @EntityGraph(attributePaths = {"author"})
    List<ClientNote> findTop5ByFirmIdOrderByCreatedAtDescIdDesc(Long firmId);

    long countByFirmIdAndCreatedAtGreaterThanEqual(Long firmId, Instant since);

    @EntityGraph(attributePaths = {"author"})
    Optional<ClientNote> findByIdAndFirmIdAndClientId(Long id, Long firmId, Long clientId);
}
