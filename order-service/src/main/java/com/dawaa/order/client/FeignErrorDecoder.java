package com.dawaa.order.client;

import com.dawaa.common.exception.DawaaException;
import feign.Response;
import feign.codec.ErrorDecoder;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.InputStream;

@Component
public class FeignErrorDecoder implements ErrorDecoder {

    private final JsonMapper jsonMapper;

    public FeignErrorDecoder(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    @Override
    public Exception decode(String methodKey, Response response) {
        HttpStatus status = HttpStatus.resolve(response.status());
        if (status == null || status.is5xxServerError()) {
            return new DawaaException("SERVICE_UNAVAILABLE",
                    "A service needed for this request is not available, please try again later.",
                    HttpStatus.SERVICE_UNAVAILABLE);
        }
        try (InputStream body = response.body().asInputStream()) {
            JsonNode json = jsonMapper.readTree(body);
            return new DawaaException(json.path("reason").asString(), json.path("message").asString(), status);
        } catch (Exception e) {
            return new DawaaException("SERVICE_ERROR",
                    "Another service refused the request with status " + response.status(), status);
        }
    }
}
