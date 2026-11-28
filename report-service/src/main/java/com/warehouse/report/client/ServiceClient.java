package com.warehouse.report.client;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.warehouse.report.exception.ServiceUnavailableException;

/** Reads lists from other services; instances are chosen by Spring Cloud LoadBalancer. */
@Component
public class ServiceClient {

    private final LoadBalancerClient loadBalancer;
    private final String internalKey;

    public ServiceClient(LoadBalancerClient loadBalancer,
            @Value("${internal.api-key:warehouse-internal-key-change-me}") String internalKey) {
        this.loadBalancer = loadBalancer;
        this.internalKey = internalKey;
    }

    public List<Map<String, Object>> getList(String serviceId, String path) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(2));
        factory.setReadTimeout(Duration.ofSeconds(5));

        for (int attempt = 1; attempt <= 3; attempt++) {
            ServiceInstance instance = loadBalancer.choose(serviceId);
            if (instance == null) {
                break;
            }
            try {
                List<Map<String, Object>> body = RestClient.builder()
                        .baseUrl(instance.getUri().toString())
                        .requestFactory(factory)
                        .build()
                        .get().uri(path)
                        .header("X-Internal-Key", internalKey)
                        .retrieve()
                        .body(new ParameterizedTypeReference<List<Map<String, Object>>>() {
                        });
                return body == null ? List.of() : body;
            } catch (RestClientException e) {
                // retry, possibly on another instance
            }
        }
        throw new ServiceUnavailableException(serviceId + " is currently unavailable");
    }
}
