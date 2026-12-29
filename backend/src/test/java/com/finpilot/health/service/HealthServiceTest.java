package com.finpilot.health.service;

import com.finpilot.health.dto.HealthResponse;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class HealthServiceTest {

    @Test
    void reportsUpAfterDatabaseQuerySucceeds() {
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        when(jdbcTemplate.queryForObject("SELECT 1", Integer.class)).thenReturn(1);

        HealthResponse response = new HealthService(jdbcTemplate).check();

        assertEquals(new HealthResponse("UP", "UP"), response);
        verify(jdbcTemplate).queryForObject("SELECT 1", Integer.class);
    }
}
