package com.warehouse.warehouse.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class InternalAccessFilterTest {

    private final InternalAccessFilter filter = new InternalAccessFilter(true, "secret-key");

    private int call(String key) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/warehouses");
        if (key != null) {
            request.addHeader("X-Internal-Key", key);
        }
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        return response.getStatus();
    }

    @Test
    void directCallWithoutKeyIsForbidden() throws Exception {
        assertThat(call(null)).isEqualTo(403);
    }

    @Test
    void wrongKeyIsForbidden() throws Exception {
        assertThat(call("guess")).isEqualTo(403);
    }

    @Test
    void correctKeyPasses() throws Exception {
        assertThat(call("secret-key")).isEqualTo(200);
    }
}
