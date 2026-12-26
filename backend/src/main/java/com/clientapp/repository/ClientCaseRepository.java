package com.clientapp.repository;

import com.clientapp.entity.CaseStatus;
import com.clientapp.entity.ClientCase;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Every method is restricted to one firm (plus Hibernate's automatic @TenantId filter). */
public interface ClientCaseRepository extends JpaRepository<ClientCase, Long> {

    @EntityGraph(attributePaths = {"client", "caseType", "assignedTo", "createdBy"})
    Optional<ClientCase> findByIdAndFirmId(Long id, Long firmId);

    /** Used by the client portal: the case must also belong to the signed-in client. */
    @EntityGraph(attributePaths = {"client", "caseType", "assignedTo"})
    Optional<ClientCase> findByIdAndFirmIdAndClientIdAndArchivedAtIsNull(Long id, Long firmId, Long clientId);

    @EntityGraph(attributePaths = {"client", "caseType", "assignedTo"})
    List<ClientCase> findAllByFirmIdAndClientIdAndArchivedAtIsNullOrderByUpdatedAtDesc(Long firmId, Long clientId);

    List<ClientCase> findAllByFirmIdAndClientIdAndArchivedAtIsNull(Long firmId, Long clientId);

    List<ClientCase> findAllByFirmIdAndClientIdAndArchivedWithClientTrue(Long firmId, Long clientId);

    boolean existsByFirmIdAndClientId(Long firmId, Long clientId);

    boolean existsByFirmIdAndCaseTypeId(Long firmId, Long caseTypeId);

    /**
     * Search by title, reference or client name ("contains", case-insensitive) with optional filters.
     * archived: null = all, true = archived only, false = not archived.
     */
    @Query(value = """
            select k from ClientCase k join fetch k.client join fetch k.caseType left join fetch k.assignedTo
            where k.firmId = :firmId
              and (:q is null or lower(k.title) like :q escape '!' or lower(k.reference) like :q escape '!'
                   or lower(k.client.name) like :q escape '!')
              and (:status is null or k.status = :status)
              and (:typeId is null or k.caseType.id = :typeId)
              and (:clientId is null or k.client.id = :clientId)
              and (:archived is null or (:archived = true and k.archivedAt is not null)
                   or (:archived = false and k.archivedAt is null))""",
           countQuery = """
            select count(k) from ClientCase k
            where k.firmId = :firmId
              and (:q is null or lower(k.title) like :q escape '!' or lower(k.reference) like :q escape '!'
                   or lower(k.client.name) like :q escape '!')
              and (:status is null or k.status = :status)
              and (:typeId is null or k.caseType.id = :typeId)
              and (:clientId is null or k.client.id = :clientId)
              and (:archived is null or (:archived = true and k.archivedAt is not null)
                   or (:archived = false and k.archivedAt is null))""")
    Page<ClientCase> search(@Param("firmId") Long firmId, @Param("q") String likePattern,
                            @Param("status") CaseStatus status, @Param("typeId") Long typeId,
                            @Param("clientId") Long clientId, @Param("archived") Boolean archived,
                            Pageable pageable);
}
