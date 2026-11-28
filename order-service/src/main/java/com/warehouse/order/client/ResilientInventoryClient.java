package com.warehouse.order.client;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.context.annotation.Primary;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.warehouse.order.exception.BadRequestException;
import com.warehouse.order.exception.ServiceUnavailableException;
import com.warehouse.order.resilience.SimpleCircuitBreaker;

/**
 * Takes the place of InventoryClient (@Primary) and adds: timeouts, round-robin
 * load balancing, a circuit breaker and the internal service key.
 * No automatic retry: decreasing stock is not idempotent, so a retry after a
 * timeout could deduct the same stock twice.
 */
@Component
@Primary
public class ResilientInventoryClient extends InventoryClient {

    private static final Pattern MESSAGE =
            Pattern.compile("\"message\"\\s*:\\s*\"([^\"]*)\"");

    private final DiscoveryClient discoveryClient;
    private final String internalKey;
    private final AtomicInteger next = new AtomicInteger();
    private final SimpleCircuitBreaker breaker = new SimpleCircuitBreaker(3, 10_000);

    public ResilientInventoryClient(DiscoveryClient discoveryClient,
            @Value("${internal.api-key:warehouse-internal-key-change-me}") String internalKey) {
        super(discoveryClient);
        this.discoveryClient = discoveryClient;
        this.internalKey = internalKey;
    }

    @Override
    public void decreaseStock(Long productId, Long warehouseId, Integer quantity) {
        if (!breaker.allowRequest()) {
            throw new ServiceUnavailableException(
                    "Inventory service is temporarily unavailable (circuit open)");
        }

        List<ServiceInstance> instances = discoveryClient.getInstances("inventory-service");
        if (instances == null || instances.isEmpty()) {
            breaker.recordFailure();
            throw new ServiceUnavailableException("Inventory service is currently unavailable");
        }
        ServiceInstance instance =
                instances.get(Math.floorMod(next.getAndIncrement(), instances.size()));

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(2));
        factory.setReadTimeout(Duration.ofSeconds(5));

        RestClient client = RestClient.builder()
                .baseUrl(instance.getUri().toString())
                .requestFactory(factory)
                .build();
        try {
            client.put()
                    .uri(uri -> uri.path("/api/inventory/decrease")
                            .queryParam("productId", productId)
                            .queryParam("warehouseId", warehouseId)
                            .queryParam("quantity", quantity)
                            .build())
                    .header("X-Internal-Key", internalKey)
                    .retrieve()
                    .toBodilessEntity();
            breaker.recordSuccess();
        } catch (HttpClientErrorException e) {
            breaker.recordSuccess(); // the service answered; this is a business error
            Matcher m = MESSAGE.matcher(e.getResponseBodyAsString());
            throw new BadRequestException(
                    "Stock update failed: " + (m.find() ? m.group(1) : e.getStatusText()));
        } catch (RestClientException e) {
            breaker.recordFailure();
            throw new ServiceUnavailableException("Inventory service is currently unavailable");
        }
    }
}
