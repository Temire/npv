package org.pario.npv.api;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.pario.npv.api.request.AdminRefundRequest;
import org.pario.npv.api.request.CancelSubscriptionRequest;
import org.pario.npv.api.request.CreateSubscriptionRequest;
import org.pario.npv.api.request.RefundDecisionRequest;
import org.pario.npv.api.request.UserSubscriptionRequest;
import org.pario.npv.api.response.AvailableSubscription;
import org.pario.npv.api.response.CancellationResponse;
import org.pario.npv.api.response.EntitlementView;
import org.pario.npv.api.response.RefundView;
import org.pario.npv.api.response.SubscriptionResponse;
import org.pario.npv.api.response.UpgradeQuote;
import org.pario.npv.model.Subscription;
import org.pario.npv.model.UserSubscription;
import org.pario.npv.service.EntitlementService;
import org.pario.npv.service.SubscriptionCancellationService;
import org.pario.npv.service.SubscriptionService;
import org.pario.npv.service.SearchPaymentService;
import org.pario.npv.config.security.JwtService;
import org.pario.npv.client.user.UserServiceClient;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;

import java.util.List;
import java.util.Map;
import org.springframework.web.server.ResponseStatusException;

/*
 * Created by Temire - 14/05/2024 (13:39)
 */
@RestController
@RequestMapping("/api/v1/subscription")
@RequiredArgsConstructor
public class SubscriptionApi {

    private final SubscriptionService service;
    private final SearchPaymentService searchPaymentService;
    private final SubscriptionCancellationService cancellationService;
    private final EntitlementService entitlementService;
    private final JwtService jwtService;
    private final UserServiceClient userServiceClient;

    @PostMapping("/user/search-payment")
    public ResponseEntity<org.pario.npv.api.response.SearchPaymentResponse> initializeSearchPayment(
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        return ResponseEntity.status(HttpStatus.CREATED).body(searchPaymentService.initialize(authenticatedEmail(authorization)));
    }

    @PostMapping("/user/search-payment/{reference}/verify")
    public ResponseEntity<org.pario.npv.api.response.SearchPaymentResponse> verifySearchPayment(
            @PathVariable String reference,
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        return ResponseEntity.ok(searchPaymentService.verify(reference, authenticatedEmail(authorization)));
    }

