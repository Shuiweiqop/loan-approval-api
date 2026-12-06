package com.ng.loan.application;

import com.ng.loan.audit.AuditLogResponse;
import com.ng.loan.auth.CurrentUserService;
import com.ng.loan.repayment.InstallmentResponse;
import com.ng.loan.user.User;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/applications")
public class ApplicationController {

    private final ApplicationService applicationService;
    private final CurrentUserService currentUserService;

    public ApplicationController(ApplicationService applicationService,
                                 CurrentUserService currentUserService) {
        this.applicationService = applicationService;
        this.currentUserService = currentUserService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('APPLICANT')")
    public ApplicationResponse createDraft(@AuthenticationPrincipal Jwt jwt,
                                           @Valid @RequestBody CreateApplicationRequest request) {
        User applicant = currentUserService.from(jwt);
        return ApplicationResponse.from(applicationService.createDraft(applicant, request));
    }

    @GetMapping
    public List<ApplicationResponse> list(@AuthenticationPrincipal Jwt jwt,
                                          @RequestParam(required = false) ApplicationStatus status) {
        User user = currentUserService.from(jwt);
        return applicationService.list(user, status).stream()
                .map(ApplicationResponse::from)
                .toList();
    }

    @GetMapping("/{id}")
    public ApplicationResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        User user = currentUserService.from(jwt);
        return ApplicationResponse.from(applicationService.get(user, id));
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize("hasRole('APPLICANT')")
    public SubmitResponse submit(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        User applicant = currentUserService.from(jwt);
        LoanApplication application = applicationService.submit(applicant, id);
        return new SubmitResponse(ApplicationResponse.from(application),
                "Your application will be reviewed within 3 working days.");
    }

    @PostMapping("/{id}/assign")
    @PreAuthorize("hasRole('OFFICER')")
    public ApplicationResponse assign(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        User officer = currentUserService.from(jwt);
        return ApplicationResponse.from(applicationService.assign(officer, id));
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasRole('OFFICER')")
    public ApplicationResponse approve(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        User officer = currentUserService.from(jwt);
        return ApplicationResponse.from(applicationService.approve(officer, id));
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasRole('OFFICER')")
    public ApplicationResponse reject(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                      @Valid @RequestBody RejectRequest request) {
        User officer = currentUserService.from(jwt);
        return ApplicationResponse.from(applicationService.reject(officer, id, request.reason()));
    }

    @GetMapping("/{id}/schedule")
    public List<InstallmentResponse> schedule(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        User user = currentUserService.from(jwt);
        return applicationService.schedule(user, id).stream()
                .map(InstallmentResponse::from)
                .toList();
    }

    @GetMapping("/{id}/history")
    public List<AuditLogResponse> history(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        User user = currentUserService.from(jwt);
        return applicationService.history(user, id).stream()
                .map(AuditLogResponse::from)
                .toList();
    }
}
