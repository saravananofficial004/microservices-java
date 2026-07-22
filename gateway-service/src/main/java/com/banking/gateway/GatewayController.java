package com.banking.gateway;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import java.util.*;

@RestController
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class GatewayController {

    private final RestTemplate restTemplate;

    @Value("${services.customer-service-url:http://localhost:9081}")
    private String customerUrl;
    @Value("${services.account-service-url:http://localhost:9082}")
    private String accountUrl;
    @Value("${services.transaction-service-url:http://localhost:9083}")
    private String transactionUrl;

    // ── Health ────────────────────────────────────────────────────────────────
    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "healthy", "service", "gateway-service");
    }

    // ── Dashboard ─────────────────────────────────────────────────────────────
    @GetMapping("/api/dashboard")
    public Map<String, Object> dashboard() {
        Map<String, Object> result = new LinkedHashMap<>();
        Map<String, String> health = new LinkedHashMap<>();
        Map<String, Object> stats = new LinkedHashMap<>();

        for (Map.Entry<String, String> svc : Map.of(
                "customer_service", customerUrl,
                "account_service", accountUrl,
                "transaction_service", transactionUrl).entrySet()) {
            try {
                restTemplate.getForObject(svc.getValue() + "/health", Map.class);
                health.put(svc.getKey(), "healthy");
            } catch (Exception e) { health.put(svc.getKey(), "unreachable"); }
        }

        try { stats.put("customers", restTemplate.getForObject(customerUrl + "/api/customers/stats", Map.class)); }
        catch (Exception e) { stats.put("customers", Map.of()); }
        try { stats.put("accounts", restTemplate.getForObject(accountUrl + "/api/accounts/stats", Map.class)); }
        catch (Exception e) { stats.put("accounts", Map.of()); }
        try { stats.put("transactions", restTemplate.getForObject(transactionUrl + "/api/transactions/stats", Map.class)); }
        catch (Exception e) { stats.put("transactions", Map.of()); }

        result.put("health", health);
        result.put("stats", stats);
        return result;
    }

    // ── Customer proxy ────────────────────────────────────────────────────────
    @RequestMapping(value = "/api/customers/**", method = {RequestMethod.GET, RequestMethod.POST,
            RequestMethod.PUT, RequestMethod.PATCH, RequestMethod.DELETE})
    public ResponseEntity<?> proxyCustomer(HttpServletRequest request, @RequestBody(required = false) Object body) {
        return proxy(request, customerUrl, body);
    }

    // ── Account proxy ─────────────────────────────────────────────────────────
    @RequestMapping(value = "/api/accounts/**", method = {RequestMethod.GET, RequestMethod.POST,
            RequestMethod.PUT, RequestMethod.PATCH, RequestMethod.DELETE})
    public ResponseEntity<?> proxyAccount(HttpServletRequest request, @RequestBody(required = false) Object body) {
        return proxy(request, accountUrl, body);
    }

    // ── Transaction proxy ─────────────────────────────────────────────────────
    @RequestMapping(value = "/api/transactions/**", method = {RequestMethod.GET, RequestMethod.POST,
            RequestMethod.PUT, RequestMethod.PATCH, RequestMethod.DELETE})
    public ResponseEntity<?> proxyTransaction(HttpServletRequest request, @RequestBody(required = false) Object body) {
        return proxy(request, transactionUrl, body);
    }

    // ── Generic proxy logic ───────────────────────────────────────────────────
    private ResponseEntity<?> proxy(HttpServletRequest request, String baseUrl, Object body) {
        String path = request.getRequestURI();
        String query = request.getQueryString();
        String url = baseUrl + path + (query != null ? "?" + query : "");
        HttpMethod method = HttpMethod.valueOf(request.getMethod());
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Object> entity = new HttpEntity<>(body, headers);
        try {
            return restTemplate.exchange(url, method, entity, Object.class);
        } catch (org.springframework.web.client.HttpClientErrorException e) {
            return ResponseEntity.status(e.getStatusCode()).body(e.getResponseBodyAsString());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("error", "Service unavailable", "message", e.getMessage()));
        }
    }
}
