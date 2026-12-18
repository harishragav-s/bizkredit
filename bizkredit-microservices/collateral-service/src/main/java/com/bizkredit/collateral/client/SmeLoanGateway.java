package com.bizkredit.collateral.client;

import com.bizkredit.collateral.dto.LoanApplicationDTO;
import com.bizkredit.collateral.dto.SMEBusinessDTO;
import com.bizkredit.collateral.exception.BadRequestException;
import com.bizkredit.collateral.exception.ForbiddenException;
import com.bizkredit.collateral.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Thin facade over SmeLoanServiceClient that unwraps the ApiResponse
 * envelope. Error responses from sme-loan-service are turned into this
 * service's exceptions by config.FeignErrorDecoder, so methods here only
 * catch where a failure is deliberately tolerated or reworded.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class SmeLoanGateway {

    private final SmeLoanServiceClient client;

    public LoanApplicationDTO getApplication(Long applicationId) {
        return ApiResponses.required(client.getApplication(applicationId),
                "Application not found: " + applicationId);
    }

    public SMEBusinessDTO getBusiness(Long businessId) {
        return ApiResponses.required(client.getBusiness(businessId), "Business not found: " + businessId);
    }

    /** BP2-45/54 - applications created as renewals of a facility, most recent first. */
    public List<LoanApplicationDTO> getRenewalApplications(Long facilityId) {
        return ApiResponses.listOrEmpty(client.getRenewalApplications(facilityId));
    }

    /**
     * BP2-45/54 - creates the renewal LoanApplication via sme-loan-service.
     * Unlike updateApplicationStatus, a failure here must NOT be silently
     * swallowed: if the renewal application can't be created, the renewal
     * simply hasn't happened and the caller needs to know immediately,
     * rather than getting a false "renewal initiated" response.
     */
    public LoanApplicationDTO createApplication(Long businessId, Map<String, Object> application) {
        try {
            var body = client.createApplication(businessId, application);
            if (body == null || body.getData() == null) {
                throw new IllegalStateException("sme-loan-service returned no data for the renewal application");
            }
            return body.getData();
        } catch (Exception e) {
            log.error("Could not create renewal application for business {}: {}", businessId, e.getMessage());
            throw new IllegalStateException(
                    "Could not create the renewal application via sme-loan-service: " + e.getMessage(), e);
        }
    }

    /**
     * Advances the application's status in sme-loan-service (SANCTIONED ->
     * DISBURSED when the RM disburses a drawdown).
     *
     * Declared as @PostMapping in SmeLoanServiceClient (see credit-service's
     * SmeGateway for why). Best-effort: the local transition has already been
     * committed, so a connectivity failure or 5xx is logged and swallowed. A
     * 4xx means sme-loan-service actively rejected the transition, which is a
     * real problem, so it surfaces as an exception.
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
