package com.bizkredit.collateral.client;

import com.bizkredit.collateral.dto.UnderwritingDecisionDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.Optional;

/**
 * Thin facade over CreditServiceClient. Error responses are turned into this
 * service's exceptions by config.FeignErrorDecoder.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class CreditGateway {

    private final CreditServiceClient client;

    public Optional<UnderwritingDecisionDTO> getLatestDecisionForApplication(Long applicationId) {
        return ApiResponses.listOrEmpty(client.getProposalsByApplication(applicationId)).stream()
                .map(p -> fetchDecision(p.getProposalId()))
                .flatMap(Optional::stream)
                .max(Comparator.comparing(UnderwritingDecisionDTO::getDecisionDate));
    }

    /** A proposal with no decision yet is a normal, expected state - not an error. */
    private Optional<UnderwritingDecisionDTO> fetchDecision(Long proposalId) {
        try {
            return Optional.ofNullable(ApiResponses.orNull(client.getDecisionByProposal(proposalId)));
        } catch (Exception e) {
            log.debug("No decision yet for proposal {} (or credit-service unreachable): {}",
                    proposalId, e.getMessage());
            return Optional.empty();
        }
    }
}
