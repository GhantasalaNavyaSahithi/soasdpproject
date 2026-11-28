package com.warehouse.inventory.client;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.context.annotation.Primary;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.warehouse.inventory.exception.ResourceNotFoundException;
import com.warehouse.inventory.exception.ServiceUnavailableException;
import com.warehouse.inventory.resilience.SimpleCircuitBreaker;

/**
 * Takes the place of LookupClient (@Primary) and adds: timeouts, retry (safe
 * because these are GET calls), round-robin load balancing, a circuit breaker
 * per service and the internal service key.
 */
@Component
@Primary
public class ResilientLookupClient extends LookupClient {

    private static final int MAX_ATTEMPTS = 3;

    private final DiscoveryClient discoveryClient;
    private final String internalKey;
    private final AtomicInteger next = new AtomicInteger();
    private final Map<String, SimpleCircuitBreaker> breakers = new ConcurrentHashMap<>();

    public ResilientLookupClient(DiscoveryClient discoveryClient,
            @Value("${internal.api-key:warehouse-internal-key-change-me}") String internalKey) {
        super(discoveryClient);
        this.discoveryClient = discoveryClient;
        this.internalKey = internalKey;
    }

    @Override
    public Object getProduct(Long productId) {
        return call("product-service", "/api/products/" + productId, "Product", productId);
    }

    @Override
    public Object getWarehouse(Long warehouseId) {
        return call("warehouse-service", "/api/warehouses/" + warehouseId, "Warehouse", warehouseId);
    }

    private Object call(String serviceId, String path, String label, Long id) {
        SimpleCircuitBreaker breaker = breakers.computeIfAbsent(
                serviceId, s -> new SimpleCircuitBreaker(3, 10_000));
        if (!breaker.allowRequest()) {
            throw new ServiceUnavailableException(
                    label + " service is temporarily unavailable (circuit open)");
        }

        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            List<ServiceInstance> instances = discoveryClient.getInstances(serviceId);
            if (instances == null || instances.isEmpty()) {
                break;
            }
            ServiceInstance instance =
                    instances.get(Math.floorMod(next.getAndIncrement(), instances.size()));

            SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
            factory.setConnectTimeout(Duration.ofSeconds(2));
            factory.setReadTimeout(Duration.ofSeconds(5));
            try {
                Object body = RestClient.builder()
                        .baseUrl(instance.getUri().toString())
                        .requestFactory(factory)
                        .build()
                        .get().uri(path)
                        .header("X-Internal-Key", internalKey)
                        .retrieve()
                        .body(Object.class);
                breaker.recordSuccess();
                return body;
            } catch (HttpClientErrorException.NotFound e) {
                breaker.recordSuccess();
                throw new ResourceNotFoundException(label + " not found with id: " + id);
            } catch (RestClientException e) {
                // try the next instance
            }
        }
        breaker.recordFailure();
        throw new ServiceUnavailableException(label + " service is currently unavailable");
    }
}