    private String authenticatedEmail(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer "))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Bearer token required");
        String token = authorization.substring(7);
        if (!jwtService.isTokenValid(token)) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid token");
        return jwtService.extractUsername(token);
    }

    @PostMapping("/user/pay")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<SubscriptionResponse> pay(@RequestBody UserSubscriptionRequest request,
            @RequestHeader(value = "Authorization", required = false) String authorization,
            Authentication authentication) {
        requireSubscriptionRequestOwnerOrAdmin(request, authorization, authentication);
        return new ResponseEntity<>(service.subscribe(request), HttpStatus.CREATED);
    }

    @PostMapping("/user/finalize/{transactionRef}")
    public ResponseEntity<SubscriptionResponse> finalizeSubscriptionPayment(
            @PathVariable String transactionRef,
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        return new ResponseEntity<>(service.finalizeSubscriptionPayment(transactionRef, authenticatedEmail(authorization)), HttpStatus.OK);
    }

    @PostMapping("/user/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Page<UserSubscription>> userSubscriptions(@PathVariable long id, @RequestParam(defaultValue = "0") int pageSize, @RequestParam(defaultValue = "20") int pageNumber,
            @RequestHeader(value = "Authorization", required = false) String authorization, Authentication authentication) {
        requireSubscriptionOwnerOrAdmin(id, authorization, authentication);
        Page<UserSubscription> subscription = service.userSubscriptions(id, PageRequest.of(pageNumber, pageSize));
        return new ResponseEntity<>(subscription, HttpStatus.CREATED);
    }

    @PostMapping("/user/active/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<UserSubscription> userActiveSubscription(@PathVariable long id,
            @RequestHeader(value = "Authorization", required = false) String authorization, Authentication authentication) {
        requireSubscriptionOwnerOrAdmin(id, authorization, authentication);
        UserSubscription subscription = service.userActiveSubscription(id);
        return new ResponseEntity<>(subscription, HttpStatus.CREATED);
    }

    private void requireSubscriptionOwnerOrAdmin(long requestedUserId, String authorization, Authentication authentication) {
        if (authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN")
                        || authority.getAuthority().equals("ROLE_SUPER_ADMIN"))) {
            return;
        }
        String email = authentication == null ? null : authentication.getName();
        if (email == null || email.isBlank() || authorization == null || !authorization.startsWith("Bearer ")) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Bearer token required");
        }
        var user = userServiceClient.getUserByEmail(email, authorization);
        if (user == null || user.id() == null || user.id() != requestedUserId) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Subscription owner not found");
        }
    }

    private void requireSubscriptionRequestOwnerOrAdmin(UserSubscriptionRequest request, String authorization,
            Authentication authentication) {
        requireSubscriptionOwnerOrAdmin(request.getUserId(), authorization, authentication);
        if (authentication == null || authentication.getAuthorities().stream()
                .noneMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN")
                        || authority.getAuthority().equals("ROLE_SUPER_ADMIN"))) {
            if (request.getEmail() == null || !request.getEmail().equalsIgnoreCase(authentication.getName())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Subscription email must match the authenticated user");
            }
        }
    }

    /**
     * Prices an upgrade before the customer commits, so the credit for their unused
     * allowance is visible on the plan screen rather than only on the receipt.
     */
    @GetMapping("/user/{userId}/upgrade-quote")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<UpgradeQuote> upgradeQuote(@PathVariable long userId,
            @RequestParam long subscriptionId, @RequestParam long subscriptionCycleId,
            @RequestHeader(value = "Authorization", required = false) String authorization,
            Authentication authentication) {
        requireSubscriptionOwnerOrAdmin(userId, authorization, authentication);
        return ResponseEntity.ok(service.upgradeQuote(userId, subscriptionId, subscriptionCycleId));
    }

    /**
     * Upgrades to a higher plan. Takes effect as soon as the payment verifies, with the
     * unused remainder of the current plan credited against the new plan's price.
     */
    @PostMapping("/user/upgrade")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<SubscriptionResponse> upgrade(@RequestBody UserSubscriptionRequest request,
            @RequestHeader(value = "Authorization", required = false) String authorization,
            Authentication authentication) {
        requireSubscriptionRequestOwnerOrAdmin(request, authorization, authentication);
        return new ResponseEntity<>(service.initiateUpgrade(request), HttpStatus.CREATED);
    }

    /** Cancels the customer's active plan under the Board's cancellation and refund rules. */
    @PostMapping("/user/cancel")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<CancellationResponse> cancel(@Valid @RequestBody CancelSubscriptionRequest request,
            @RequestHeader(value = "Authorization", required = false) String authorization,
            Authentication authentication) {
        requireSubscriptionOwnerOrAdmin(request.getUserId(), authorization, authentication);
        return ResponseEntity.ok(cancellationService.cancel(request.getUserId(), request.getReason()));
    }

    /** What the customer may do right now, and how much of their allowance is left. */
    @GetMapping("/user/{userId}/entitlement")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<EntitlementView> entitlement(@PathVariable long userId,
            @RequestHeader(value = "Authorization", required = false) String authorization,
            Authentication authentication) {
        requireSubscriptionOwnerOrAdmin(userId, authorization, authentication);
        return ResponseEntity.ok(entitlementService.entitlement(userId, authenticatedEmail(authorization)));
    }

    /** Spends one covered search. */
    @PostMapping("/user/{userId}/entitlement/search")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<EntitlementView> consumeSearch(@PathVariable long userId,
            @RequestParam(required = false) String operationKey,
            @RequestHeader(value = "Authorization", required = false) String authorization,
            Authentication authentication) {
        requireSubscriptionOwnerOrAdmin(userId, authorization, authentication);
        return ResponseEntity.ok(
                entitlementService.consumeSearch(userId, authenticatedEmail(authorization), operationKey));
    }

    /** Spends one covered report download. */
    @PostMapping("/user/{userId}/entitlement/report")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<EntitlementView> consumeReport(@PathVariable long userId,
            @RequestParam(required = false) String operationKey,
            @RequestHeader(value = "Authorization", required = false) String authorization,
            Authentication authentication) {
        requireSubscriptionOwnerOrAdmin(userId, authorization, authentication);
        return ResponseEntity.ok(
                entitlementService.consumeReportDownload(userId, authenticatedEmail(authorization), operationKey));
    }

    // --------------------------------------------- caller-identified entitlement operations

    /*
     * The search service holds the customer's bearer token but not their numeric id, so these
     * three resolve the owner from the token itself. There is no user id in the path to get
     * wrong, which is what keeps one customer's paid search from being spent by another.
     */

    /** The authenticated customer's own entitlement. */
    @GetMapping("/user/me/entitlement")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<EntitlementView> myEntitlement(
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        String email = authenticatedEmail(authorization);
        return ResponseEntity.ok(entitlementService.entitlement(resolveUserId(email, authorization), email));
    }

    /**
     * Spends one covered search for the authenticated customer. {@code operationKey} makes the
     * spend idempotent, so a retried or duplicated request costs one search, not two.
     */
    @PostMapping("/user/me/entitlement/search")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<EntitlementView> consumeMySearch(
            @RequestParam(required = false) String operationKey,
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        String email = authenticatedEmail(authorization);
        return ResponseEntity.ok(entitlementService.consumeSearch(
                resolveUserId(email, authorization), email, operationKey));
    }

    /** Spends one covered report download for the authenticated customer. */
    @PostMapping("/user/me/entitlement/report")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<EntitlementView> consumeMyReport(
            @RequestParam(required = false) String operationKey,
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        String email = authenticatedEmail(authorization);
        return ResponseEntity.ok(entitlementService.consumeReportDownload(
                resolveUserId(email, authorization), email, operationKey));
    }

    private long resolveUserId(String email, String authorization) {
        var user = userServiceClient.getUserByEmail(email, authorization);
        if (user == null || user.id() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Authenticated customer not found");
        }
        return user.id();
    }

    /** The customer's own refund history. */
    @GetMapping("/user/{userId}/refunds")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<RefundView>> customerRefunds(@PathVariable long userId,
            @RequestHeader(value = "Authorization", required = false) String authorization,
            Authentication authentication) {
        requireSubscriptionOwnerOrAdmin(userId, authorization, authentication);
        return ResponseEntity.ok(cancellationService.customerRefunds(userId));
    }

    // ------------------------------------------------------------------ administration

    /**
     * Pending refundable cancellations: the queue an administrator works from, because the
     * money movement at the provider may still need manual steps.
     */
    @GetMapping("/admin/refunds/pending")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<Page<RefundView>> pendingRefunds(
            @RequestParam(defaultValue = "0") int pageNumber,
            @RequestParam(defaultValue = "20") int pageSize) {
        return ResponseEntity.ok(cancellationService.pendingRefunds(PageRequest.of(pageNumber, Math.max(1, pageSize))));
    }

    /** Count of pending refundable cancellations, for the admin navigation badge. */
    @GetMapping("/admin/refunds/pending/count")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<Map<String, Long>> pendingRefundCount() {
        return ResponseEntity.ok(Map.of("pending", cancellationService.pendingRefundCount()));
    }

    /** Every refund an administrator has seen, newest first. */
    @GetMapping("/admin/refunds")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<Page<RefundView>> refundHistory(
            @RequestParam(defaultValue = "0") int pageNumber,
            @RequestParam(defaultValue = "20") int pageSize) {
        return ResponseEntity.ok(cancellationService.refundHistory(PageRequest.of(pageNumber, Math.max(1, pageSize))));
    }

    @GetMapping("/admin/refunds/{refundId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<RefundView> refund(@PathVariable long refundId) {
        return ResponseEntity.ok(cancellationService.refund(refundId));
    }

    /** Sends a reviewed refund to the payment provider. */
    @PostMapping("/admin/refunds/{refundId}/process")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<RefundView> processRefund(@PathVariable long refundId,
            @RequestBody(required = false) RefundDecisionRequest decision,
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        return ResponseEntity.ok(cancellationService.processRefund(refundId, authenticatedEmail(authorization),
                decision == null ? null : decision.getNote()));
    }

    /** Declines a refund, recording who decided and why. */
    @PostMapping("/admin/refunds/{refundId}/reject")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<RefundView> rejectRefund(@PathVariable long refundId,
            @RequestBody(required = false) RefundDecisionRequest decision,
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        return ResponseEntity.ok(cancellationService.rejectRefund(refundId, authenticatedEmail(authorization),
                decision == null ? null : decision.getNote()));
    }

    /** Re-reads a queued refund's outcome from the payment provider. */
    @PostMapping("/admin/refunds/{refundId}/sync")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<RefundView> syncRefund(@PathVariable long refundId) {
        return ResponseEntity.ok(cancellationService.syncRefund(refundId));
    }

    /**
     * Raises a refund against any customer's plan for a special case approved through a
     * manual offline channel. It joins the pending queue so it reaches the provider
     * through the same audited processing step.
     */
    @PostMapping("/admin/refunds")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<RefundView> raiseRefund(@Valid @RequestBody AdminRefundRequest request,
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        return new ResponseEntity<>(
                cancellationService.raiseSpecialCaseRefund(request, authenticatedEmail(authorization)),
                HttpStatus.CREATED);
    }

    @GetMapping("/user/available")
    public ResponseEntity<List<AvailableSubscription>> getAvailableSubscriptions() {
        return ResponseEntity.ok(service.getAvailableSubscriptions());
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<List<AvailableSubscription>> getAllSubscriptions() {
        return ResponseEntity.ok(service.getAvailableSubscriptions());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<Subscription> getSubscriptionById(@PathVariable Long id) {
        return ResponseEntity.ok(service.getSubscriptionById(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<Subscription> createSubscription(@Valid @RequestBody CreateSubscriptionRequest subscriptionDTO) {
        Subscription createdSubscription = service.createSubscription(subscriptionDTO);
        return new ResponseEntity<>(createdSubscription, HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<Subscription> updateSubscription(@PathVariable Long id, @Valid @RequestBody CreateSubscriptionRequest subscriptionDTO) {
        Subscription updatedSubscription = service.updateSubscription(id, subscriptionDTO);
        return ResponseEntity.ok(updatedSubscription);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<Void> deleteSubscription(@PathVariable Long id) {
        service.deleteSubscription(id);
        return ResponseEntity.noContent().build();
    }

}

