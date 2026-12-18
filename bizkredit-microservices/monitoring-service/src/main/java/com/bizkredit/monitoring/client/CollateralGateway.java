package com.bizkredit.monitoring.client;

import com.bizkredit.monitoring.dto.DrawdownDTO;
import com.bizkredit.monitoring.dto.FacilityDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Thin facade over CollateralServiceClient that unwraps the ApiResponse
 * envelope. Error responses from collateral-service are turned into this
 * service's exceptions by config.FeignErrorDecoder (a missing facility
 * becomes ResourceNotFoundException), so only the best-effort writes
 * below catch anything.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class CollateralGateway {

    private final CollateralServiceClient client;

    public List<FacilityDTO> getFacilitiesByStatus(String status) {
        return ApiResponses.listOrEmpty(client.getFacilities(status));
    }

    public List<FacilityDTO> getAllFacilities() {
        return ApiResponses.listOrEmpty(client.getFacilities(null));
    }

    // BP2-49/58 renewal-pipeline widget.
    public List<FacilityDTO> getExpiringFacilities(int withinDays) {
        return ApiResponses.listOrEmpty(client.getExpiringFacilities(withinDays));
    }

    public FacilityDTO getFacility(Long facilityId) {
        return ApiResponses.required(client.getFacility(facilityId), "Facility not found: " + facilityId);
    }

    public List<DrawdownDTO> getDrawdownsByFacility(Long facilityId) {
        return ApiResponses.listOrEmpty(client.getDrawdownsByFacility(facilityId));
    }

    /** Best-effort - the classification algorithm's decision already stands either way. */
    public void updateNpaStatus(Long facilityId, String status) {
        try {
            client.updateNpaStatus(facilityId, status);
        } catch (Exception e) {
            log.warn("Could not update NPA status for facility {} to {}: {}", facilityId, status, e.getMessage());
        }
    }

    /** Best-effort - same reasoning as updateNpaStatus. */
    public void markDrawdownOverdue(Long facilityId, Long drawdownId) {
        try {
            client.markDrawdownOverdue(facilityId, drawdownId);
        } catch (Exception e) {
            log.warn("Could not mark drawdown {} overdue on facility {}: {}", drawdownId, facilityId, e.getMessage());
        }
    }
}
