package com.panamamatrix.exception;

import com.panamamatrix.pricing.EngineType;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests verifying every RFC 7807 {@link ProblemDetail} mapping in
 * {@link GlobalExceptionHandler}.
 */
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void handlesInvalidOptionAs400() {
        ProblemDetail problem = handler.handleInvalidOption(new InvalidOptionException("spotPrice must be > 0"));

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(problem.getTitle()).isEqualTo("Invalid Option Contract");
        assertThat(problem.getDetail()).isEqualTo("spotPrice must be > 0");
    }

    @Test
    void handlesResourceNotFoundAs404() {
        ProblemDetail problem = handler.handleNotFound(new ResourceNotFoundException("Instrument not found"));

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.NOT_FOUND.value());
        assertThat(problem.getTitle()).isEqualTo("Resource Not Found");
        assertThat(problem.getDetail()).isEqualTo("Instrument not found");
    }

    @Test
    void handlesEngineUnavailableAs501WithEngineTypeProperty() {
        ProblemDetail problem = handler.handleEngineUnavailable(
                new EngineUnavailableException(EngineType.NATIVE_C, "Native C engine not built"));

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.NOT_IMPLEMENTED.value());
        assertThat(problem.getTitle()).isEqualTo("Pricing Engine Unavailable");
        assertThat(problem.getProperties()).containsEntry("engineType", EngineType.NATIVE_C);
    }

    @Test
    void handlesMemoryLimitExceededAs413() {
        ProblemDetail problem = handler.handleMemoryLimit(new MemoryLimitExceededException("Cap exceeded"));

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.PAYLOAD_TOO_LARGE.value());
        assertThat(problem.getTitle()).isEqualTo("Off-Heap Memory Limit Exceeded");
    }

    @Test
    void handlesTypeMismatchAs400() {
        MethodArgumentTypeMismatchException ex = new MethodArgumentTypeMismatchException(
                "not-a-uuid", UUID.class, "id", null, new IllegalArgumentException("bad uuid"));

        ProblemDetail problem = handler.handleTypeMismatch(ex);

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(problem.getTitle()).isEqualTo("Invalid Parameter");
        assertThat(problem.getDetail()).contains("id").contains("not-a-uuid");
    }

    @Test
    void handlesUnreadableJsonAs400() {
        HttpMessageNotReadableException ex = new HttpMessageNotReadableException(
                "Malformed JSON",
                new MockHttpInputMessage("{".getBytes(StandardCharsets.UTF_8))
        );

        ProblemDetail problem = handler.handleUnreadableBody(ex);

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(problem.getTitle()).isEqualTo("Malformed Request");
    }

    @Test
    void handlesDataIntegrityViolationAs409() {
        ProblemDetail problem = handler.handleDataIntegrityViolation(
                new DataIntegrityViolationException("chk_fi_spot_price violated"));

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.CONFLICT.value());
        assertThat(problem.getTitle()).isEqualTo("Database Constraint Violation");
    }

    @Test
    void handlesDataAccessExceptionAs503() {
        ProblemDetail problem = handler.handleDataAccessException(
                new QueryTimeoutException("Database timed out"));

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE.value());
        assertThat(problem.getTitle()).isEqualTo("Database Error");
    }

    @Test
    void handlesUnexpectedExceptionAs500() {
        ProblemDetail problem = handler.handleUnexpected(new RuntimeException("boom"));

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR.value());
        assertThat(problem.getTitle()).isEqualTo("Internal Server Error");
        assertThat(problem.getDetail()).doesNotContain("boom");
    }
}
