package com.revanth.insurance.controller;

import com.revanth.insurance.dto.DocumentFile;
import com.revanth.insurance.dto.DocumentResponse;
import com.revanth.insurance.security.CurrentUser;
import com.revanth.insurance.service.DocumentService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/v1/documents")
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    /** The file itself. A customer can open only files on their own claims (checked in the service). */
    @GetMapping("/{id}/file")
    public ResponseEntity<byte[]> open(@PathVariable Long id) {
        DocumentFile file = documentService.open(id);
        ContentDisposition name = ContentDisposition.inline()
                .filename(file.fileName(), StandardCharsets.UTF_8).build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, name.toString())
                .body(file.content());
    }

    @PostMapping("/{id}/verify")
    @PreAuthorize("hasAnyRole('CLAIMS_OFFICER','CLAIMS_MANAGER')")
    public DocumentResponse verify(@PathVariable Long id) {
        return documentService.verify(id, CurrentUser.username());
    }
}
