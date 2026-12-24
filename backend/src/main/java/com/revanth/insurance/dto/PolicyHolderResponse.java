package com.revanth.insurance.dto;

/** nationalId and phone are masked, e.g. ********1234 */
public record PolicyHolderResponse(Long id, String fullName, String email, String nationalId, String phone) {
}
