package com.revanth.insurance.service;

import com.revanth.insurance.dto.ResetPasswordRequest;
import com.revanth.insurance.entity.AppUser;
import com.revanth.insurance.repository.AppUserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.List;
import java.util.Map;

/** A 6-digit code, valid for 15 minutes and 5 tries. Only its hash is stored. */
@Service
public class PasswordResetService {

    private static final Logger log = LoggerFactory.getLogger(PasswordResetService.class);
    private static final String BAD_CODE = "The code is wrong or has expired. Request a new one.";

    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbc;
    private final ObjectProvider<JavaMailSender> mail;
    private final AuditService auditService;
    private final String mailFrom;
    private final boolean logCode;
    private final SecureRandom random = new SecureRandom();

    public PasswordResetService(AppUserRepository appUserRepository, PasswordEncoder passwordEncoder, JdbcTemplate jdbc,
                                ObjectProvider<JavaMailSender> mail, AuditService auditService,
                                @Value("${app.mail.from:no-reply@revanthassure.example}") String mailFrom,
                                @Value("${app.mail.log-reset-code:false}") boolean logCode) {
        this.appUserRepository = appUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.jdbc = jdbc;
        this.mail = mail;
        this.auditService = auditService;
        this.mailFrom = mailFrom;
        this.logCode = logCode;
    }

    /** Never tells the caller whether the email has an account. */
    @Transactional
    public void request(String email) {
        AppUser user = appUserRepository.findByEmailIgnoreCase(email.trim()).orElse(null);
        if (user == null) {
            return;
        }
        String code = String.format("%06d", random.nextInt(1_000_000));
        jdbc.update("update password_resets set used = true where user_id = ?", user.getId());
        jdbc.update("insert into password_resets (user_id, code_hash, expires_at) "
                + "values (?, ?, localtimestamp + interval '15 minutes')", user.getId(), passwordEncoder.encode(code));

        JavaMailSender sender = mail.getIfAvailable();
        if (sender != null) {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(mailFrom);
            message.setTo(user.getEmail());
            message.setSubject("Your RevanthAssure reset code");
            message.setText("Your code is " + code + ". It works for 15 minutes. "
                    + "If you did not ask for it, ignore this email.");
            try {
                sender.send(message);
            } catch (MailException e) {
                log.error("Could not send the password reset email", e);
            }
        } else if (logCode) {
            log.warn("No mail server is set up. Password reset code for user {}: {}", user.getUsername(), code);
        } else {
            log.warn("Password reset was requested, but no mail server is set up");
        }
    }

    /** A wrong try must be counted, so this exception does not undo the update. */
    @Transactional(noRollbackFor = IllegalArgumentException.class)
    public void reset(ResetPasswordRequest request) {
        AppUser user = appUserRepository.findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(() -> new IllegalArgumentException(BAD_CODE));
        List<Map<String, Object>> rows = jdbc.queryForList(
                "select id, code_hash from password_resets where user_id = ? and not used and attempts < 5 "
                        + "and expires_at > localtimestamp order by id desc limit 1 for update", user.getId());
        if (rows.isEmpty()) {
            throw new IllegalArgumentException(BAD_CODE);
        }
        Object id = rows.get(0).get("id");
        if (!passwordEncoder.matches(request.code(), (String) rows.get(0).get("code_hash"))) {
            jdbc.update("update password_resets set attempts = attempts + 1 where id = ?", id);
            throw new IllegalArgumentException(BAD_CODE);
        }
        jdbc.update("update password_resets set used = true where id = ?", id);
        user.setPassword(passwordEncoder.encode(request.newPassword()));
        appUserRepository.save(user);
        auditService.record(user.getUsername(), "PASSWORD_RESET", "User", user.getId(), null);
    }
}
