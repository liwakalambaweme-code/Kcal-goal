package com.kcalgoal.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kcalgoal.testsupport.ApiTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

@TestPropertySource(properties = "kcalgoal.rate-limit.auth-per-minute=3")
class RateLimitFlowTest extends ApiTestBase {

    private ResultActions loginFrom(String ip) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.post("/api/v1/auth/login")
                .with(request -> {
                    request.setRemoteAddr(ip);
                    return request;
                })
                .contentType("application/json")
                .content("{\"identifier\":\"nobody\",\"password\":\"Passw0rdOK\"}"));
    }

    @Test
    void fourthAttemptInAMinuteIsRefusedWith429() throws Exception {
        for (int i = 0; i < 3; i++) {
            loginFrom("10.9.9.1").andExpect(status().isUnauthorized());   // wrong login, but let through
        }
        var response = loginFrom("10.9.9.1")
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.status").value(429))
                .andExpect(jsonPath("$.code").value("TOO_MANY_REQUESTS"))
                .andExpect(jsonPath("$.retryAfterSeconds").isNumber())
                .andReturn().getResponse();
        assertNotNull(response.getHeader("Retry-After"));
    }

    @Test
    void anotherAddressIsNotAffected() throws Exception {
        for (int i = 0; i < 4; i++) {
            loginFrom("10.9.9.2");
        }
        loginFrom("10.9.9.2").andExpect(status().isTooManyRequests());
        loginFrom("10.9.9.3").andExpect(status().isUnauthorized());
    }

    @Test
    void onlyTheAuthAddressesAreLimited() throws Exception {
        for (int i = 0; i < 10; i++) {
            int code = mvc.perform(MockMvcRequestBuilders.get("/api/v1/support")
                            .with(request -> {
                                request.setRemoteAddr("10.9.9.4");
                                return request;
                            }))
                    .andReturn().getResponse().getStatus();
            assertEquals(200, code);
        }
    }
}
