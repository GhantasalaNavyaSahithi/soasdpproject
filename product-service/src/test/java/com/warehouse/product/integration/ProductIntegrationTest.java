package com.warehouse.product.integration;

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
class ProductIntegrationTest {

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
    void createsProductAndRejectsDuplicateSku() throws Exception {
        String body = "{\"name\":\"IT Item\",\"sku\":\"IT-" + System.nanoTime() + "\",\"price\":5}";

        assertThat(postJson("/api/products", body).getStatus()).isEqualTo(201);
        assertThat(postJson("/api/products", body).getStatus()).isEqualTo(409);
    }

    @Test
    void rejectsNegativePrice() throws Exception {
        assertThat(postJson("/api/products", "{\"name\":\"A\",\"sku\":\"A\",\"price\":-1}")
                .getStatus()).isEqualTo(400);
    }

    @Test
    void unknownProductIs404() throws Exception {
        assertThat(getStatus("/api/products/999999999")).isEqualTo(404);
    }
}
