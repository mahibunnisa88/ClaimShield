package com.revanth.insurance.service;

import com.revanth.insurance.dto.DocumentFile;
import com.revanth.insurance.dto.DocumentResponse;
import com.revanth.insurance.dto.DtoMapper;
import com.revanth.insurance.entity.Claim;
import com.revanth.insurance.entity.ClaimDocument;
import com.revanth.insurance.exception.InvalidFileException;
import com.revanth.insurance.exception.InvalidStatusTransitionException;
import com.revanth.insurance.exception.ResourceNotFoundException;
import com.revanth.insurance.repository.ClaimDocumentRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDateTime;
import java.util.Set;

/** Claim documents: PDF or JPG up to the configured size. The bytes are stored in PostgreSQL. */
@Service
public class DocumentService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "jpg", "jpeg");
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of("application/pdf", "image/jpeg");

    private final ClaimDocumentRepository documentRepository;
    private final ClaimService claimService;
    private final AccessGuard accessGuard;
    private final AuditService auditService;
    private final JdbcTemplate jdbc;
    private final long maxSizeBytes;

    public DocumentService(ClaimDocumentRepository documentRepository, ClaimService claimService,
                           AccessGuard accessGuard, AuditService auditService, JdbcTemplate jdbc,
                           @Value("${app.documents.max-size-bytes:2097152}") long maxSizeBytes) {
        this.documentRepository = documentRepository;
        this.claimService = claimService;
        this.accessGuard = accessGuard;
        this.auditService = auditService;
        this.jdbc = jdbc;
        this.maxSizeBytes = maxSizeBytes;
    }

    @Transactional
    public DocumentResponse upload(Long claimId, MultipartFile file, String username) {
        Claim claim = claimService.findClaim(claimId);
        accessGuard.checkCanAccess(claim.getPolicy());
        validate(file);
        if (ClaimService.isClosed(claim)) {
            throw new InvalidStatusTransitionException("Documents cannot be added to a closed claim");
        }

        ClaimDocument doc = new ClaimDocument();
        doc.setClaim(claim);
        doc.setFileName(StringUtils.getFilename(StringUtils.cleanPath(file.getOriginalFilename())));
        doc.setContentType(file.getContentType());
        doc.setSizeBytes(file.getSize());
        doc.setUploadedBy(username);
        doc.setUploadedAt(LocalDateTime.now());
        doc = documentRepository.saveAndFlush(doc);
        jdbc.update("insert into document_files (document_id, content) values (?, ?)", doc.getId(), bytes(file));

        auditService.record(username, "DOCUMENT_UPLOADED", "Claim", claimId, doc.getFileName());
        return DtoMapper.toResponse(doc);
    }

    @Transactional(readOnly = true)
    public DocumentFile open(Long documentId) {
        ClaimDocument doc = find(documentId);
        accessGuard.checkCanAccess(doc.getClaim().getPolicy());
        byte[] content = jdbc.queryForObject(
                "select content from document_files where document_id = ?", byte[].class, documentId);
        return new DocumentFile(doc.getFileName(), doc.getContentType(), content);
    }

    @Transactional
    public DocumentResponse verify(Long documentId, String username) {
        ClaimDocument doc = find(documentId);
        doc.setVerified(true);
        doc.setVerifiedBy(username);
        documentRepository.save(doc);
        auditService.record(username, "DOCUMENT_VERIFIED", "Claim", doc.getClaim().getId(), doc.getFileName());
        return DtoMapper.toResponse(doc);
    }

    /** Checks the file and returns its (lower-case) extension. */
    String validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidFileException(HttpStatus.BAD_REQUEST, "File is empty");
        }
        String extension = StringUtils.getFilenameExtension(file.getOriginalFilename());
        extension = extension == null ? "" : extension.toLowerCase();
        String type = file.getContentType() == null ? "" : file.getContentType();
        if (!ALLOWED_EXTENSIONS.contains(extension) || !ALLOWED_CONTENT_TYPES.contains(type)) {
            throw new InvalidFileException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Only PDF and JPG files are allowed");
        }
        if (file.getSize() > maxSizeBytes) {
            throw new InvalidFileException(HttpStatus.BAD_REQUEST,
                    "File is larger than the allowed size of " + maxSizeBytes + " bytes");
        }
        return extension;
    }

    private ClaimDocument find(Long id) {
        return documentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Document " + id + " not found"));
    }

    private byte[] bytes(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read file", e);
        }
    }
}
