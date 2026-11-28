package com.warehouse.auth.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

/**
 * Full application context against the local PostgreSQL database. Every test is
 * rolled back. Run with: mvn test -Dintegration=true
 */
@SpringBootTest(properties = { "eureka.client.enabled=false", "spring.cloud.config.enabled=false" })
@Transactional
@EnabledIfSystemProperty(named = "integration", matches = "true")
class AuthIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    private MockHttpServletResponse postJson(String path, String body) throws Exception {
        return mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body))
                .andReturn().getResponse();
    }

    private int getStatus(String path) throws Exception {
        return mvc.perform(get(path)).andReturn().getResponse().getStatus();
    }

    @Test
    void seededAdminCanLogIn() throws Exception {
        MockHttpServletResponse response = postJson("/api/auth/login",
                "{\"username\":\"admin\",\"password\":\"admin123\"}");

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getContentAsString()).contains("token", "ADMIN");
    }

    @Test
    void wrongPasswordIs401() throws Exception {
        assertThat(postJson("/api/auth/login",
                "{\"username\":\"admin\",\"password\":\"nope\"}").getStatus()).isEqualTo(401);
    }

    @Test
    void shortPasswordIsRejected() throws Exception {
        assertThat(postJson("/api/auth/register",
                "{\"username\":\"ituser\",\"password\":\"1\"}").getStatus()).isEqualTo(400);
    }
}
