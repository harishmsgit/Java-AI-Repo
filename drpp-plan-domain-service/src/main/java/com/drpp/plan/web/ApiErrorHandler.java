package com.drpp.plan.web;

import java.util.ArrayList;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.RestClientResponseException;

import com.drpp.plan.contract.MappingException;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@RestControllerAdvice
public class ApiErrorHandler {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @ExceptionHandler(MappingException.class)
    ProblemDetail badRequest(MappingException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    /**
     * Pass RPSP's 4xx answers through (404, 422 with rule violations) so the UI can show them.
     * 5xx from RPSP becomes 502 without internal details.
     */
    @ExceptionHandler(RestClientResponseException.class)
    ProblemDetail downstream(RestClientResponseException e) {
        int code = e.getStatusCode().value();
        if (code >= 500) {
            return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, "Plan service is unavailable");
        }
        HttpStatus status = HttpStatus.resolve(code);
        ProblemDetail pd = ProblemDetail.forStatus(status == null ? HttpStatus.BAD_REQUEST : status);
        try {
            JsonNode body = JSON.readTree(e.getResponseBodyAsString());
            pd.setDetail(body.path("detail").asString("Request rejected"));
            if (body.has("violations")) {
                List<String> violations = new ArrayList<>();
                body.get("violations").forEach(v -> violations.add(v.asString()));
                pd.setProperty("violations", violations);
            }
        } catch (RuntimeException ignored) {
            pd.setDetail("Request rejected by plan service");
        }
        return pd;
    }
}
