package com.finpilot.health.controller;

import com.finpilot.health.dto.ApiError;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.dao.DataIntegrityViolationException;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ApiExceptionHandlerTest {

    @Test
    void returnsStandardErrorResponseWhenDatabaseIsUnavailable() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/v1/health");

        var response = new ApiExceptionHandler().handleDatabaseFailure(request);

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
        ApiError error = response.getBody();
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE.value(), error.status());
        assertEquals("Database operation failed", error.message());
        assertEquals("/api/v1/health", error.path());
    }

    @Test
    void returnsConflictForDuplicateIncomeSchedule() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/v1/income/recurring");

        var response = new ApiExceptionHandler().handleDataConflict(
                new DataIntegrityViolationException("duplicate key"),
                request
        );

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals("The requested change conflicts with existing data", response.getBody().message());
    }
}
