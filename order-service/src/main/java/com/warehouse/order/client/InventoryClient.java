package com.warehouse.order.client;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.warehouse.order.exception.BadRequestException;
import com.warehouse.order.exception.ServiceUnavailableException;

/**
 * Talks to inventory-service. The address is looked up in Eureka by service
 * id ("inventory-service") on every call, so no host:port is hardcoded.
 */
@Component
public class InventoryClient {

    private static final String SERVICE_ID = "inventory-service";

    private static final Pattern MESSAGE =
            Pattern.compile("\"message\"\\s*:\\s*\"([^\"]*)\"");

    private final DiscoveryClient discoveryClient;

    public InventoryClient(DiscoveryClient discoveryClient) {
        this.discoveryClient = discoveryClient;
    }

    public void decreaseStock(Long productId, Long warehouseId,
                              Integer quantity) {

        RestClient restClient = RestClient.create(resolveBaseUrl());

        try {
            restClient.put()
                    .uri(uri -> uri.path("/api/inventory/decrease")
                            .queryParam("productId", productId)
                            .queryParam("warehouseId", warehouseId)
                            .queryParam("quantity", quantity)
                            .build())
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException e) {
            throw new BadRequestException(
                    "Stock update failed: " + extractMessage(e));
        } catch (ResourceAccessException e) {
            throw new ServiceUnavailableException(
                    "Inventory service is currently unavailable");
        } catch (RestClientException e) {
            throw new ServiceUnavailableException(
                    "Inventory service could not process the request");
        }
    }

    private String resolveBaseUrl() {
        List<ServiceInstance> instances =
                discoveryClient.getInstances(SERVICE_ID);

        if (instances == null || instances.isEmpty()) {
            throw new ServiceUnavailableException(
                    "Inventory service is currently unavailable");
        }

        ServiceInstance instance = instances.get(
                ThreadLocalRandom.current().nextInt(instances.size()));

        return instance.getUri().toString();
    }

    private String extractMessage(HttpClientErrorException e) {
        Matcher matcher = MESSAGE.matcher(e.getResponseBodyAsString());
        return matcher.find() ? matcher.group(1) : e.getStatusText();
    }
}
