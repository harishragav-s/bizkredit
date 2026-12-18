package com.bizkredit.credit.client;

import com.bizkredit.credit.dto.LoanApplicationDTO;
import com.bizkredit.credit.dto.PromoterDTO;
import com.bizkredit.credit.dto.SMEBusinessDTO;
import com.bizkredit.credit.exception.BadRequestException;
import com.bizkredit.credit.exception.ForbiddenException;
import com.bizkredit.credit.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Thin facade over SmeServiceClient that unwraps the ApiResponse envelope.
 *
 * Error responses from sme-loan-service are already turned into this
 * service's exceptions by config.FeignErrorDecoder (404 becomes
 * ResourceNotFoundException, and so on), so methods here only catch where a
 * failure is deliberately tolerated.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class SmeGateway {

    private final SmeServiceClient client;

    public LoanApplicationDTO getApplication(Long applicationId) {
        return ApiResponses.required(client.getApplication(applicationId),
                "Application not found: " + applicationId);
    }

    /** Promoters are optional scoring input - an empty list is a valid result. */
    public List<PromoterDTO> getPromoters(Long businessId) {
        if (businessId == null) return List.of();
        try {
            return ApiResponses.listOrEmpty(client.getPromoters(businessId));
        } catch (Exception e) {
            log.warn("Could not load promoters for business {}: {}", businessId, e.getMessage());
            return List.of();
        }
    }

    /**
     * The SME business behind an application, fetched by ID. Optional
     * scoring input like promoters, so a failure returns null.
     */
    public SMEBusinessDTO getBusiness(Long businessId) {
        if (businessId == null) return null;
        try {
            return ApiResponses.orNull(client.getBusiness(businessId));
        } catch (Exception e) {
            log.warn("Could not load business {}: {}", businessId, e.getMessage());
            return null;
        }
    }

    /**
     * Advances the application's status in sme-loan-service.
     *
     * SmeServiceClient declares this as @PostMapping, not @PatchMapping:
     * Feign's default HTTP client (java.net.HttpURLConnection) can't send
     * PATCH, and SMELoanController.updateStatus accepts both verbs.
     *
     * If sme-loan-service rejects the transition (a 4xx), that is a real
     * problem and is rethrown. Connectivity failures and 5xx are logged and
     * swallowed, since the decision/proposal write that triggered this is
     * already committed and must not roll back.
     */
    public void updateApplicationStatus(Long applicationId, String status) {
        try {
            client.updateApplicationStatus(applicationId, status);
            log.info("Application {} advanced to {}", applicationId, status);
        } catch (ResourceNotFoundException | BadRequestException | ForbiddenException e) {
            log.error("sme-loan-service rejected status update for application {} to {}: {}",
                    applicationId, status, e.getMessage());
            throw new IllegalStateException(
                    "Could not advance application " + applicationId + " to " + status
                            + " - sme-loan-service rejected the request: " + e.getMessage(), e);
        } catch (Exception e) {
            log.warn("Could not update application {} to {}: {}", applicationId, status, e.getMessage());
        }
    }
}
