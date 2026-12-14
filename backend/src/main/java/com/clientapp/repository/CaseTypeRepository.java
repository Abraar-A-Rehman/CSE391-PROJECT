package com.clientapp.repository;

import com.clientapp.entity.CaseType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CaseTypeRepository extends JpaRepository<CaseType, Long> {

    Optional<CaseType> findByIdAndFirmId(Long id, Long firmId);

    List<CaseType> findAllByFirmIdOrderByNameAsc(Long firmId);

    boolean existsByFirmIdAndNameIgnoreCase(Long firmId, String name);

    boolean existsByFirmIdAndNameIgnoreCaseAndIdNot(Long firmId, String name, Long id);
}
