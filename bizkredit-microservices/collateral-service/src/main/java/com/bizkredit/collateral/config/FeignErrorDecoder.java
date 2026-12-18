package com.bizkredit.collateral.config;

import com.bizkredit.collateral.exception.BadRequestException;
import com.bizkredit.collateral.exception.ForbiddenException;
import com.bizkredit.collateral.exception.ResourceNotFoundException;
import feign.Response;
import feign.codec.ErrorDecoder;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns an error response from another service into this service's own
 * exceptions, so the client Gateway classes don't each need a try/catch to
 * do it. GlobalExceptionHandler then maps them to the right HTTP status.
 *
 *   404        -> ResourceNotFoundException
 *   401 / 403  -> ForbiddenException (the internal system token was refused)
 *   other 4xx  -> BadRequestException (the other service rejected the request)
 *   5xx        -> IllegalStateException
 *
 * Connection failures (service down, not registered in Eureka) never reach
 * an ErrorDecoder; Feign throws a RetryableException for those.
 */
public class FeignErrorDecoder implements ErrorDecoder {

    private static final Pattern MESSAGE = Pattern.compile("\"message\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");

    @Override
    public Exception decode(String methodKey, Response response) {
        int status = response.status();
        String target = response.request().httpMethod() + " " + response.request().url();
        String detail = downstreamMessage(response);
        String message = target + " returned HTTP " + status + (detail != null ? ": " + detail : "");

        if (status == 404) return new ResourceNotFoundException(detail != null ? detail : message);
        if (status == 401 || status == 403) return new ForbiddenException(message);
        if (status >= 400 && status < 500) return new BadRequestException(detail != null ? detail : message);
        return new IllegalStateException(message);
    }

    // Pulls the "message" field out of the other service's ApiResponse body, if there is one.
    private static String downstreamMessage(Response response) {
        if (response.body() == null) return null;
        try (InputStream in = response.body().asInputStream()) {
            Matcher m = MESSAGE.matcher(new String(in.readNBytes(8192), StandardCharsets.UTF_8));
            return m.find() ? m.group(1) : null;
        } catch (IOException e) {
            return null;
        }
    }
}
