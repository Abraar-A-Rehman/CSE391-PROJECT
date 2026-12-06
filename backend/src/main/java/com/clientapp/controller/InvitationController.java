package com.clientapp.controller;

import com.clientapp.dto.AuthDtos.MeResponse;
import com.clientapp.dto.InvitationDtos.AcceptInvitationRequest;
import com.clientapp.dto.InvitationDtos.CreateInvitationRequest;
import com.clientapp.dto.InvitationDtos.InvitationCreatedResponse;
import com.clientapp.dto.InvitationDtos.InvitationPreview;
import com.clientapp.dto.InvitationDtos.InvitationResponse;
import com.clientapp.security.AppUserPrincipal;
import com.clientapp.service.AuthService;
import com.clientapp.service.InvitationService;
import com.clientapp.service.SessionLoginService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequestMapping("/api/invitations")
public class InvitationController {

    private final InvitationService invitations;
    private final SessionLoginService sessionLogin;
    private final AuthService authService;

    public InvitationController(InvitationService invitations, SessionLoginService sessionLogin, AuthService authService) {
        this.invitations = invitations;
        this.sessionLogin = sessionLogin;
        this.authService = authService;
    }

    @GetMapping
    public List<InvitationResponse> list() {
        return invitations.listPending();
    }

    @PostMapping
    public ResponseEntity<InvitationCreatedResponse> create(@Valid @RequestBody CreateInvitationRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(invitations.create(req));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> revoke(@PathVariable Long id) {
        invitations.revoke(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/preview")
    public InvitationPreview preview(@RequestParam @NotBlank @Size(max = 200) String token) {
        return invitations.preview(token);
    }

    @PostMapping("/accept")
    public ResponseEntity<MeResponse> accept(@Valid @RequestBody AcceptInvitationRequest req,
                                             HttpServletRequest request, HttpServletResponse response) {
        AuthController.endExistingSession(request);
        AppUserPrincipal user = invitations.accept(req);
        sessionLogin.establish(user, request, response);
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.me());
    }
}
