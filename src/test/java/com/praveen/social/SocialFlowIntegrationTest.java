package com.praveen.social;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** End-to-end API flow: register -> login -> follow -> message -> history -> notifications. */
@SpringBootTest
@AutoConfigureMockMvc
class SocialFlowIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    private String registerAndLogin(String username, String email) throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + username + "\",\"username\":\"" + username
                                + "\",\"email\":\"" + email + "\",\"password\":\"secret123\"}"))
                .andExpect(status().isOk());
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"secret123\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("token").asText();
    }

    @Test
    void fullSocialFlow() throws Exception {
        String suffix = String.valueOf(System.nanoTime() % 100000);
        String alice = "alice" + suffix, bob = "bob" + suffix;
        String aliceToken = registerAndLogin(alice, alice + "@test.com");
        String bobToken = registerAndLogin(bob, bob + "@test.com");

        // Unauthenticated requests are rejected
        mvc.perform(get("/api/users/search")).andExpect(status().isForbidden());

        // Alice follows Bob
        mvc.perform(post("/api/users/" + bob + "/follow").header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.following").value(true))
                .andExpect(jsonPath("$.followerCount").value(1));

        // Alice sends Bob a message over REST
        mvc.perform(post("/api/messages").header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"receiverUsername\":\"" + bob + "\",\"content\":\"hello bob\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content").value("hello bob"));

        // Bob sees it in history, and has follow + message notifications
        mvc.perform(get("/api/messages/" + alice).header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].content").value("hello bob"));
        mvc.perform(get("/api/notifications").header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/api/health")).andExpect(status().isOk());
    }
}
