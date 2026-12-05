package org.pario.npv.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Makes term-end cancellations actually final.
 *
 * <p>Without this, a cancellation that "becomes final on the last day of the plan" would
 * stay active forever, because nothing else revisits a subscription after its end date
 * passes. Disable with {@code subscription.term-sweep.enabled=false}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(value = "subscription.term-sweep.enabled", matchIfMissing = true)
public class SubscriptionTermSweeper {

    private final SubscriptionCancellationService cancellationService;

    @Scheduled(
            initialDelayString = "${subscription.term-sweep.initial-delay-ms:60000}",
            fixedDelayString = "${subscription.term-sweep.interval-ms:900000}")
    public void closeFinishedTerms() {
        try {
            cancellationService.expireDueSubscriptions();
        } catch (RuntimeException failure) {
            // A sweep failure must not kill the schedule; the next run retries.
            log.error("Subscription term sweep failed", failure);
        }
    }
}
