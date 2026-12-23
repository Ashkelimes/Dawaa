package com.dawaa.order.client;

import com.dawaa.common.exception.DawaaException;
import feign.Request;
import feign.Response;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class FeignErrorDecoderTest {

    private final FeignErrorDecoder decoder = new FeignErrorDecoder(JsonMapper.builder().build());

    @Test
    void keepsReasonAndMessageFromOtherService() {
        Response response = response(409, "{\"reason\":\"NO_STOCK\",\"message\":\"Not enough stock for Panadol\"}");

        DawaaException e = (DawaaException) decoder.decode("reserveStock", response);

        assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(e.getReason()).isEqualTo("NO_STOCK");
        assertThat(e.getMessage()).isEqualTo("Not enough stock for Panadol");
    }

    @Test
    void serverErrorBecomesServiceUnavailable() {
        DawaaException e = (DawaaException) decoder.decode("getDrug", response(500, "boom"));

        assertThat(e.getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(e.getReason()).isEqualTo("SERVICE_UNAVAILABLE");
    }

    private Response response(int status, String body) {
        Request request = Request.create(Request.HttpMethod.POST, "/test", Map.of(), null,
                StandardCharsets.UTF_8, null);
        return Response.builder()
                .status(status)
                .request(request)
                .headers(Map.of())
                .body(body, StandardCharsets.UTF_8)
                .build();
    }
}
