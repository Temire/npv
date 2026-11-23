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
import org.pario.npv.exception.ApplicationException;
import org.pario.npv.exception.PaymentFailedException;
import org.pario.npv.exception.SubscriptionAlreadyExistsException;
import org.pario.npv.exception.SubscriptionNotFoundException;
import org.pario.npv.model.Subscription;
import org.pario.npv.model.SubscriptionCycleMapping;
import org.pario.npv.model.SubscriptionType;
import org.pario.npv.model.UserSubscription;
import org.pario.npv.model.enums.SubscriptionCycle;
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
        if(subscriptionCycleMappings.existsById(request.getSubscriptionCycleId())){
            throw new PaymentFailedException("No Subscription cycle mapping with that id!");
        }
        if(userSubscriptions.existsByUserIdAndActive(request.getUserId(), true)){
            throw new PaymentFailedException("User has an active subscription already!");
        }
        Subscription subscription = subscriptions.findById(request.getSubscriptionId()).orElseThrow(() -> new SubscriptionNotFoundException("No Subscription with that id!"));
        SubscriptionCycleMapping cycleMapping = subscriptionCycleMappings.findById(request.getSubscriptionCycleId()).orElseThrow(() -> new SubscriptionNotFoundException("No Subscription cycle mapping with that id!"));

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
            paymentLog.setSurcharge(100);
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
                    .status(PaymentStatus.PAYMENT_INITIATED.name())
                    .build();
        }
        else{
            throw new PaymentFailedException("Payment Service could not be initiated! Kindly wait about 10 minutes before retrying!");
        }
    }


    @SneakyThrows
    public SubscriptionResponse finalizeSubscriptionPayment(String transactionRef, String authenticatedEmail) {
        PaymentLog paymentLog = paymentLogs.findByTransactionRef(UUID.fromString(transactionRef)).orElseThrow(() -> new ApplicationException("Invalid transaction reference!"));
        if (paymentLog.getUserEmail() == null || !paymentLog.getUserEmail().equalsIgnoreCase(authenticatedEmail)) {
            throw new ApplicationException("Transaction does not belong to the authenticated user!", "43", HttpStatus.FORBIDDEN.value());
        }
        SubscriptionCycleMapping cycleMapping = subscriptionCycleMappings.findById(paymentLog.getSubscriptionCycleId()).orElseThrow(() -> new SubscriptionNotFoundException("No Subscription with that id!"));;

            var transaction = paystackClient.verify(transactionRef);

            if (transaction.isStatus()) {
                String status = transaction.getData().getStatus();
                if ("SUCCESS".equalsIgnoreCase(status)) {
                    paymentLog.setPaymentStatus(PaymentStatus.SUCCESSFUL);
                    paymentLog.setProviderStatusResponse(OBJECT_MAPPER.writeValueAsString(transaction));
                    paymentLogs.save(paymentLog);
                    // Save user subscription information in UserSubscriptions repository
                    var userSub = userSubscriptions.save(createUserSubscription(paymentLog, cycleMapping.getSubscriptionCycle()));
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

    private UserSubscription createUserSubscription(PaymentLog paymentLog, SubscriptionCycle cycle) {
        UserSubscription userSubscription = new UserSubscription();
        userSubscription.setUserId(paymentLog.getUserId());  // Assuming userId is stored as a String in PaymentLog
        userSubscription.setSubscriptionId(paymentLog.getSubscriptionId());
        userSubscription.setSubscriptionCycleId(paymentLog.getSubscriptionCycleId());
        userSubscription.setActive(true);

        // Set subscription start and end dates based on the cycle
        Instant startDate = Instant.now();
        Instant endDate = switch (cycle) {
            case MONTHLY -> startDate.plus(30, ChronoUnit.DAYS);
            case QUARTERLY -> startDate.plus(90, ChronoUnit.DAYS);
            case YEARLY -> startDate.plus(365, ChronoUnit.DAYS);
            case ONE_TIME -> Instant.now();
            default -> throw new IllegalArgumentException("Invalid subscription cycle");
        };

        userSubscription.setSubscriptionStartDate(startDate);
        userSubscription.setSubscriptionEndDate(endDate);
        return userSubscription;
    }

    public Page<UserSubscription> userSubscriptions(long id, Pageable pageable){
        return userSubscriptions.findByUserId(id, pageable);
    }

    public UserSubscription userActiveSubscription(long id) {
        return userSubscriptions.findByUserIdAndActive(id, true).orElseThrow(() -> new ApplicationException("No active subscriptions for this user id "+ id, "42", HttpStatus.NOT_FOUND.value()));
    }


    private InitializeTransactionResponse initiatePayment(UUID transactionRef, UserSubscriptionRequest request, SubscriptionCycleMapping subscription) {
        long totalAmount = subscription.getAmount() + 100;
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

        return subscriptions.save(subscription);
    }

    @Transactional
    public void deleteSubscription(Long id) {
        subscriptions.deleteById(id);
    }
}
