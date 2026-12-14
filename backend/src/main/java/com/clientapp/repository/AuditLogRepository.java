package com.clientapp.repository;

import com.clientapp.entity.AuditAction;
import com.clientapp.entity.AuditLog;
import java.time.Instant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

/**
 * Deliberately extends the bare {@link Repository}: only save (insert) and read methods exist.
 * There is no update or delete method, so application code cannot alter audit history.
 */
public interface AuditLogRepository extends Repository<AuditLog, Long> {

    AuditLog save(AuditLog log);

    @Query(value = """
            select a from AuditLog a
            where a.firmId = :firmId
              and (:action is null or a.action = :action)
              and (:entityType is null or a.entityType = :entityType)
              and (:entityId is null or a.entityId = :entityId)
              and (:from is null or a.createdAt >= :from)
              and (:to is null or a.createdAt < :to)
            order by a.createdAt desc, a.id desc""",
           countQuery = """
            select count(a) from AuditLog a
            where a.firmId = :firmId
              and (:action is null or a.action = :action)
              and (:entityType is null or a.entityType = :entityType)
              and (:entityId is null or a.entityId = :entityId)
              and (:from is null or a.createdAt >= :from)
              and (:to is null or a.createdAt < :to)""")
    Page<AuditLog> search(@Param("firmId") Long firmId, @Param("action") AuditAction action,
                          @Param("entityType") String entityType,
                          @Param("entityId") Long entityId, @Param("from") Instant from,
                          @Param("to") Instant to, Pageable pageable);
}
