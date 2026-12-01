package com.kcalgoal.testsupport;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.kcalgoal.auth.CapturingEmailSender;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/** Shared set-up for tests that call the API as a logged-in user. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"local", "test"})
public abstract class ApiTestBase {

    protected static final String PASSWORD = "Passw0rdOK";

    @Autowired protected MockMvc mvc;
    @Autowired protected JdbcTemplate jdbc;
    @Autowired protected CapturingEmailSender mail;

    @BeforeEach
    void cleanDatabase() {
        // users CASCADE also empties every table that belongs to a user
        jdbc.execute("TRUNCATE TABLE users CASCADE");
        mail.clear();
    }

    /** Registers, verifies and logs in a new user; returns the session token. */
    protected String signUp(String username) throws Exception {
        String email = username + "@example.com";
        send("POST", "/api/v1/auth/register", null, """
                {"username":"%s","email":"%s","password":"%s","passwordConfirm":"%s","termsAccepted":true}
                """.formatted(username, email, PASSWORD, PASSWORD)).andExpect(status().isCreated());
        send("POST", "/api/v1/auth/verify-email", null, """
                {"email":"%s","code":"%s"}""".formatted(email, mail.lastCodeFor(email))).andExpect(status().isOk());
        String body = send("POST", "/api/v1/auth/login", null, """
                {"identifier":"%s","password":"%s"}""".formatted(username, PASSWORD))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    protected ResultActions send(String method, String path, String token, String json) throws Exception {
        var builder = switch (method) {
            case "POST" -> MockMvcRequestBuilders.post(path);
            case "PUT" -> MockMvcRequestBuilders.put(path);
            case "DELETE" -> MockMvcRequestBuilders.delete(path);
            default -> MockMvcRequestBuilders.get(path);
        };
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        if (json != null) {
            builder.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mvc.perform(builder);
    }

    protected ResultActions get(String path, String token) throws Exception { return send("GET", path, token, null); }
    protected ResultActions post(String path, String token, String json) throws Exception { return send("POST", path, token, json); }
    protected ResultActions put(String path, String token, String json) throws Exception { return send("PUT", path, token, json); }
    protected ResultActions delete(String path, String token) throws Exception { return send("DELETE", path, token, null); }

    protected static String body(ResultActions r) throws Exception {
        return r.andReturn().getResponse().getContentAsString();
    }

    protected static double num(String json, String path) {
        return ((Number) JsonPath.read(json, path)).doubleValue();
    }
}