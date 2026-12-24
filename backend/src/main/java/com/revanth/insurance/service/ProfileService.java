package com.revanth.insurance.service;

import com.revanth.insurance.dto.ChangePasswordRequest;
import com.revanth.insurance.dto.ProfileRequest;
import com.revanth.insurance.dto.ProfileResponse;
import com.revanth.insurance.entity.AppUser;
import com.revanth.insurance.entity.PolicyHolder;
import com.revanth.insurance.repository.AppUserRepository;
import com.revanth.insurance.util.MaskingUtil;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

/** The signed-in person's own details. */
@Service
public class ProfileService {

    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public ProfileService(AppUserRepository appUserRepository, PasswordEncoder passwordEncoder,
                          AuditService auditService) {
        this.appUserRepository = appUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public ProfileResponse get(String username) {
        return toResponse(find(username));
    }

    @Transactional
    public ProfileResponse update(String username, ProfileRequest request) {
        AppUser user = find(username);
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (appUserRepository.existsByEmailIgnoreCaseAndIdNot(email, user.getId())) {
            throw new IllegalArgumentException("Another account already uses this email");
        }
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        if (hasText(request.phone())) {
            user.setPhone(request.phone());
        }
        PolicyHolder holder = user.getPolicyHolder();
        if (holder != null) {
            holder.setFullName(user.getFullName());
            holder.setEmail(email);
            holder.setAddress(request.address());
            if (hasText(request.phone())) {
                holder.setPhone(request.phone());
            }
            if (hasText(request.nationalId())) {
                holder.setNationalId(request.nationalId().toUpperCase(Locale.ROOT));
            }
        }
        appUserRepository.saveAndFlush(user);
        auditService.record(username, "PROFILE_UPDATED", "User", user.getId(), null);
        return toResponse(user);
    }

    @Transactional
    public void changePassword(String username, ChangePasswordRequest request) {
        AppUser user = find(username);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            throw new IllegalArgumentException("The current password is not correct");
        }
        user.setPassword(passwordEncoder.encode(request.newPassword()));
        appUserRepository.save(user);
        auditService.record(username, "PASSWORD_CHANGED", "User", user.getId(), null);
    }

    private AppUser find(String username) {
        return appUserRepository.findByUsername(username)
                .orElseThrow(() -> new BadCredentialsException("This account no longer exists"));
    }

    private ProfileResponse toResponse(AppUser u) {
        PolicyHolder h = u.getPolicyHolder();
        return new ProfileResponse(u.getUsername(), u.getFullName(), u.getEmail(), u.getRole().name(),
                h == null ? null : h.getId(), MaskingUtil.mask(u.getPhone()),
                h == null ? null : MaskingUtil.mask(h.getNationalId()), h == null ? null : h.getAddress(),
                h == null ? null : h.getDateOfBirth());
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
