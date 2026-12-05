package org.pario.npv.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.pario.npv.api.response.EntitlementView;
import org.pario.npv.model.EntitlementConsumption;
import org.pario.npv.model.UserSubscription;
import org.pario.npv.model.enums.EntitlementKind;
import org.pario.npv.model.enums.SubscriptionStatus;
import org.pario.npv.repo.EntitlementConsumptions;
import org.pario.npv.repo.UserSubscriptions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Proves against the real database that an allowance cannot be spent twice.
 *
 * <p>Row locks and a read-then-write check are not enough on their own: two transactions can
 * both pass a check that is only in application code. The guarantee here is the unique
 * operation key, so it has to be tested where it actually lives — MySQL. The probe rows this
 * writes are removed afterwards.
 */
@SpringBootTest
class EntitlementConsumptionDatabaseTest {

    private static final long PROBE_USER_ID = 99_000_017L;
    private static final String PROBE_EMAIL = "paraaaa11-entitlement-probe@pario.ng";
    private static final String KEY = "search:paraaaa11-db-race";

    @Autowired private EntitlementService entitlementService;
    @Autowired private UserSubscriptions subscriptions;
    @Autowired private EntitlementConsumptions consumptions;

    private Long probeSubscriptionId;

    @BeforeEach
    void seedPlan() {
        cleanUp();
        UserSubscription plan = new UserSubscription();
        plan.setUserId(PROBE_USER_ID);
        plan.setActive(true);
        plan.setStatus(SubscriptionStatus.ACTIVE);
        plan.setSubscriptionId(1L);
        plan.setSubscriptionCycleId(1L);
        plan.setSearchAllowance(5);
        plan.setReportAllowance(5);
        plan.setSearchesUsed(0);
        plan.setReportsUsed(0);
        plan.setSubscriptionStartDate(Instant.now().minusSeconds(3600));
        plan.setSubscriptionEndDate(Instant.now().plusSeconds(86_400));
        probeSubscriptionId = subscriptions.save(plan).getId();
    }

    @AfterEach
    void cleanUp() {
        consumptions.findByOperationKey(KEY).ifPresent(consumptions::delete);
        consumptions.findByOperationKey("search:paraaaa11-db-duplicate").ifPresent(consumptions::delete);
        subscriptions.findByUserIdAndActive(PROBE_USER_ID, true).ifPresent(subscriptions::delete);
        if (probeSubscriptionId != null) {
            subscriptions.findById(probeSubscriptionId).ifPresent(subscriptions::delete);
            probeSubscriptionId = null;
        }
    }

    @Test
    void databaseRefusesASecondReceiptForTheSameOperation() {
        consumptions.saveAndFlush(receipt("search:paraaaa11-db-duplicate"));

        assertThrows(DataIntegrityViolationException.class,
                () -> consumptions.saveAndFlush(receipt("search:paraaaa11-db-duplicate")));
    }

    @Test
    void concurrentRetriesOfOneSearchRequestSpendExactlyOneSearch() throws Exception {
        int attempts = 4;
        ExecutorService workers = Executors.newFixedThreadPool(attempts);
        List<Callable<Object>> calls = new ArrayList<>();
        for (int attempt = 0; attempt < attempts; attempt++) {
            calls.add(() -> {
                try {
                    return entitlementService.consumeSearch(PROBE_USER_ID, PROBE_EMAIL, KEY);
                } catch (RuntimeException refused) {
                    return refused;
                }
            });
        }

        List<Future<Object>> outcomes;
        try {
            outcomes = workers.invokeAll(calls, 60, TimeUnit.SECONDS);
        } finally {
            workers.shutdown();
            assertTrue(workers.awaitTermination(60, TimeUnit.SECONDS), "workers did not finish");
        }

        int views = 0;
        for (Future<Object> outcome : outcomes) {
            Object result = outcome.get();
            if (result instanceof EntitlementView view) {
                views++;
                assertEquals(EntitlementView.Source.SUBSCRIPTION, view.getSource());
            } else {
                fail("Concurrent retry of the same request failed: " + result);
            }
        }
        assertEquals(attempts, views, "every retry of the same request should get an answer");

        UserSubscription plan = subscriptions.findById(probeSubscriptionId).orElseThrow();
        assertEquals(1, plan.getSearchesUsed(), "the allowance must only move once per request");
        assertEquals(4, plan.remainingSearches());
        assertTrue(consumptions.findByOperationKey(KEY).isPresent());
    }

    private EntitlementConsumption receipt(String key) {
        EntitlementConsumption receipt = new EntitlementConsumption();
        receipt.setOperationKey(key);
        receipt.setKind(EntitlementKind.SEARCH);
        receipt.setUserEmail(PROBE_EMAIL);
        receipt.setUserId(PROBE_USER_ID);
        receipt.setSource("SUBSCRIPTION");
        receipt.setResultCap(10);
        receipt.setConsumedAt(Instant.now());
        return receipt;
    }
}
