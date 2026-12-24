package com.revanth.insurance.dto;

import java.time.LocalDate;

/** The signed-in person. Phone and national ID are masked. */
public record ProfileResponse(String username, String fullName, String email, String role, Long holderId,
                              String phone, String nationalId, String address, LocalDate dateOfBirth) {
}
