package com.revanth.insurance.service;

import com.revanth.insurance.entity.PolicyHolder;
import com.revanth.insurance.entity.AppUser;
import com.revanth.insurance.entity.Policy;
import com.revanth.insurance.enums.Role;
import com.revanth.insurance.repository.AppUserRepository;
import com.revanth.insurance.security.CurrentUser;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

/** A policy holder may only touch their own policies and claims. Staff roles are not restricted here. */
@Component
public class AccessGuard {

    private final AppUserRepository appUserRepository;

    public AccessGuard(AppUserRepository appUserRepository) {
        this.appUserRepository = appUserRepository;
    }

    /** The signed-in customer's record id, or null for staff (who may see every record). */
    public Long holderScope() {
        return CurrentUser.hasRole(Role.POLICY_HOLDER) ? currentHolder().getId() : null;
    }

    public PolicyHolder currentHolder() {
        return appUserRepository.findByUsername(CurrentUser.username())
                .map(AppUser::getPolicyHolder)
                .orElseThrow(() -> new AccessDeniedException("Not a policy holder"));
    }

    public void checkCanAccess(Policy policy) {
        if (!CurrentUser.hasRole(Role.POLICY_HOLDER)) {
            return;
        }
        AppUser user = appUserRepository.findByUsername(CurrentUser.username())
                .orElseThrow(() -> new AccessDeniedException("Unknown user"));
        boolean owner = user.getPolicyHolder() != null
                && user.getPolicyHolder().getId().equals(policy.getHolder().getId());
        if (!owner) {
            throw new AccessDeniedException("Not your policy");
        }
    }
}
