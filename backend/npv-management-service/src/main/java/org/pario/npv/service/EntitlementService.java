package org.pario.npv.service;

import lombok.extern.slf4j.Slf4j;
import org.pario.npv.api.response.EntitlementView;
import org.pario.npv.exception.ApplicationException;
import org.pario.npv.model.EntitlementConsumption;
import org.pario.npv.model.SubscriptionCycleMapping;
import org.pario.npv.model.UserSubscription;
import org.pario.npv.model.enums.EntitlementKind;
import org.pario.npv.model.enums.SubscriptionStatus;
import org.pario.npv.payment.SearchPayment;
import org.pario.npv.payment.SearchPayments;
import org.pario.npv.payment.enums.PaymentStatus;
import org.pario.npv.repo.EntitlementConsumptions;
import org.pario.npv.repo.SubscriptionCycleMappings;
import org.pario.npv.repo.UserSubscriptions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * What a paying customer is entitled to, and the single place those entitlements are spent.
 *
 * <p>The Board's model has two shapes and this service covers both:
 * <ul>
 *   <li>A <strong>one-time purchase</strong> buys one search returning up to the configured
 *       result cap, plus one downloadable report of those results. The report is a report
 *       of <em>those</em> results, so it only unlocks once the search has been run.</li>
 *   <li>A <strong>subscription</strong> carries per-term allowances taken from the plan's
 *       billing cycle: a number of covered searches and a number of downloadable reports.</li>
 * </ul>
 *
 * <p>A recurring plan is preferred over a one-time purchase, so a subscriber does not burn
 * a purchase they could still use after the plan lapses.
 *
 * <p>Spending is <strong>idempotent per operation key</strong> and serialized on the row that
 * carries the allowance. A caller that retries after a lost response, or two requests racing
 * for the same operation, spend once. Callers that pass no key get the unguarded behaviour,
 * which is only safe for operations with no retry path.
 */
@Slf4j
@Service
public class EntitlementService {

    private final UserSubscriptions userSubscriptions;
    private final SubscriptionCycleMappings subscriptionCycleMappings;
    private final SearchPayments searchPayments;
    private final EntitlementConsumptions consumptions;
    private final long oneTimeResultCap;
    private final long defaultSubscriptionResultCap;

    /**
     * This bean through its transaction proxy. Spring replaces the self-assignment with the
     * proxy, so the transactional spend below really starts a transaction when called from
     * the non-transactional orchestration method. In a unit test it stays {@code this}.
     */
    private EntitlementService self = this;

    public EntitlementService(
            UserSubscriptions userSubscriptions,
            SubscriptionCycleMappings subscriptionCycleMappings,
            SearchPayments searchPayments,
            EntitlementConsumptions consumptions,
            @Value("${payment.search.result-cap:10}") long oneTimeResultCap,
            @Value("${payment.subscription.default-result-cap:10}") long defaultSubscriptionResultCap) {
        this.userSubscriptions = userSubscriptions;
        this.subscriptionCycleMappings = subscriptionCycleMappings;
        this.searchPayments = searchPayments;
        this.consumptions = consumptions;
        this.oneTimeResultCap = oneTimeResultCap;
        this.defaultSubscriptionResultCap = defaultSubscriptionResultCap;
    }

    @Autowired
    void setSelf(@Lazy EntitlementService self) {
        this.self = self;
    }

    /** Results a one-time purchase is capped at, for the checkout copy and for billing. */
    public long oneTimeResultCap() {
        return oneTimeResultCap;
    }

    /** Reads the current entitlement without spending any of it. */
    public EntitlementView entitlement(long userId, String userEmail) {
        Optional<UserSubscription> plan = servingSubscription(userId);
        if (plan.isPresent()) {
            return view(plan.get());
        }
        return oneTimePurchase(userEmail).map(this::view)
                .orElseGet(() -> EntitlementView.none(
                        "No active plan and no unused one-time purchase. Buy a search or subscribe to a plan."));
    }

