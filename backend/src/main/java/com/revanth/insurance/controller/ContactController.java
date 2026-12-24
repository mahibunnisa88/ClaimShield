package com.revanth.insurance.controller;

import com.revanth.insurance.dto.ContactRequest;
import com.revanth.insurance.dto.ContactView;
import com.revanth.insurance.security.CurrentUser;
import com.revanth.insurance.service.ContactService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/contact")
public class ContactController {

    private final ContactService contactService;

    public ContactController(ContactService contactService) {
        this.contactService = contactService;
    }

    /** The Contact us form. Open to visitors. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public void send(@Valid @RequestBody ContactRequest request) {
        contactService.save(request);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('CLAIMS_OFFICER','CLAIMS_MANAGER')")
    public List<ContactView> list() {
        return contactService.all();
    }

    @PostMapping("/{id}/answered")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('CLAIMS_OFFICER','CLAIMS_MANAGER')")
    public void answered(@PathVariable Long id) {
        contactService.markAnswered(id, CurrentUser.username());
    }
}
