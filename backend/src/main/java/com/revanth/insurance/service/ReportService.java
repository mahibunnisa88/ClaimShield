package com.revanth.insurance.service;

import com.revanth.insurance.dto.ClaimSummaryResponse;
import com.revanth.insurance.dto.ClaimSummaryRow;
import com.revanth.insurance.repository.ClaimRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class ReportService {

    private final ClaimRepository claimRepository;

    public ReportService(ClaimRepository claimRepository) {
        this.claimRepository = claimRepository;
    }

    @Transactional(readOnly = true)
    public ClaimSummaryResponse claimsSummary() {
        List<ClaimSummaryRow> rows = claimRepository.claimsSummary();
        long totalClaims = rows.stream().mapToLong(ClaimSummaryRow::claimCount).sum();
        BigDecimal totalAmount = rows.stream()
                .map(ClaimSummaryRow::totalClaimedAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new ClaimSummaryResponse(rows, totalClaims, totalAmount);
    }
}
