package com.clientapp.service;

import com.clientapp.dto.PortalDtos.PortalCase;
import com.clientapp.dto.PortalDtos.PortalCaseDetail;
import com.clientapp.dto.PortalDtos.PortalEvent;
import com.clientapp.entity.ClientCase;
import com.clientapp.entity.Role;
import com.clientapp.exception.ForbiddenException;
import com.clientapp.exception.NotFoundException;
import com.clientapp.repository.CaseEventRepository;
import com.clientapp.repository.ClientCaseRepository;
import com.clientapp.security.AppUserPrincipal;
import com.clientapp.security.CurrentUser;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Read-only view for client-portal users (role CLIENT).
 *
 * <p>Two filters apply on top of the usual firm filter: the client id comes from the session
 * (never from the request), and only history entries marked visible_to_client are returned.
 * Archived cases are hidden. A case of another client gives 404, like a case of another firm.
 */
@Service
@PreAuthorize("hasRole('CLIENT')")
public class PortalService {

    private final ClientCaseRepository cases;
    private final CaseEventRepository events;

    public PortalService(ClientCaseRepository cases, CaseEventRepository events) {
        this.cases = cases;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public List<PortalCase> myCases() {
        AppUserPrincipal me = portalUser();
        return cases.findAllByFirmIdAndClientIdAndArchivedAtIsNullOrderByUpdatedAtDesc(me.getFirmId(), me.getClientId())
                .stream().map(PortalCase::from).toList();
    }

    @Transactional(readOnly = true)
    public PortalCaseDetail myCase(Long id) {
        AppUserPrincipal me = portalUser();
        ClientCase k = cases.findByIdAndFirmIdAndClientIdAndArchivedAtIsNull(id, me.getFirmId(), me.getClientId())
                .orElseThrow(() -> new NotFoundException("Case not found."));
        List<PortalEvent> history = events
                .findAllByFirmIdAndCaseIdAndVisibleToClientTrueOrderByCreatedAtDescIdDesc(me.getFirmId(), k.getId())
                .stream().map(PortalEvent::from).toList();
        return new PortalCaseDetail(PortalCase.from(k), history);
    }

    private static AppUserPrincipal portalUser() {
        AppUserPrincipal me = CurrentUser.get();
        if (me.getRole() != Role.CLIENT || me.getClientId() == null) {
            throw new ForbiddenException("The client portal is only for client logins.");
        }
        return me;
    }
}
