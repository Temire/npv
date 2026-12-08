package org.pario.npv.seeder;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.pario.npv.model.Subscription;
import org.pario.npv.model.SubscriptionCycleMapping;
import org.pario.npv.model.SubscriptionType;
import org.pario.npv.model.enums.SubscriptionCycle;
import org.pario.npv.repo.SubscriptionCycleMappings;
import org.pario.npv.repo.SubscriptionTypes;
import org.pario.npv.repo.Subscriptions;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;


@Component
@RequiredArgsConstructor
@Slf4j
public class SubscriptionSeeder implements CommandLineRunner {

    private final SubscriptionTypes subscriptionTypes;

    private final Subscriptions subscriptions;

    private final SubscriptionCycleMappings subscriptionCycleMappings;

    @Override
    @Transactional
    public void run(String... args) {
        seedSubscriptionTypes();
    }


    private void seedSubscriptionTypes() {
        log.info("Starting subscription type seeding...");

        // Create RECURRING subscription type
        createSubscriptionTypeIfNotExists("RECURRING", "Recurring subscription plan for specific features");

        // Create ONE_TIME_PAYMENT subscription type
        createSubscriptionTypeIfNotExists("ONE_TIME_PAYMENT", "One-time payment for single activity");

        log.info("Subscription type seeding completed.");
    }

    private void createSubscriptionTypeIfNotExists(String name, String description) {
        if (!subscriptionTypes.existsByName(name)) {
            SubscriptionType subscriptionType = new SubscriptionType();
            subscriptionType.setName(name);
            subscriptionType.setDescription(description);
            var saved = subscriptionTypes.save(subscriptionType);
            log.info("Created subscription type: {}", name);

            if("ONE_TIME_PAYMENT".equals(name)) {
                // Board definition: one search returning up to ten results, plus one
                // downloadable report of those results.
                createSubscriptionIfNotExists("ONE TIME SEARCH",
                        "One search returning up to 10 results, plus one downloadable report of those results",
                        200000, SubscriptionCycle.ONE_TIME, saved, 1, 1, 10);
            }

            if("RECURRING".equals(name)) {
                // Recurring plan allowances are still a Board decision, so this plan seeds
                // unmetered: a zero allowance means the activity is not counted, not that
                // none of it is granted.
                createSubscriptionIfNotExists("BASIC PLAN", "Basic subscription plan with limited features",
                        1900000, SubscriptionCycle.MONTHLY, saved, 0, 0, 0);
            }

        } else {
            log.info("Subscription type already exists: {}", name);
        }
    }

    private void createSubscriptionIfNotExists(String name, String description, long amount,
                                               SubscriptionCycle subscriptionCycle, SubscriptionType subscriptionType,
                                               long searchAllowance, long reportAllowance, long searchResultCap) {
        if (!subscriptions.existsByName(name)) {
            Subscription subscription = new Subscription();
            subscription.setName(name);
            subscription.setDescription(description);
            subscription.setSubscriptionType(subscriptionType);
            var savedSubscription = subscriptions.save(subscription);

            createSubscriptionCycleMappingIfNotExists(savedSubscription.getId(), amount, subscriptionCycle,
                    searchAllowance, reportAllowance, searchResultCap);

            log.info("Created subscription : {}", name);
        } else {
            log.info("Subscription already exists: {}", name);
        }
    }

    private void createSubscriptionCycleMappingIfNotExists(long subscriptionId, long amount,
                                                           SubscriptionCycle subscriptionCycle, long searchAllowance,
                                                           long reportAllowance, long searchResultCap) {
        if (!subscriptionCycleMappings.existsBySubscriptionIdAndSubscriptionCycle(subscriptionId, subscriptionCycle)) {
            SubscriptionCycleMapping subscriptionType = new SubscriptionCycleMapping();
            subscriptionType.setSubscriptionId(subscriptionId);
            subscriptionType.setSubscriptionCycle(subscriptionCycle);
            subscriptionType.setAmount(amount);
            subscriptionType.setSearchAllowance(searchAllowance);
            subscriptionType.setReportAllowance(reportAllowance);
            subscriptionType.setSearchResultCap(searchResultCap);
            subscriptionCycleMappings.save(subscriptionType);
            log.info("Created Subscription Cycle Mappings: {} {}", subscriptionId, subscriptionCycle);
        } else {
            log.info("Subscription Cycle Mappings already exists: {} {}", subscriptionId, subscriptionCycle);
        }
    }
}
