package com.collabspace.common.exception;

import static org.assertj.core.api.Assertions.assertThat;

import com.collabspace.common.dto.ApiError;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void handleNotFoundReturns404WithApiError() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/boards/123");
        ResponseEntity<ApiError> response = handler.handleNotFound(
                new ResourceNotFoundException("Board not found"),
                request
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(404);
        assertThat(response.getBody().message()).isEqualTo("Board not found");
        assertThat(response.getBody().path()).isEqualTo("/api/v1/boards/123");
    }

    @Test
    void handleUnexpectedReturns500WithoutLeakingDetails() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/health");
        ResponseEntity<ApiError> response = handler.handleUnexpected(
                new RuntimeException("sensitive internal stack details"),
                request
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(500);
        assertThat(response.getBody().message()).isEqualTo("An unexpected error occurred");
    }
}
