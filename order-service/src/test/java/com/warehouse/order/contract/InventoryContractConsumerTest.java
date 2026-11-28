package com.warehouse.order.contract;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicReference;

import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.client.DefaultServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;

import com.warehouse.order.client.ResilientInventoryClient;
import com.warehouse.order.exception.BadRequestException;

/** The real client is run against a stub that behaves as the contract says. */
class InventoryContractConsumerTest {

    private HttpServer server;
    private final AtomicReference<String> received = new AtomicReference<>();

    private static Properties contract() throws IOException {
        Properties properties = new Properties();
        try (InputStream in = InventoryContractConsumerTest.class
                .getResourceAsStream("/contracts/decrease-stock.properties")) {
            properties.load(in);
        }
        return properties;
    }

    private ResilientInventoryClient clientAgainstStub(int status, String body) throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/", exchange -> {
            received.set(exchange.getRequestMethod() + " " + exchange.getRequestURI());
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();

        DiscoveryClient discovery = mock(DiscoveryClient.class);
        when(discovery.getInstances("inventory-service")).thenReturn(List.of(
                new DefaultServiceInstance("i1", "inventory-service", "localhost",
                        server.getAddress().getPort(), false)));
        return new ResilientInventoryClient(discovery, "key");
    }

    @AfterEach
    void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void sendsTheRequestDescribedByTheContract() throws IOException {
        Properties c = contract();
        clientAgainstStub(Integer.parseInt(c.getProperty("success.status")), "{}")
                .decreaseStock(1L, 2L, 4);

        assertThat(received.get())
                .startsWith(c.getProperty("method") + " " + c.getProperty("path"))
                .contains("productId=" + c.getProperty("query.productId"))
                .contains("warehouseId=" + c.getProperty("query.warehouseId"))
                .contains("quantity=" + c.getProperty("query.quantity"));
    }

    @Test
    void understandsTheContractFailureResponse() throws IOException {
        Properties c = contract();
        ResilientInventoryClient client = clientAgainstStub(
                Integer.parseInt(c.getProperty("failure.status")),
                "{\"message\":\"" + c.getProperty("failure.message") + "\"}");

        assertThatThrownBy(() -> client.decreaseStock(1L, 2L, 4))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining(c.getProperty("failure.message"));
    }
}