    /** Spends one search without retry protection. */
    public EntitlementView consumeSearch(long userId, String userEmail) {
        return consumeSearch(userId, userEmail, null);
    }

    /**
     * Spends one search, at most once per operation key. Fails rather than silently allowing
     * an unpaid search, so the cap is enforced here and not left to the caller.
     */
    public EntitlementView consumeSearch(long userId, String userEmail, String operationKey) {
        return consume(EntitlementKind.SEARCH, userId, userEmail, operationKey);
    }

    /** Spends one report download without retry protection. */
    public EntitlementView consumeReportDownload(long userId, String userEmail) {
        return consumeReportDownload(userId, userEmail, null);
    }

    /** Spends one report download, at most once per operation key. */
    public EntitlementView consumeReportDownload(long userId, String userEmail, String operationKey) {
        return consume(EntitlementKind.REPORT, userId, userEmail, operationKey);
    }

    // ------------------------------------------------------------ idempotent orchestration

    private EntitlementView consume(EntitlementKind kind, long userId, String userEmail, String operationKey) {
        String key = operationKey == null || operationKey.isBlank() ? null : operationKey.trim();
        if (key != null) {
            Optional<EntitlementView> replay = replay(key, kind, userId, userEmail);
            if (replay.isPresent()) {
                return replay.get();
            }
        }
        try {
            return self.spend(kind, userId, userEmail, key);
        } catch (DataIntegrityViolationException raced) {
            // Another request committed this exact operation first; this transaction rolled
            // back, so nothing was spent twice. Report the winner's outcome.
            log.info("Entitlement {} for key {} was already recorded by a concurrent request", kind, key);
            return replay(key, kind, userId, userEmail).orElseThrow(() -> new ApplicationException(
                    "Could not record this " + kind.name().toLowerCase() + ". Please try again."));
        }
    }

    private Optional<EntitlementView> replay(String operationKey, EntitlementKind kind, long userId, String userEmail) {
        if (operationKey == null) {
            return Optional.empty();
        }
        return consumptions.findByOperationKey(operationKey).map(record -> {
            if (record.getKind() != kind || record.getUserId() != userId
                    || record.getUserEmail() == null || !record.getUserEmail().equalsIgnoreCase(userEmail)) {
                throw new ApplicationException(
                        "This operation reference has already been used for a different request.");
            }
            EntitlementView current = entitlement(userId, userEmail);
            return current.toBuilder()
                    .source(source(record.getSource(), current.getSource()))
                    .userSubscriptionId(record.getUserSubscriptionId() == null
                            ? current.getUserSubscriptionId() : record.getUserSubscriptionId())
                    .purchaseReference(record.getPurchaseReference() == null
                            ? current.getPurchaseReference() : record.getPurchaseReference())
                    .resultCap(record.getResultCap() > 0 ? record.getResultCap() : current.getResultCap())
                    .message("Already counted against this request; nothing further was spent.")
                    .build();
        });
    }

    private EntitlementView.Source source(String recorded, EntitlementView.Source fallback) {
        try {
            return recorded == null ? fallback : EntitlementView.Source.valueOf(recorded);
        } catch (IllegalArgumentException unknown) {
            return fallback;
        }
    }

