package com.clientapp.service;

import com.clientapp.dto.CaseTypeDtos.CaseTypeRequest;
import com.clientapp.dto.CaseTypeDtos.CaseTypeResponse;
import com.clientapp.entity.CaseType;
import com.clientapp.exception.ConflictException;
import com.clientapp.exception.NotFoundException;
import com.clientapp.repository.CaseTypeRepository;
import com.clientapp.repository.ClientCaseRepository;
import com.clientapp.security.CurrentUser;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Firm-specific case types. Everyone on staff can read them; only Admins can change them. */
@Service
public class CaseTypeService {

    private final CaseTypeRepository types;
    private final ClientCaseRepository cases;

    public CaseTypeService(CaseTypeRepository types, ClientCaseRepository cases) {
        this.types = types;
        this.cases = cases;
    }

    @Transactional(readOnly = true)
    public List<CaseTypeResponse> list() {
        return types.findAllByFirmIdOrderByNameAsc(CurrentUser.firmId()).stream().map(CaseTypeResponse::from).toList();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public CaseTypeResponse create(CaseTypeRequest req) {
        String name = req.name().trim();
        if (types.existsByFirmIdAndNameIgnoreCase(CurrentUser.firmId(), name)) {
            throw new ConflictException("A case type with this name already exists.");
        }
        CaseType type = new CaseType(name, blankToNull(req.description()));
        if (req.active() != null) {
            type.setActive(req.active());
        }
        return CaseTypeResponse.from(types.saveAndFlush(type));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public CaseTypeResponse update(Long id, CaseTypeRequest req) {
        CaseType type = load(id);
        String name = req.name().trim();
        if (types.existsByFirmIdAndNameIgnoreCaseAndIdNot(CurrentUser.firmId(), name, id)) {
            throw new ConflictException("A case type with this name already exists.");
        }
        type.setName(name);
        type.setDescription(blankToNull(req.description()));
        if (req.active() != null) {
            type.setActive(req.active());
        }
        types.flush();
        return CaseTypeResponse.from(type);
    }

    /** Only unused types can be deleted. A type that is in use can be made inactive instead. */
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void delete(Long id) {
        CaseType type = load(id);
        if (cases.existsByFirmIdAndCaseTypeId(CurrentUser.firmId(), id)) {
            throw new ConflictException("This case type is used by cases. Make it inactive instead.");
        }
        types.delete(type);
    }

    private CaseType load(Long id) {
        return types.findByIdAndFirmId(id, CurrentUser.firmId())
                .orElseThrow(() -> new NotFoundException("Case type not found."));
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
