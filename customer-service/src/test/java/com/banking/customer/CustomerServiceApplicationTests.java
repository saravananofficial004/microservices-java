package com.banking.customer;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Smoke test: fails the build if the Spring context can't start
 * (missing bean, broken wiring, bad properties, etc.) — the single
 * most useful test to run in CI before anything else.
 */
@SpringBootTest
class CustomerServiceApplicationTests {

    @Test
    void contextLoads() {
    }
}
