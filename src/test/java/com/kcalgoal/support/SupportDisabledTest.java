package com.kcalgoal.support;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kcalgoal.testsupport.ApiTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/** With no admin key configured (the default), changing support details is switched off. */
class SupportDisabledTest extends ApiTestBase {

    @Test
    void changingSupportDetailsIsOffWithoutAKey() throws Exception {
        mvc.perform(MockMvcRequestBuilders.put("/api/v1/support").header("X-Admin-Key", "anything")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"a@b.com\"}"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("ADMIN_DISABLED"));
    }
}
