package com.revanth.insurance.dto;

import java.math.BigDecimal;

public record OfficerView(String username, String fullName, Long reviewed, Long openNow, Long decisions,
                          BigDecimal averageDays) {
}
