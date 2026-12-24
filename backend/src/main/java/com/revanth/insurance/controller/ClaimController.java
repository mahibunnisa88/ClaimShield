package com.revanth.insurance.controller;

import com.revanth.insurance.dto.ClaimView;
import com.revanth.insurance.dto.ReasonRequest;
import com.revanth.insurance.service.QueryService;
import java.util.List;
import com.revanth.insurance.dto.ActionRequest;
import com.revanth.insurance.dto.ClaimRequest;
import com.revanth.insurance.dto.ClaimResponse;
import com.revanth.insurance.dto.DocumentResponse;
import com.revanth.insurance.enums.Role;
import com.revanth.insurance.security.CurrentUser;
import com.revanth.insurance.service.ClaimApprovalService;
import com.revanth.insurance.service.ClaimService;
import com.revanth.insurance.service.DocumentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/claims")
public class ClaimController {

    private final ClaimService claimService;
    private final ClaimApprovalService approvalService;
    private final DocumentService documentService;
    private final QueryService queryService;

    public ClaimController(ClaimService claimService, ClaimApprovalService approvalService,
                           DocumentService documentService, QueryService queryService) {
        this.claimService = claimService;
        this.approvalService = approvalService;
        this.documentService = documentService;
        this.queryService = queryService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('POLICY_HOLDER')")
    public ClaimResponse register(@Valid @RequestBody ClaimRequest request) {
        return claimService.registerClaim(request, CurrentUser.username());
    }

    /** Every claim the signed-in person may see, with its steps and documents. */
    @GetMapping
    public List<ClaimView> list() {
        return queryService.claims();
    }

    @PostMapping("/{id}/request-document")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('CLAIMS_OFFICER','CLAIMS_MANAGER')")
    public void requestDocument(@PathVariable Long id, @Valid @RequestBody ReasonRequest body) {
        claimService.requestDocument(id, CurrentUser.username(), body.comment());
    }

    /** Policy holders can read only their own claims (checked in the service). */
    @GetMapping("/{id}")
    public ClaimResponse get(@PathVariable Long id) {
        return claimService.getClaim(id);
    }

    @PostMapping("/{id}/review")
    @PreAuthorize("hasAnyRole('CLAIMS_OFFICER','CLAIMS_MANAGER')")
    public ClaimResponse review(@PathVariable Long id, @Valid @RequestBody(required = false) ActionRequest body) {
        return claimService.startReview(id, CurrentUser.username(), comment(body));
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('CLAIMS_OFFICER','CLAIMS_MANAGER')")
    public ClaimResponse approve(@PathVariable Long id, @Valid @RequestBody(required = false) ActionRequest body) {
        return approvalService.approve(id, CurrentUser.username(),
                CurrentUser.hasRole(Role.CLAIMS_MANAGER), comment(body));
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAnyRole('CLAIMS_OFFICER','CLAIMS_MANAGER')")
    public ClaimResponse reject(@PathVariable Long id, @Valid @RequestBody(required = false) ActionRequest body) {
        return claimService.reject(id, CurrentUser.username(), comment(body));
    }

    @PostMapping("/{id}/escalate")
    @PreAuthorize("hasAnyRole('CLAIMS_OFFICER','CLAIMS_MANAGER')")
    public ClaimResponse escalate(@PathVariable Long id, @Valid @RequestBody(required = false) ActionRequest body) {
        return claimService.escalate(id, CurrentUser.username(), comment(body));
    }

    @PostMapping("/{id}/settle")
    @PreAuthorize("hasAnyRole('CLAIMS_OFFICER','CLAIMS_MANAGER')")
    public ClaimResponse settle(@PathVariable Long id, @Valid @RequestBody(required = false) ActionRequest body) {
        return approvalService.settle(id, CurrentUser.username(), comment(body));
    }

    @PostMapping(value = "/{id}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('POLICY_HOLDER','CLAIMS_OFFICER','CLAIMS_MANAGER')")
    public DocumentResponse upload(@PathVariable Long id, @RequestParam("file") MultipartFile file) {
        return documentService.upload(id, file, CurrentUser.username());
    }

    private String comment(ActionRequest body) {
        return body == null ? null : body.comment();
    }
}