    /**
     * Spends the entitlement and records the operation key in the same transaction, so the
     * spend and its receipt either both land or neither does.
     */
    @Transactional
    public EntitlementView spend(EntitlementKind kind, long userId, String userEmail, String operationKey) {
        Optional<UserSubscription> plan = lockedServingSubscription(userId);
        if (plan.isPresent()) {
            UserSubscription subscription = plan.get();
            if (kind == EntitlementKind.SEARCH) {
                if (subscription.searchMetered() && subscription.remainingSearches() <= 0) {
                    throw new ApplicationException(
                            "This plan's search allowance for the current term is used up.");
                }
                // Recorded even on an unmetered plan: the cancellation rules turn on whether
                // any part of the plan has been used.
                subscription.setSearchesUsed(subscription.getSearchesUsed() + 1);
            } else {
                if (subscription.reportMetered() && subscription.remainingReports() <= 0) {
                    throw new ApplicationException(
                            "This plan's report download allowance for the current term is used up.");
                }
                subscription.setReportsUsed(subscription.getReportsUsed() + 1);
            }
            closeIfAllowanceExhausted(subscription);
            EntitlementView spent = view(userSubscriptions.save(subscription));
            record(operationKey, kind, userId, userEmail, EntitlementView.Source.SUBSCRIPTION,
                    subscription.getId(), null, spent.getResultCap());
            return spent;
        }

        SearchPayment candidate = oneTimePurchase(userEmail).orElseThrow(() -> new ApplicationException(
                "No active plan and no unused one-time purchase. Buy a search or subscribe to a plan."));
        SearchPayment purchase = searchPayments.findLockedById(candidate.getId()).orElse(candidate);
        if (kind == EntitlementKind.SEARCH) {
            if (!purchase.searchAvailable()) {
                throw new ApplicationException("The search on this purchase has already been used.");
            }
            purchase.setSearchUsed(true);
            purchase.setSearchUsedAt(Instant.now());
        } else {
            if (purchase.isReportDownloaded()) {
                throw new ApplicationException("The report on this purchase has already been downloaded.");
            }
            if (!purchase.isSearchUsed()) {
                throw new ApplicationException(
                        "Run the search before downloading its report: the report covers that search's results.");
            }
            purchase.setReportDownloaded(true);
            purchase.setReportDownloadedAt(Instant.now());
        }
        EntitlementView spent = view(searchPayments.save(purchase));
        record(operationKey, kind, userId, userEmail, EntitlementView.Source.ONE_TIME_PURCHASE,
                null, purchase.getReference(), spent.getResultCap());
        return spent;
    }

    /**
     * Writes the receipt for this operation key. Flushed immediately so a racing duplicate
     * surfaces as a constraint violation here, inside the spending transaction, rather than
     * after it has committed.
     */
    private void record(String operationKey, EntitlementKind kind, long userId, String userEmail,
                        EntitlementView.Source source, Long subscriptionId, String purchaseReference,
                        long resultCap) {
        if (operationKey == null) {
            return;
        }
        EntitlementConsumption consumption = new EntitlementConsumption();
        consumption.setOperationKey(operationKey);
        consumption.setKind(kind);
        consumption.setUserEmail(userEmail);
        consumption.setUserId(userId);
        consumption.setSource(source.name());
        consumption.setUserSubscriptionId(subscriptionId);
        consumption.setPurchaseReference(purchaseReference);
        consumption.setResultCap(resultCap);
        consumption.setConsumedAt(Instant.now());
        consumptions.saveAndFlush(consumption);
    }

    // ---------------------------------------------------------------- internals

    /**
     * The subscription currently serving this user, if any. A term-end cancellation still
     * serves, which is the whole point of the Board's rule.
     */
    private Optional<UserSubscription> servingSubscription(long userId) {
        return userSubscriptions.findByUserIdAndActive(userId, true).filter(this::serving);
    }

    /** As {@link #servingSubscription} but takes the row for update before it is spent. */
    private Optional<UserSubscription> lockedServingSubscription(long userId) {
        return userSubscriptions.findLockedActiveByUserId(userId).filter(this::serving);
    }

    private boolean serving(UserSubscription subscription) {
        if (!subscription.isActive()) {
            return false;
        }
        if (subscription.getStatus() == SubscriptionStatus.CANCELLED_PENDING_REFUND
                || subscription.getStatus() == SubscriptionStatus.CANCELLED_REFUNDED
                || subscription.getStatus() == SubscriptionStatus.UPGRADED
                || subscription.getStatus() == SubscriptionStatus.EXPIRED) {
            return false;
        }
        Instant endsAt = subscription.getAccessEndsAt() == null
                ? subscription.getSubscriptionEndDate() : subscription.getAccessEndsAt();
        // An allowance-based term (end date not after start) is bounded by its allowance
        // rather than by the clock, so it is not time-expired here.
        if (endsAt == null || subscription.getSubscriptionStartDate() == null
                || !endsAt.isAfter(subscription.getSubscriptionStartDate())) {
            return true;
        }
        return endsAt.isAfter(Instant.now());
    }

