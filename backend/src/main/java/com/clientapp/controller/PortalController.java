package com.clientapp.controller;

import com.clientapp.dto.PortalDtos.PortalCase;
import com.clientapp.dto.PortalDtos.PortalCaseDetail;
import com.clientapp.service.PortalService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Client portal: read-only, CLIENT role only (SecurityConfig and PortalService both check it). */
@RestController
@RequestMapping("/api/portal")
public class PortalController {

    private final PortalService portal;

    public PortalController(PortalService portal) {
        this.portal = portal;
    }

    @GetMapping("/cases")
    public List<PortalCase> cases() {
        return portal.myCases();
    }

    @GetMapping("/cases/{id}")
    public PortalCaseDetail caseDetail(@PathVariable Long id) {
        return portal.myCase(id);
    }
}
