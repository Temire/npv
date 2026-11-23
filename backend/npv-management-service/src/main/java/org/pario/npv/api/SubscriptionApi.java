package org.pario.npv.api;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.pario.npv.api.request.CreateSubscriptionRequest;
import org.pario.npv.api.request.UserSubscriptionRequest;
import org.pario.npv.api.response.AvailableSubscription;
import org.pario.npv.api.response.SubscriptionResponse;
import org.pario.npv.model.Subscription;
import org.pario.npv.model.UserSubscription;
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

    @PostMapping("/user/upgrade")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<SubscriptionResponse> upgrade(@RequestBody UserSubscriptionRequest request,
            @RequestHeader(value = "Authorization", required = false) String authorization,
            Authentication authentication) {
        requireSubscriptionRequestOwnerOrAdmin(request, authorization, authentication);
        return new ResponseEntity<>(service.subscribe(request), HttpStatus.CREATED);
    }

    @GetMapping("/user/available")
    public ResponseEntity<List<AvailableSubscription>> getAvailableSubscriptions() {
        return ResponseEntity.ok(service.getAvailableSubscriptions());
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<List<Subscription>> getAllSubscriptions() {
        return ResponseEntity.ok(service.getAllSubscriptions());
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

