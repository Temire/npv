package org.pario.npv.api;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.pario.npv.api.request.NotificationRequest;
import org.pario.npv.service.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
public class Api {

    private final NotificationService notificationService;

    @PostMapping("/send")
    public ResponseEntity<String> sendNotification(
            @Valid @RequestBody NotificationRequest request) {

        notificationService.process(request);
        return ResponseEntity.ok("Notification processed successfully");
    }
}
