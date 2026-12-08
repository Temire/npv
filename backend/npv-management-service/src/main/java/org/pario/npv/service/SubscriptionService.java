package org.pario.npv.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.pario.npv.api.request.CreateSubscriptionRequest;
import org.pario.npv.api.request.UserSubscriptionRequest;
import org.pario.npv.api.response.AvailableSubscription;
import org.pario.npv.api.response.SubscriptionCycleMap;
import org.pario.npv.api.response.SubscriptionResponse;
import org.pario.npv.api.response.UpgradeQuote;
import org.pario.npv.exception.ApplicationException;
import org.pario.npv.exception.PaymentFailedException;
import org.pario.npv.exception.SubscriptionAlreadyExistsException;
import org.pario.npv.exception.SubscriptionNotFoundException;
import org.pario.npv.model.Subscription;
import org.pario.npv.model.SubscriptionCycleMapping;
import org.pario.npv.model.SubscriptionType;
import org.pario.npv.model.UserSubscription;
import org.pario.npv.model.enums.SubscriptionCycle;
import org.pario.npv.model.enums.SubscriptionStatus;
import org.pario.npv.payment.*;
import org.pario.npv.payment.enums.CountryCode;
import org.pario.npv.payment.enums.CurrencyCode;
import org.pario.npv.payment.enums.PaymentStatus;
import org.pario.npv.repo.SubscriptionCycleMappings;
import org.pario.npv.repo.SubscriptionTypes;
import org.pario.npv.repo.Subscriptions;
import org.pario.npv.repo.UserSubscriptions;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/*
 * Created by Temire - 24/06/2024 (10:00)
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class SubscriptionService {
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    /** Flat provider surcharge added to every subscription charge, in the currency minor unit. */
    static final long SURCHARGE = 100;
    private final UserSubscriptions userSubscriptions;
    private final Subscriptions subscriptions;
    private final PaymentLogs paymentLogs;
    private final PaystackClient paystackClient;
    private final SubscriptionTypes subscriptionTypes;
    private final SubscriptionCycleMappings subscriptionCycleMappings;

    @SneakyThrows
    public SubscriptionResponse subscribe(UserSubscriptionRequest request) {
        if(!subscriptions.existsById(request.getSubscriptionId())){
            throw new SubscriptionNotFoundException("No Subscription with that id!");
        }
        if(!subscriptionCycleMappings.existsById(request.getSubscriptionCycleId())){
            throw new PaymentFailedException("No Subscription cycle mapping with that id!");
        }
        if(userSubscriptions.existsByUserIdAndActive(request.getUserId(), true)){
            throw new PaymentFailedException("User has an active subscription already!");
        }
        Subscription subscription = subscriptions.findById(request.getSubscriptionId()).orElseThrow(() -> new SubscriptionNotFoundException("No Subscription with that id!"));
        SubscriptionCycleMapping cycleMapping = subscriptionCycleMappings.findById(request.getSubscriptionCycleId()).orElseThrow(() -> new SubscriptionNotFoundException("No Subscription cycle mapping with that id!"));

        if (cycleMapping.getSubscriptionId() != request.getSubscriptionId()) {
            throw new PaymentFailedException("The selected billing cycle does not belong to this subscription!" );
        }
        UUID transactionRef = UUID.randomUUID();
        var response = initiatePayment(transactionRef, request, cycleMapping);
        if(response.isStatus()) {
            // Create an instance of PaymentLog
            PaymentLog paymentLog = new PaymentLog();
            // Set the fields using the setters
            paymentLog.setTransactionRef(transactionRef);
            paymentLog.setAmount(cycleMapping.getAmount());
            paymentLog.setUserEmail(request.getEmail());
            paymentLog.setUserId(request.getUserId());
            paymentLog.setSubscriptionId(request.getSubscriptionId());
            paymentLog.setSubscriptionCycleId(request.getSubscriptionCycleId());
            paymentLog.setSurcharge(SURCHARGE);
            paymentLog.setCurrency(CurrencyCode.NGN);
            paymentLog.setCountry(CountryCode.NG);
            paymentLog.setPaymentStatus(PaymentStatus.PENDING);
            paymentLog.setResponseCode("01");
            paymentLog.setResponseMessage(response.getMessage());
            paymentLog.setProviderInitializeResponse(OBJECT_MAPPER.writeValueAsString(response));

            paymentLog.setPaystackTransactionAccessCode(response.getData().getAccessCode());
            paymentLog.setPaystackCheckoutUrl(response.getData().getAuthorizationUrl());
            paymentLog.setPaystackTransactionRef(response.getData().getReference());
            paymentLog.setPaymentRef("PAY_%s_%s_%s".formatted(subscription.getSubscriptionType().getName(), cycleMapping.getSubscriptionCycle(), Instant.now().toEpochMilli()));
            paymentLogs.save(paymentLog);

            return SubscriptionResponse.builder()
                    .checkoutLink(response.getData().getAuthorizationUrl())
                    .transactionRef(transactionRef.toString())
                    .status(PaymentStatus.PAYMENT_INITIATED.name())
                    .build();
        }
        else{
            throw new PaymentFailedException("Payment Service could not be initiated! Kindly wait about 10 minutes before retrying!");
        }
    }


    @SneakyThrows
    @Transactional
    public SubscriptionResponse finalizeSubscriptionPayment(String transactionRef, String authenticatedEmail) {
        PaymentLog paymentLog = paymentLogs.findByTransactionRef(UUID.fromString(transactionRef)).orElseThrow(() -> new ApplicationException("Invalid transaction reference!"));
        if (paymentLog.getUserEmail() == null || !paymentLog.getUserEmail().equalsIgnoreCase(authenticatedEmail)) {
            throw new ApplicationException("Transaction does not belong to the authenticated user!", "43", HttpStatus.FORBIDDEN.value());
        }
        if (paymentLog.getPaymentStatus() == PaymentStatus.SUCCESSFUL) {
            var existing = userSubscriptions.findByUserIdAndActive(paymentLog.getUserId(), true)
                    .orElseThrow(() -> new PaymentFailedException("This payment has already been processed. No active subscription remains."));
            return SubscriptionResponse.builder().status("SUCCESS").subscription(existing).build();
        }
        SubscriptionCycleMapping cycleMapping = subscriptionCycleMappings.findById(paymentLog.getSubscriptionCycleId()).orElseThrow(() -> new SubscriptionNotFoundException("No Subscription with that id!"));;

            var transaction = paystackClient.verify(transactionRef);

            if (transaction != null && transaction.isStatus() && transaction.getData() != null) {
                String status = transaction.getData().getStatus();
                if ("SUCCESS".equalsIgnoreCase(status)) {
                    var data = transaction.getData();
                    if (!transactionRef.equals(data.getReference())
                            || data.getAmount() != Math.addExact(paymentLog.getAmount(), paymentLog.getSurcharge())
                            || paymentLog.getCurrency() == null
                            || !paymentLog.getCurrency().name().equalsIgnoreCase(data.getCurrency())) {
                        throw new PaymentFailedException("Payment details do not match the requested subscription!");
                    }
                    paymentLog.setPaymentStatus(PaymentStatus.SUCCESSFUL);
                    paymentLog.setProviderStatusResponse(OBJECT_MAPPER.writeValueAsString(transaction));
                    paymentLogs.save(paymentLog);
                    // An upgrade takes effect immediately: the replaced term is closed in
                    // the same transaction that opens the new one, so the user is never
                    // left holding two active subscriptions or none.
                    closeUpgradedTerm(paymentLog);
                    // Save user subscription information in UserSubscriptions repository
                    var userSub = userSubscriptions.save(createUserSubscription(paymentLog, cycleMapping));
                    return SubscriptionResponse.builder().status(status).subscription(userSub).build();
                } else if ("FAILED".equalsIgnoreCase(status)) {
                    paymentLog.setPaymentStatus(PaymentStatus.FAILED);
                    paymentLog.setProviderStatusResponse(OBJECT_MAPPER.writeValueAsString(transaction));
                    paymentLogs.save(paymentLog);
                    throw new PaymentFailedException("Payment failed for transaction reference: " + transactionRef);
                } else {
                    throw new PaymentFailedException("Payment status is pending for transaction reference: " + transactionRef + ". Status: " + status);
                    }
            } else {
                throw new PaymentFailedException("Payment status could not be determined! Kindly contact the Administrator for assistance with the transaction reference: " + transactionRef);
            }
    }

    private UserSubscription createUserSubscription(PaymentLog paymentLog, SubscriptionCycleMapping cycleMapping) {
        UserSubscription userSubscription = new UserSubscription();
        userSubscription.setUserId(paymentLog.getUserId());  // Assuming userId is stored as a String in PaymentLog
        userSubscription.setSubscriptionId(paymentLog.getSubscriptionId());
        userSubscription.setSubscriptionCycleId(paymentLog.getSubscriptionCycleId());
        userSubscription.setActive(true);
        userSubscription.setStatus(SubscriptionStatus.ACTIVE);

        // Set subscription start and end dates based on the cycle
        Instant startDate = Instant.now();
        Instant endDate = termEnd(startDate, cycleMapping.getSubscriptionCycle());

        userSubscription.setSubscriptionStartDate(startDate);
        userSubscription.setSubscriptionEndDate(endDate);
        userSubscription.setAccessEndsAt(endDate);

        // A term is opened with the full allowance of the plan that was bought. On an
        // upgrade this is what "topped up to the higher plan's allowance" means: the
        // unused remainder of the old plan is paid back as price credit, not carried
        // over as extra units on top of the new cap.
        userSubscription.setSearchAllowance(cycleMapping.getSearchAllowance());
        userSubscription.setReportAllowance(cycleMapping.getReportAllowance());
        userSubscription.setSearchesUsed(0);
        userSubscription.setReportsUsed(0);

        userSubscription.setTransactionRef(paymentLog.getTransactionRef() == null
                ? null : paymentLog.getTransactionRef().toString());
        userSubscription.setAmountPaid(Math.addExact(paymentLog.getAmount(), paymentLog.getSurcharge()));
        userSubscription.setPlanAmountPaid(paymentLog.getAmount());
        userSubscription.setUpgradeCreditApplied(paymentLog.getUpgradeCredit());
        userSubscription.setUpgradedFromSubscriptionId(paymentLog.getUpgradeFromUserSubscriptionId());
        return userSubscription;
    }

    /** End of a paid term that starts at {@code startDate}. */
    static Instant termEnd(Instant startDate, SubscriptionCycle cycle) {
        return switch (cycle) {
            case WEEKLY -> startDate.plus(7, ChronoUnit.DAYS);
            case MONTHLY -> startDate.plus(30, ChronoUnit.DAYS);
            case QUARTERLY -> startDate.plus(90, ChronoUnit.DAYS);
            case HALF_YEARLY -> startDate.plus(182, ChronoUnit.DAYS);
            case YEARLY -> startDate.plus(365, ChronoUnit.DAYS);
            case ONE_TIME -> startDate;
            default -> throw new IllegalArgumentException("Invalid subscription cycle");
        };
    }

    public Page<UserSubscription> userSubscriptions(long id, Pageable pageable){
        return userSubscriptions.findByUserId(id, pageable);
    }

    public UserSubscription userActiveSubscription(long id) {
        return userSubscriptions.findByUserIdAndActive(id, true).orElseThrow(() -> new ApplicationException("No active subscriptions for this user id "+ id, "42", HttpStatus.NOT_FOUND.value()));
    }


    /**
     * Closes the term an upgrade replaces. Called inside the finalisation transaction so a
     * user is never briefly holding two active subscriptions, or none.
     */
    private void closeUpgradedTerm(PaymentLog paymentLog) {
        Long replacedId = paymentLog.getUpgradeFromUserSubscriptionId();
        if (replacedId == null) {
            return;
        }
        userSubscriptions.findById(replacedId).ifPresent(replaced -> {
            replaced.setActive(false);
            replaced.setStatus(SubscriptionStatus.UPGRADED);
            replaced.setAccessEndsAt(Instant.now());
            userSubscriptions.save(replaced);
        });
    }

    /**
     * Prices an upgrade without charging for it, so the customer sees the credit before
     * committing. Rejects anything that is not actually an upgrade.
     */
    public UpgradeQuote upgradeQuote(long userId, long subscriptionId, long subscriptionCycleId) {
        UserSubscription current = requireUpgradableSubscription(userId);
        SubscriptionCycleMapping targetCycle = requireTargetCycle(subscriptionId, subscriptionCycleId);
        SubscriptionCycleMapping currentCycle = subscriptionCycleMappings.findById(current.getSubscriptionCycleId())
                .orElseThrow(() -> new SubscriptionNotFoundException("The active plan's billing cycle no longer exists!"));
        requireHigherPlan(current, currentCycle, targetCycle);

        long credit = unusedAllowanceValue(current);
        long planPayable = Math.max(0, targetCycle.getAmount() - credit);
        return UpgradeQuote.builder()
                .currentSubscriptionId(current.getId())
                .currentPlanAmount(currentCycle.getAmount())
                .currentRemainingSearches(current.remainingSearches())
                .currentRemainingReports(current.remainingReports())
                .targetSubscriptionId(subscriptionId)
                .targetSubscriptionCycleId(subscriptionCycleId)
                .targetPlanAmount(targetCycle.getAmount())
                .targetSearchAllowance(targetCycle.getSearchAllowance())
                .targetReportAllowance(targetCycle.getReportAllowance())
                .creditApplied(Math.min(credit, targetCycle.getAmount()))
                .planAmountPayable(planPayable)
                .surcharge(SURCHARGE)
                .totalPayable(Math.addExact(planPayable, SURCHARGE))
                .build();
    }

    /**
     * Starts an upgrade. Board rule: the change takes effect immediately and the unused
     * remainder of the current plan's allowances is credited against the higher plan's
     * price, with the new term opening on the higher plan's full allowance.
     *
     * <p>Access is not moved here. It moves when the payment verifies, so a customer who
     * abandons checkout keeps the plan they already paid for.
     */
    @SneakyThrows
    @Transactional
    public SubscriptionResponse initiateUpgrade(UserSubscriptionRequest request) {
        var quote = upgradeQuote(request.getUserId(), request.getSubscriptionId(), request.getSubscriptionCycleId());
        Subscription target = subscriptions.findById(request.getSubscriptionId())
                .orElseThrow(() -> new SubscriptionNotFoundException("No Subscription with that id!"));
        SubscriptionCycleMapping targetCycle = subscriptionCycleMappings.findById(request.getSubscriptionCycleId())
                .orElseThrow(() -> new SubscriptionNotFoundException("No Subscription cycle mapping with that id!"));

        UUID transactionRef = UUID.randomUUID();
        var response = initiatePayment(transactionRef, request, quote.getTotalPayable());
        if (response == null || !response.isStatus() || response.getData() == null) {
            throw new PaymentFailedException("Payment Service could not be initiated! Kindly wait about 10 minutes before retrying!");
        }

        PaymentLog paymentLog = new PaymentLog();
        paymentLog.setTransactionRef(transactionRef);
        paymentLog.setAmount(quote.getPlanAmountPayable());
        paymentLog.setSurcharge(SURCHARGE);
        paymentLog.setUserEmail(request.getEmail());
        paymentLog.setUserId(request.getUserId());
        paymentLog.setSubscriptionId(request.getSubscriptionId());
        paymentLog.setSubscriptionCycleId(request.getSubscriptionCycleId());
        paymentLog.setUpgradeFromUserSubscriptionId(quote.getCurrentSubscriptionId());
        paymentLog.setUpgradeCredit(quote.getCreditApplied());
        paymentLog.setCurrency(CurrencyCode.NGN);
        paymentLog.setCountry(CountryCode.NG);
        paymentLog.setPaymentStatus(PaymentStatus.PENDING);
        paymentLog.setResponseCode("01");
        paymentLog.setResponseMessage(response.getMessage());
        paymentLog.setProviderInitializeResponse(OBJECT_MAPPER.writeValueAsString(response));
        paymentLog.setPaystackTransactionAccessCode(response.getData().getAccessCode());
        paymentLog.setPaystackCheckoutUrl(response.getData().getAuthorizationUrl());
        paymentLog.setPaystackTransactionRef(response.getData().getReference());
        paymentLog.setPaymentRef("UPG_%s_%s_%s".formatted(target.getSubscriptionType().getName(),
                targetCycle.getSubscriptionCycle(), Instant.now().toEpochMilli()));
        paymentLogs.save(paymentLog);

        return SubscriptionResponse.builder()
                .checkoutLink(response.getData().getAuthorizationUrl())
                .transactionRef(transactionRef.toString())
                .status(PaymentStatus.PAYMENT_INITIATED.name())
                .upgradeQuote(quote)
                .build();
    }

    private UserSubscription requireUpgradableSubscription(long userId) {
        UserSubscription current = userSubscriptions.findByUserIdAndActive(userId, true)
                .orElseThrow(() -> new PaymentFailedException(
                        "No active subscription to upgrade. Subscribe to a plan first!"));
        if (current.getStatus() == SubscriptionStatus.CANCELLED_AT_TERM_END) {
            throw new PaymentFailedException(
                    "This subscription is already cancelled and is serving out its term. Subscribe again instead of upgrading!");
        }
        return current;
    }

    private SubscriptionCycleMapping requireTargetCycle(long subscriptionId, long subscriptionCycleId) {
        if (!subscriptions.existsById(subscriptionId)) {
            throw new SubscriptionNotFoundException("No Subscription with that id!");
        }
        SubscriptionCycleMapping targetCycle = subscriptionCycleMappings.findById(subscriptionCycleId)
                .orElseThrow(() -> new SubscriptionNotFoundException("No Subscription cycle mapping with that id!"));
        if (targetCycle.getSubscriptionId() != subscriptionId) {
            throw new PaymentFailedException("The selected billing cycle does not belong to this subscription!");
        }
        return targetCycle;
    }

    private void requireHigherPlan(UserSubscription current, SubscriptionCycleMapping currentCycle,
                                   SubscriptionCycleMapping targetCycle) {
        if (currentCycle.getId() != null && currentCycle.getId().equals(targetCycle.getId())) {
            throw new PaymentFailedException("That is already the active plan!");
        }
        if (targetCycle.getAmount() <= currentCycle.getAmount()) {
            throw new PaymentFailedException("An upgrade must target a plan priced above the active one!");
        }
    }

    /**
     * Monetary value of what the customer has not yet used on the current term.
     *
     * <p>The Board's rule is stated in allowances, so the credit is the unused share of the
     * metered units, applied to the plan price actually paid. The provider surcharge is a
     * fee rather than plan value and is never credited. Plans carrying no metered allowance
     * have no unused-unit ratio to work from, so they fall back to the unused share of the
     * paid term.
     */
    static long unusedAllowanceValue(UserSubscription current) {
        long base = Math.max(0, current.getPlanAmountPaid());
        if (base == 0) {
            return 0;
        }
        long totalUnits = Math.addExact(current.getSearchAllowance(), current.getReportAllowance());
        if (totalUnits > 0) {
            long remainingUnits = Math.addExact(current.remainingSearches(), current.remainingReports());
            return Math.min(base, Math.floorDiv(Math.multiplyExact(base, Math.min(remainingUnits, totalUnits)), totalUnits));
        }
        Instant start = current.getSubscriptionStartDate();
        Instant end = current.getSubscriptionEndDate();
        if (start == null || end == null || !end.isAfter(start)) {
            return 0;
        }
        long termSeconds = Duration.between(start, end).getSeconds();
        long remainingSeconds = Math.max(0, Math.min(Duration.between(Instant.now(), end).getSeconds(), termSeconds));
        return Math.min(base, Math.floorDiv(Math.multiplyExact(base, remainingSeconds), termSeconds));
    }

    private InitializeTransactionResponse initiatePayment(UUID transactionRef, UserSubscriptionRequest request, SubscriptionCycleMapping subscription) {
        return initiatePayment(transactionRef, request, Math.addExact(subscription.getAmount(), SURCHARGE));
    }

    private InitializeTransactionResponse initiatePayment(UUID transactionRef, UserSubscriptionRequest request, long totalAmount) {
        var initiateTransaction = IntializeTransaction.builder()
                .amount(String.valueOf(totalAmount))
                .email(request.getEmail())
                .currency(request.getCurrency().name())
                .reference(transactionRef.toString())
                .channels(new String[]{"card", "bank", "ussd", "bank_transfer"})
                .build();
        return paystackClient.initializeTransaction(initiateTransaction);
    }

    public List<AvailableSubscription> getAvailableSubscriptions() {
        List<AvailableSubscription> availableSubscriptions = new ArrayList<>();

        var subscriptionsList = subscriptions.findAll();

        for(Subscription s : subscriptionsList) {
            var cycleMappings = subscriptionCycleMappings.findBySubscriptionId(s.getId());
            List<SubscriptionCycleMap> cycles = new ArrayList<>();
            for(SubscriptionCycleMapping m: cycleMappings) {
                SubscriptionCycleMap map = SubscriptionCycleMap.builder()
                        .cycleId(m.getId())
                        .subscriptionCycle(m.getSubscriptionCycle())
                        .amount(m.getAmount())
                        .build();
                cycles.add(map);
            }
                availableSubscriptions.add(AvailableSubscription.builder()
                        .id(s.getId())
                        .name(s.getName())
                        .description(s.getDescription())
                        .subscriptionType(s.getSubscriptionType().getName())
                        .subscriptionCycles(cycles)
                        .build());
            }

        return availableSubscriptions;
    }

    public List<Subscription> getAllSubscriptions() {
        return subscriptions.findAll();
    }

    public Subscription getSubscriptionById(Long id) {
        return subscriptions.findById(id).orElseThrow(() -> new RuntimeException("Subscription not found"));
    }

    @Transactional
    public Subscription createSubscription(CreateSubscriptionRequest subscriptionDTO) {
        SubscriptionType subscriptionType = subscriptionTypes.findByName(subscriptionDTO.getSubscriptionTypeName())
                .orElseThrow(() -> new RuntimeException("Subscription type not found: " + subscriptionDTO.getSubscriptionTypeName()));

        if (subscriptions.existsByNameAndSubscriptionType(subscriptionDTO.getName(), subscriptionType)) {
            throw new RuntimeException("Subscription with this type and cycle already exists");
        }

        Subscription subscription = new Subscription();
        subscription.setName(subscriptionDTO.getName());
        subscription.setDescription(subscriptionDTO.getDescription());
        subscription.setSubscriptionType(subscriptionType);
        var savedSubscription = subscriptions.save(subscription);

        if (!subscriptionCycleMappings.existsBySubscriptionIdAndSubscriptionCycle(savedSubscription.getId(), subscriptionDTO.getSubscriptionCycle())) {
            SubscriptionCycleMapping subscriptionCycleMapping = new SubscriptionCycleMapping();
            subscriptionCycleMapping.setSubscriptionId(savedSubscription.getId());
            subscriptionCycleMapping.setSubscriptionCycle(subscriptionDTO.getSubscriptionCycle());
            subscriptionCycleMapping.setAmount(subscriptionDTO.getAmount());
            subscriptionCycleMappings.save(subscriptionCycleMapping);
            log.info("Created Subscription Cycle Mappings: {} {}", savedSubscription.getId(), subscriptionDTO.getSubscriptionCycle());
        } else {
            throw new SubscriptionAlreadyExistsException("Subscription Cycle Mappings already exists");
        }

        return savedSubscription;
    }

    @Transactional
    public Subscription updateSubscription(Long id, CreateSubscriptionRequest subscriptionDTO) {
        SubscriptionType subscriptionType = subscriptionTypes.findByName(subscriptionDTO.getSubscriptionTypeName())
                .orElseThrow(() -> new RuntimeException("Subscription type not found: " + subscriptionDTO.getSubscriptionTypeName()));

        Subscription subscription = getSubscriptionById(id);
        subscription.setName(subscriptionDTO.getName());
        subscription.setDescription(subscriptionDTO.getDescription());
        subscription.setSubscriptionType(subscriptionType);

        var mappings = subscriptionCycleMappings.findBySubscriptionId(id);
        var mapping = subscriptionDTO.getCycleId() == null
                ? mappings.stream().filter(cycle -> cycle.getSubscriptionCycle() == subscriptionDTO.getSubscriptionCycle())
                    .findFirst().orElseThrow(() -> new IllegalArgumentException("Select an existing billing cycle to edit"))
                : mappings.stream().filter(cycle -> cycle.getId().equals(subscriptionDTO.getCycleId()))
                    .findFirst().orElseThrow(() -> new IllegalArgumentException("Billing cycle does not belong to this plan"));
        if (mappings.stream().anyMatch(cycle -> !cycle.getId().equals(mapping.getId())
                && cycle.getSubscriptionCycle() == subscriptionDTO.getSubscriptionCycle())) {
            throw new IllegalArgumentException("This plan already has that billing cycle");
        }
        mapping.setSubscriptionCycle(subscriptionDTO.getSubscriptionCycle());
        mapping.setAmount(subscriptionDTO.getAmount());
        subscriptionCycleMappings.save(mapping);
        return subscriptions.save(subscription);
    }

    @Transactional
    public void deleteSubscription(Long id) {
        subscriptions.deleteById(id);
    }
}
