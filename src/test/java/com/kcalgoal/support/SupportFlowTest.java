package com.kcalgoal.support;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kcalgoal.testsupport.ApiTestBase;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

@TestPropertySource(properties = "kcalgoal.admin.api-key=test-admin-key-123")
class SupportFlowTest extends ApiTestBase {

    @AfterEach
    void restoreDefaults() {
        jdbc.update("UPDATE support_info SET email = 'support@example.com', phone = NULL, website = NULL WHERE id = 1");
    }

    private org.springframework.test.web.servlet.ResultActions update(String key, String json) throws Exception {
        var req = MockMvcRequestBuilders.put("/api/v1/support").contentType(MediaType.APPLICATION_JSON).content(json);
        if (key != null) {
            req.header("X-Admin-Key", key);
        }
        return mvc.perform(req);
    }

    @Test
    void anyoneCanSeeHowToReachSupport() throws Exception {
        get("/api/v1/support", null).andExpect(status().isOk()).andExpect(jsonPath("$.email").isNotEmpty());
    }

    @Test
    void onlyTheAdminKeyCanChangeIt() throws Exception {
        update(null, "{\"email\":\"help@kcal.example\"}").andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ADMIN_KEY_INVALID"));
        update("wrong-key", "{\"email\":\"help@kcal.example\"}").andExpect(status().isForbidden());
        update("test-admin-key-123", "{\"email\":\"help@kcal.example\",\"phone\":\"+260 000 000 000\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("help@kcal.example"));
        get("/api/v1/support", null).andExpect(jsonPath("$.email").value("help@kcal.example"))
                .andExpect(jsonPath("$.phone").value("+260 000 000 000"));
        update("test-admin-key-123", "{\"phone\":\"\"}").andExpect(status().isOk()).andExpect(jsonPath("$.phone").isEmpty());
        update("test-admin-key-123", "{\"email\":\"not-an-email\"}").andExpect(status().isBadRequest());
    }
}