    /**
     * Closes an allowance-based term once nothing is left on it. Time-based terms keep
     * running to their end date even when the allowance is spent, so a renewal is not
     * forced early.
     */
    private void closeIfAllowanceExhausted(UserSubscription subscription) {
        Instant start = subscription.getSubscriptionStartDate();
        Instant end = subscription.getSubscriptionEndDate();
        boolean allowanceBased = start == null || end == null || !end.isAfter(start);
        boolean metered = subscription.searchMetered() || subscription.reportMetered();
        if (allowanceBased && metered
                && subscription.remainingSearches() == 0 && subscription.remainingReports() == 0) {
            subscription.setActive(false);
            subscription.setStatus(SubscriptionStatus.EXPIRED);
            subscription.setAccessEndsAt(Instant.now());
        }
    }

    /** The oldest paid purchase that still has something left on it. */
    private Optional<SearchPayment> oneTimePurchase(String userEmail) {
        if (userEmail == null || userEmail.isBlank()) {
            return Optional.empty();
        }
        List<SearchPayment> paid = searchPayments
                .findByUserEmailIgnoreCaseAndStatusOrderByVerifiedAtAsc(userEmail, PaymentStatus.SUCCESSFUL);
        return paid.stream()
                .filter(purchase -> purchase.searchAvailable() || purchase.reportAvailable())
                .min(Comparator.comparing(SearchPayment::getVerifiedAt,
                        Comparator.nullsLast(Comparator.naturalOrder())));
    }

    private EntitlementView view(UserSubscription subscription) {
        boolean serving = serving(subscription);
        boolean searchMetered = subscription.searchMetered();
        boolean reportMetered = subscription.reportMetered();
        return EntitlementView.builder()
                .source(EntitlementView.Source.SUBSCRIPTION)
                .userSubscriptionId(subscription.getId())
                .searchAvailable(serving && (!searchMetered || subscription.remainingSearches() > 0))
                .reportAvailable(serving && (!reportMetered || subscription.remainingReports() > 0))
                .searchesRemaining(searchMetered ? subscription.remainingSearches() : -1)
                .reportsRemaining(reportMetered ? subscription.remainingReports() : -1)
                .searchesUnmetered(!searchMetered)
                .reportsUnmetered(!reportMetered)
                .resultCap(subscriptionResultCap(subscription))
                .accessEndsAt(subscription.getAccessEndsAt() == null
                        ? subscription.getSubscriptionEndDate() : subscription.getAccessEndsAt())
                .build();
    }

    private EntitlementView view(SearchPayment purchase) {
        long cap = purchase.getResultCap() > 0 ? purchase.getResultCap() : oneTimeResultCap;
        return EntitlementView.builder()
                .source(EntitlementView.Source.ONE_TIME_PURCHASE)
                .purchaseReference(purchase.getReference())
                .searchAvailable(purchase.searchAvailable())
                .reportAvailable(purchase.reportAvailable())
                .searchesRemaining(purchase.searchAvailable() ? 1 : 0)
                .reportsRemaining(purchase.isReportDownloaded() ? 0 : 1)
                .resultCap(cap)
                .message(purchase.reportAvailable()
                        ? "The search has been used; the report of those results is still available."
                        : null)
                .build();
    }

    private long subscriptionResultCap(UserSubscription subscription) {
        return subscriptionCycleMappings.findById(subscription.getSubscriptionCycleId())
                .map(SubscriptionCycleMapping::getSearchResultCap)
                .filter(cap -> cap > 0)
                .orElse(defaultSubscriptionResultCap);
    }
}
