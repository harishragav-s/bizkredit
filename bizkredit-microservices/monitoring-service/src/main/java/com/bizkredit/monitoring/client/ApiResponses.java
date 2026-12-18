package com.bizkredit.monitoring.client;

import com.bizkredit.monitoring.dto.ApiResponse;
import com.bizkredit.monitoring.exception.ResourceNotFoundException;

import java.util.List;

/** Unwraps the ApiResponse envelope that every service returns. */
final class ApiResponses {

    private ApiResponses() {
    }

    /** The payload, or ResourceNotFoundException if there is none. */
    static <T> T required(ApiResponse<T> body, String notFoundMessage) {
        if (body == null || body.getData() == null) {
            throw new ResourceNotFoundException(notFoundMessage);
        }
        return body.getData();
    }

    /** The payload, or null if there is none. */
    static <T> T orNull(ApiResponse<T> body) {
        return body == null ? null : body.getData();
    }

    /** The list payload, or an empty list if there is none. */
    static <T> List<T> listOrEmpty(ApiResponse<List<T>> body) {
        return (body == null || body.getData() == null) ? List.of() : body.getData();
    }
}
