package com.warehouse.inventory.client;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.warehouse.inventory.exception.ResourceNotFoundException;
import com.warehouse.inventory.exception.ServiceUnavailableException;

/**
 * Calls product-service and warehouse-service. Addresses are looked up in
 * Eureka by service id on every call, so nothing is hardcoded.
 */
@Component
public class LookupClient {

    private final DiscoveryClient discoveryClient;

    public LookupClient(DiscoveryClient discoveryClient) {
        this.discoveryClient = discoveryClient;
    }

    public Object getProduct(Long productId) {
        return fetch("product-service", "/api/products/" + productId,
                "Product", productId);
    }

    public Object getWarehouse(Long warehouseId) {
        return fetch("warehouse-service", "/api/warehouses/" + warehouseId,
                "Warehouse", warehouseId);
    }

    private Object fetch(String serviceId, String path,
                         String label, Long id) {

        RestClient client = RestClient.create(resolveBaseUrl(serviceId, label));

        try {
            return client.get().uri(path).retrieve().body(Object.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw new ResourceNotFoundException(
                    label + " not found with id: " + id);
        } catch (ResourceAccessException e) {
            throw new ServiceUnavailableException(
                    label + " service is currently unavailable");
        } catch (RestClientException e) {
            throw new ServiceUnavailableException(
                    "Could not fetch " + label.toLowerCase() + " details");
        }
    }

    private String resolveBaseUrl(String serviceId, String label) {
        List<ServiceInstance> instances =
                discoveryClient.getInstances(serviceId);

        if (instances == null || instances.isEmpty()) {
            throw new ServiceUnavailableException(
                    label + " service is currently unavailable");
        }

        return instances.get(ThreadLocalRandom.current()
                .nextInt(instances.size())).getUri().toString();
    }
}
