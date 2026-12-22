package com.clientapp.repository;

import com.clientapp.entity.CaseEvent;
import java.util.List;
import org.springframework.data.repository.Repository;

/**
 * Like AuditLogRepository, deliberately extends the bare {@link Repository}: only insert and
 * read methods exist, so application code cannot change or delete case history.
 */
public interface CaseEventRepository extends Repository<CaseEvent, Long> {

    CaseEvent save(CaseEvent event);

    List<CaseEvent> findAllByFirmIdAndCaseIdOrderByCreatedAtDescIdDesc(Long firmId, Long caseId);

    List<CaseEvent> findAllByFirmIdAndCaseIdAndVisibleToClientTrueOrderByCreatedAtDescIdDesc(Long firmId, Long caseId);
}
