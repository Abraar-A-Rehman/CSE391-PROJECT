package com.clientapp.repository;

import com.clientapp.entity.Client;
import com.clientapp.entity.ClientStatus;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ClientRepository extends JpaRepository<Client, Long> {

    @EntityGraph(attributePaths = {"createdBy"})
    Optional<Client> findByIdAndFirmId(Long id, Long firmId);

    boolean existsByIdAndFirmId(Long id, Long firmId);

    /**
     * Search by name or company (case-insensitive, "contains"), optional status, tag and archive filters
     * (archived: null = all, true = archived only, false = not archived).
     * Always restricted to one firm.
     */
    @Query(value = """
            select c from Client c join fetch c.createdBy
            where c.firmId = :firmId
              and (:q is null or lower(c.name) like :q escape '!' or lower(c.company) like :q escape '!')
              and (:status is null or c.status = :status)
              and (:tag is null or :tag member of c.tags)
              and (:archived is null or (:archived = true and c.archivedAt is not null)
                   or (:archived = false and c.archivedAt is null))""",
           countQuery = """
            select count(c) from Client c
            where c.firmId = :firmId
              and (:q is null or lower(c.name) like :q escape '!' or lower(c.company) like :q escape '!')
              and (:status is null or c.status = :status)
              and (:tag is null or :tag member of c.tags)
              and (:archived is null or (:archived = true and c.archivedAt is not null)
                   or (:archived = false and c.archivedAt is null))""")
    Page<Client> search(@Param("firmId") Long firmId, @Param("q") String likePattern,
                        @Param("status") ClientStatus status, @Param("tag") String tag,
                        @Param("archived") Boolean archived, Pageable pageable);

    // ---- Dashboard queries (always restricted to one firm, archived clients left out) ----

    @Query("select c.status, count(c) from Client c where c.firmId = :firmId and c.archivedAt is null group by c.status")
    List<Object[]> countByStatus(@Param("firmId") Long firmId);

    @Query("select c.createdAt from Client c where c.firmId = :firmId and c.archivedAt is null and c.createdAt >= :since")
    List<Instant> findCreatedAtSince(@Param("firmId") Long firmId, @Param("since") Instant since);

    @Query("""
            select t, count(c) from Client c join c.tags t
            where c.firmId = :firmId and c.archivedAt is null
            group by t order by count(c) desc, t""")
    List<Object[]> countTags(@Param("firmId") Long firmId, Pageable pageable);

    List<Client> findTop5ByFirmIdAndArchivedAtIsNullOrderByUpdatedAtDescIdDesc(Long firmId);

    List<Client> findAllByFirmIdAndIdIn(Long firmId, Collection<Long> ids);

    @Query("select distinct t from Client c join c.tags t where c.firmId = :firmId order by t")
    List<String> findDistinctTags(@Param("firmId") Long firmId);
}
