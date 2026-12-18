package com.bizkredit.credit;

import com.bizkredit.credit.config.FeignErrorDecoder;
import com.bizkredit.credit.exception.BadRequestException;
import com.bizkredit.credit.exception.ForbiddenException;
import com.bizkredit.credit.exception.ResourceNotFoundException;
import feign.Request;
import feign.Response;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class FeignErrorDecoderTest {

    private final FeignErrorDecoder decoder = new FeignErrorDecoder();

    private static Response response(int status, String body) {
        Request request = Request.create(Request.HttpMethod.GET, "http://sme-loan-service/api/loan-applications/9",
                Map.of(), null, StandardCharsets.UTF_8, null);
        return Response.builder().status(status).request(request)
                .body(body, StandardCharsets.UTF_8).headers(Map.of()).build();
    }

    @Test
    void notFound_becomesResourceNotFound_withDownstreamMessage() {
        Exception e = decoder.decode("k", response(404, "{\"success\":false,\"message\":\"Application not found: 9\",\"data\":null}"));
        assertThat(e).isInstanceOf(ResourceNotFoundException.class).hasMessage("Application not found: 9");
    }

    @Test
    void otherClientError_becomesBadRequest() {
        Exception e = decoder.decode("k", response(400, "{\"message\":\"Invalid status transition\"}"));
        assertThat(e).isInstanceOf(BadRequestException.class).hasMessage("Invalid status transition");
    }

    @Test
    void forbidden_becomesForbidden() {
        assertThat(decoder.decode("k", response(403, ""))).isInstanceOf(ForbiddenException.class);
    }

    @Test
    void serverError_becomesIllegalState() {
        Exception e = decoder.decode("k", response(500, "oops"));
        assertThat(e).isInstanceOf(IllegalStateException.class).hasMessageContaining("HTTP 500");
    }
}
