package org.pario.npv;

import org.junit.jupiter.api.Test;
import org.pario.npv.api.SubscriptionApi;
import org.pario.npv.service.EntitlementService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Loads the real context so the wiring and the schema update are exercised, not just the
 * unit-tested logic: the entitlement ledger, its unique operation key, and the refund
 * dispatch columns all reach the database through this.
 */
@SpringBootTest
class NpvManagementServiceApplicationTests {

    @Autowired
    private EntitlementService entitlementService;

    @Autowired
    private SubscriptionApi subscriptionApi;

    @Test
    void contextLoads() {
        assertNotNull(entitlementService);
        assertNotNull(subscriptionApi);
    }
}
