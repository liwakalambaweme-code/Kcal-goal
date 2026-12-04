package com.kcalgoal.notification;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kcalgoal.testsupport.ApiTestBase;
import org.junit.jupiter.api.Test;

class NotificationFlowTest extends ApiTestBase {

    private static final String URL = "/api/v1/notifications/preferences";

    @Test
    void preferencesNeedLogin() throws Exception {
        get(URL, null).andExpect(status().isUnauthorized());
    }

    @Test
    void everythingIsOffUntilThePersonAgrees() throws Exception {
        String token = signUp("notify1");
        get(URL, token).andExpect(status().isOk()).andExpect(jsonPath("$.mealReminders").value(false))
                .andExpect(jsonPath("$.consentGiven").value(false));
        put(URL, token, "{\"mealReminders\":true}").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONSENT_REQUIRED"));
        get(URL, token).andExpect(jsonPath("$.mealReminders").value(false));

        put(URL, token, "{\"mealReminders\":true,\"consent\":true}").andExpect(status().isOk())
                .andExpect(jsonPath("$.mealReminders").value(true)).andExpect(jsonPath("$.consentGiven").value(true));
    }

    @Test
    void theBedtimeReminderNeedsATime() throws Exception {
        String token = signUp("notify2");
        put(URL, token, "{\"bedtimeReminder\":true,\"consent\":true}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("bedtimeTime"));
        put(URL, token, "{\"bedtimeReminder\":true,\"bedtimeTime\":\"22:30\",\"consent\":true}").andExpect(status().isOk())
                .andExpect(jsonPath("$.bedtimeTime").value(containsString("22:30")));
    }

    @Test
    void withdrawingConsentSwitchesEverythingOff() throws Exception {
        String token = signUp("notify3");
        put(URL, token, "{\"weeklyTips\":true,\"mealReminders\":true,\"consent\":true}").andExpect(status().isOk());
        put(URL, token, "{\"consent\":false}").andExpect(status().isOk())
                .andExpect(jsonPath("$.weeklyTips").value(false)).andExpect(jsonPath("$.mealReminders").value(false))
                .andExpect(jsonPath("$.consentGiven").value(false));
        // switching something on again asks for consent again
        put(URL, token, "{\"weeklyTips\":true}").andExpect(status().isConflict());
    }
}
