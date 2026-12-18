package com.bizkredit.collateral.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Read-only projection of sme-loan-service's LoanApplication.
 * collateral-service reads the applicant to notify and the status to check
 * before transitioning it further; the rest is passed through by the
 * facility renewal-history endpoint.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoanApplicationDTO {
    private Long applicationId;
    private Long applicantUserId;
    private String status;
    private String productType;
    private BigDecimal requestedAmount;
    private Integer tenure;
    private String purpose;
    private LocalDate applicationDate;
    private Long assignedAnalystId;
    private Long renewedFromFacilityId;
}
