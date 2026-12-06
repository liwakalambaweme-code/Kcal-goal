package com.kcalgoal.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kcalgoal.testsupport.ApiTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

class SecurityFlowTest extends ApiTestBase {

    @Test
    void protectedAddressWithoutTokenIsRefusedInJson() throws Exception {
        send("GET", "/api/v1/profile", null, null)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void garbageTokenIsRefused() throws Exception {
        send("GET", "/api/v1/profile", "not-a-real-token", null)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void validTokenOpensProtectedAddresses() throws Exception {
        String token = signUp("secureuser");
        send("GET", "/api/v1/auth/me", token, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("secureuser"));
        send("GET", "/api/v1/water?date=2026-01-01", token, null).andExpect(status().isOk());
    }

    @Test
    void loggedOutTokenIsRefusedEverywhere() throws Exception {
        String token = signUp("leaver");
        send("POST", "/api/v1/auth/logout", token, null).andExpect(status().isNoContent());
        send("GET", "/api/v1/auth/me", token, null).andExpect(status().isUnauthorized());
        send("GET", "/api/v1/profile", token, null).andExpect(status().isUnauthorized());
    }

    @Test
    void logoutStaysAlways204() throws Exception {
        send("POST", "/api/v1/auth/logout", null, null).andExpect(status().isNoContent());
        send("POST", "/api/v1/auth/logout", "junk", null).andExpect(status().isNoContent());
    }

    @Test
    void changePasswordNeedsAToken() throws Exception {
        send("POST", "/api/v1/auth/change-password", null, "{}").andExpect(status().isUnauthorized());
    }

    @Test
    void publicAddressesNeedNoToken() throws Exception {
        send("GET", "/api/v1/support", null, null).andExpect(status().isOk());
        String body = send("POST", "/api/v1/auth/login", null,
                "{\"identifier\":\"nobody\",\"password\":\"Passw0rdOK\"}")
                .andExpect(status().isUnauthorized()).andReturn().getResponse().getContentAsString();
        assertFalse(body.contains("\"UNAUTHORIZED\""), "wrong-password answer must come from the login code, not the front desk");
    }

    @Test
    void supportEditIsGuardedByItsOwnKeyNotByTheLogin() throws Exception {
        var result = mvc.perform(MockMvcRequestBuilders.put("/api/v1/support")
                        .header("X-Admin-Key", "definitely-wrong")
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON).content("{}"))
                .andReturn().getResponse();
        assertEquals(403, result.getStatus());
        assertFalse(result.getContentAsString().contains("UNAUTHORIZED"), "should be an ADMIN_* refusal, not a login refusal");
    }

    @Test
    void unknownAddressWithTokenIsStill404() throws Exception {
        String token = signUp("explorer");
        send("GET", "/api/v1/nothing-here", token, null).andExpect(status().isNotFound());
    }
}
