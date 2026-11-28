package com.warehouse.inventory.contract;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.warehouse.inventory.client.LookupClient;
import com.warehouse.inventory.controller.InventoryController;
import com.warehouse.inventory.exception.BadRequestException;
import com.warehouse.inventory.exception.GlobalExceptionHandler;
import com.warehouse.inventory.service.InventoryService;

/** The real controller must honour the same contract the consumer relies on. */
class InventoryContractProviderTest {

    private InventoryService service;
    private MockMvc mvc;

    private static Properties contract() throws IOException {
        Properties properties = new Properties();
        try (InputStream in = InventoryContractProviderTest.class
                .getResourceAsStream("/contracts/decrease-stock.properties")) {
            properties.load(in);
        }
        return properties;
    }

    @BeforeEach
    void setUp() {
        service = mock(InventoryService.class);
        mvc = MockMvcBuilders
                .standaloneSetup(new InventoryController(service, mock(LookupClient.class)))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private MockHttpServletResponse send(Properties c) throws Exception {
        return mvc.perform(request(HttpMethod.valueOf(c.getProperty("method")), c.getProperty("path"))
                        .param("productId", c.getProperty("query.productId"))
                        .param("warehouseId", c.getProperty("query.warehouseId"))
                        .param("quantity", c.getProperty("query.quantity")))
                .andReturn().getResponse();
    }

    @Test
    void successResponseMatchesContract() throws Exception {
        Properties c = contract();

        assertThat(send(c).getStatus())
                .isEqualTo(Integer.parseInt(c.getProperty("success.status")));
        verify(service).decreaseStock(1L, 2L, 4);
    }

    @Test
    void failureResponseMatchesContract() throws Exception {
        Properties c = contract();
        doThrow(new BadRequestException(c.getProperty("failure.message")))
                .when(service).decreaseStock(1L, 2L, 4);

        MockHttpServletResponse response = send(c);

        assertThat(response.getStatus())
                .isEqualTo(Integer.parseInt(c.getProperty("failure.status")));
        assertThat(response.getContentAsString()).contains(c.getProperty("failure.message"));
    }
}
