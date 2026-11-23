package org.pario.npv.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.pario.npv.client.notification.NotificationClient;
import org.pario.npv.client.notification.NotificationRequest;
import org.pario.npv.model.enums.ApprovalStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/*
 * Created by Temire - 07/08/2024 (09:34)
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {
    private final NotificationClient client;


    @Value("${email.templates.approved.subject}")
    private String approvedSubject;
    @Value("${email.templates.approved.body}")
    private String approvedBody;
    @Value("${email.templates.resubmission.subject}")
    private String resubmissonSubject;
    @Value("${email.templates.resubmission.body}")
    private String resubmissionBody;
    @Value("${email.templates.rejection.subject}")
    private String rejectionSubject;
    @Value("${email.templates.rejection.body}")
    private String rejectionBody;

    
    public void notifyUser(ApprovalStatus status, String propertyName, String userEmail, String reason){
        if (ApprovalStatus.APPROVED.equals(status)) {
            approval(propertyName, userEmail);
        }
        if (ApprovalStatus.RESUBMISSION_REQUESTED.equals(status)) {
            resubmission(propertyName, reason, userEmail);
        }
        if (ApprovalStatus.REJECTED.equals(status)) {
            rejection(propertyName, reason, userEmail);
        }
    }
    
    private void approval(String propertyName, String userEmail){
        var email = NotificationRequest.builder()
                .recipientEmail(userEmail)
                .emailSubject(approvedSubject)
                .emailMessage(approvedBody.formatted(propertyName))
                .build();
        client.send(email);
    }

    private void resubmission(String propertyName, String reason, String userEmail){
        var email = NotificationRequest.builder()
                .recipientEmail(userEmail)
                .emailSubject(resubmissonSubject)
                .emailMessage(resubmissionBody.formatted(propertyName, reason))
                .build();
        client.send(email);
    }

    private void rejection(String propertyName, String reason, String userEmail){
        var email = NotificationRequest.builder()
                .recipientEmail(userEmail)
                .emailSubject(rejectionSubject)
                .emailMessage(rejectionBody.formatted(propertyName, reason))
                .build();
        client.send(email);
    }


}
