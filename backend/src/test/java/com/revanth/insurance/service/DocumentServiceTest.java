package com.revanth.insurance.service;

import com.revanth.insurance.exception.InvalidFileException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

/** Tests only the file validation rules (no database or disk needed). */
class DocumentServiceTest {

    private DocumentService service;

    @BeforeEach
    void setUp() {
        service = new DocumentService(null, null, null, mock(AuditService.class), null, 1024);
    }

    @Test
    void acceptsPdfAndJpg() {
        assertThat(service.validate(new MockMultipartFile("file", "a.pdf", "application/pdf", new byte[10])))
                .isEqualTo("pdf");
        assertThat(service.validate(new MockMultipartFile("file", "a.JPG", "image/jpeg", new byte[10])))
                .isEqualTo("jpg");
    }

    @Test
    void rejectsExeWith415() {
        var exe = new MockMultipartFile("file", "virus.exe", "application/octet-stream", new byte[10]);
        InvalidFileException ex = assertThrows(InvalidFileException.class, () -> service.validate(exe));
        assertThat(ex.getStatus()).isEqualTo(HttpStatus.UNSUPPORTED_MEDIA_TYPE);
    }

    @Test
    void rejectsPdfNameWithWrongContentType() {
        var fake = new MockMultipartFile("file", "fake.pdf", "application/x-msdownload", new byte[10]);
        assertThatThrownBy(() -> service.validate(fake)).isInstanceOf(InvalidFileException.class);
    }

    @Test
    void rejectsTooLargeFileWith400() {
        var big = new MockMultipartFile("file", "big.pdf", "application/pdf", new byte[2048]);
        InvalidFileException ex = assertThrows(InvalidFileException.class, () -> service.validate(big));
        assertThat(ex.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void rejectsEmptyFile() {
        var empty = new MockMultipartFile("file", "empty.pdf", "application/pdf", new byte[0]);
        assertThatThrownBy(() -> service.validate(empty)).isInstanceOf(InvalidFileException.class);
    }
}
