package com.revanth.insurance.controller;

import com.revanth.insurance.dto.ChangePasswordRequest;
import com.revanth.insurance.dto.NotificationView;
import com.revanth.insurance.dto.ProfileRequest;
import com.revanth.insurance.dto.ProfileResponse;
import com.revanth.insurance.security.CurrentUser;
import com.revanth.insurance.service.NotificationService;
import com.revanth.insurance.service.ProfileService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** The signed-in person: profile, password and notifications. */
@RestController
@RequestMapping("/api/v1/me")
public class ProfileController {

    private final ProfileService profileService;
    private final NotificationService notificationService;

    public ProfileController(ProfileService profileService, NotificationService notificationService) {
        this.profileService = profileService;
        this.notificationService = notificationService;
    }

    @GetMapping
    public ProfileResponse me() {
        return profileService.get(CurrentUser.username());
    }

    @PutMapping
    public ProfileResponse update(@Valid @RequestBody ProfileRequest request) {
        return profileService.update(CurrentUser.username(), request);
    }

    @PostMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        profileService.changePassword(CurrentUser.username(), request);
    }

    @GetMapping("/notifications")
    public List<NotificationView> notifications() {
        return notificationService.forUser(CurrentUser.username());
    }

    @PostMapping("/notifications/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void readAll() {
        notificationService.markAllRead(CurrentUser.username());
    }
}
