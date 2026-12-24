package com.revanth.insurance.service;

import com.revanth.insurance.dto.LoginRequest;
import com.revanth.insurance.dto.LoginResponse;
import com.revanth.insurance.dto.RegisterRequest;
import com.revanth.insurance.entity.AppUser;
import com.revanth.insurance.entity.PolicyHolder;
import com.revanth.insurance.enums.Role;
import com.revanth.insurance.repository.AppUserRepository;
import com.revanth.insurance.repository.PolicyHolderRepository;
import com.revanth.insurance.security.JwtService;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class AuthService {

    private final AppUserRepository appUserRepository;
    private final PolicyHolderRepository holderRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuditService auditService;

    public AuthService(AppUserRepository appUserRepository, PolicyHolderRepository holderRepository,
                       PasswordEncoder passwordEncoder, JwtService jwtService, AuditService auditService) {
        this.appUserRepository = appUserRepository;
        this.holderRepository = holderRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.auditService = auditService;
    }

    /** The username field accepts a username or an email address. */
    public LoginResponse login(LoginRequest request) {
        String id = request.username().trim();
        AppUser user = appUserRepository.findByUsername(id)
                .or(() -> appUserRepository.findByEmailIgnoreCase(id))
                .filter(u -> passwordEncoder.matches(request.password(), u.getPassword()))
                // same message for unknown user and wrong password (no user enumeration)
                .orElseThrow(() -> new BadCredentialsException("The email or password is not correct."));
        String token = jwtService.generateToken(user.getUsername(), user.getRole().name());
        return new LoginResponse(token, "Bearer", user.getRole().name(), jwtService.getExpirationSeconds(),
                user.getUsername(), user.getFullName());
    }

    /** Creates a customer account. Staff accounts cannot be created here. */
    @Transactional
    public void register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (appUserRepository.existsByUsernameIgnoreCaseOrEmailIgnoreCase(email, email)
                || holderRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("An account with this email already exists. Sign in instead.");
        }
        PolicyHolder holder = new PolicyHolder();
        holder.setFullName(request.fullName().trim());
        holder.setEmail(email);
        holder.setPhone(request.phone());
        holder.setAddress(request.address().trim());
        holder.setDateOfBirth(request.dateOfBirth());
        holder = holderRepository.save(holder);

        AppUser user = new AppUser();
        user.setUsername(email);
        user.setFullName(holder.getFullName());
        user.setEmail(email);
        user.setPhone(request.phone());
        user.setRole(Role.POLICY_HOLDER);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setPolicyHolder(holder);
        appUserRepository.save(user);
        auditService.record(email, "ACCOUNT_CREATED", "PolicyHolder", holder.getId(), null);
    }
}
