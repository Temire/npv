package org.pario.npv.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.pario.npv.api.request.ApprovalRequest;
import org.pario.npv.model.Certificate;
import org.pario.npv.model.PropertyAsset;
import org.pario.npv.model.enums.ApprovalStatus;
import org.pario.npv.repo.Certificates;
import org.pario.npv.repo.CoordinatesRepo;
import org.pario.npv.repo.Documents;
import org.pario.npv.repo.GeomData;
import org.pario.npv.repo.PropertyAssets;
import org.pario.npv.service.CoordinatesService;
import org.pario.npv.client.user.UserServiceClient;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PropertyApprovalIdempotencyTest {
    @Mock private PropertyAssets propertyAssets;
    @Mock private Documents documents;
    @Mock private Certificates certificates;
    @Mock private CoordinatesRepo coordinatesRepo;
    @Mock private GeomData geomData;
    @Mock private CoordinatesService coordinatesService;
    @Mock private UserServiceClient userServiceClient;
    @Mock private NotificationService notificationService;

    @Mock private org.pario.npv.repo.PropertyReviewEvents propertyReviewEvents;

    // Real rather than mocked: which stamp key a new certificate records is behaviour,
    // and a mock would quietly record null. Defaults to the legacy id, v1.
    @org.mockito.Spy private CertificateStampKeys stampKeys = new CertificateStampKeys();

    @Test
    void approvalForwardsReviewerTokenAndPersistsDecision() {
        PropertyAsset asset = new PropertyAsset();
        asset.setId(42L);
        asset.setUserId(7L);
        asset.setApprovalStatus(ApprovalStatus.PENDING);
        asset.setPropertyAddress("Test address");
        when(propertyAssets.findForUpdateById(42L)).thenReturn(Optional.of(asset));
        when(userServiceClient.getUser(7L, "Bearer reviewer")).thenReturn(
                org.pario.npv.client.user.User.builder().id(7L).email("owner@example.com").build());
        var response = propertyService.approvePropertyAsset(
                new ApprovalRequest(ApprovalStatus.APPROVED, 42L, null, null), "Bearer reviewer");
        assertTrue(response.getStatusCode().is2xxSuccessful());
        org.junit.jupiter.api.Assertions.assertEquals(ApprovalStatus.APPROVED, asset.getApprovalStatus());
        verify(userServiceClient).getUser(7L, "Bearer reviewer");
        var issued = org.mockito.ArgumentCaptor.forClass(Certificate.class);
        verify(certificates).saveAndFlush(issued.capture());
        // The stamp key id must be recorded at issue time. Without it, replacing the key
        // for new certificates would invalidate the stamp on this one, and it may already
        // have been printed and handed over by then.
        org.junit.jupiter.api.Assertions.assertEquals("v1", issued.getValue().getStampKeyId());
        verify(propertyAssets).saveAndFlush(asset);
        verify(propertyReviewEvents).save(org.mockito.ArgumentMatchers.any());
        verify(notificationService).notifyUser(ApprovalStatus.APPROVED, "Test address", "owner@example.com", "");
    }
    @InjectMocks private PropertyService propertyService;

    @Test
    void repeatedApprovalDoesNotCreateAnotherCertificateOrSendAnotherNotification() {
        long propertyId = 42L;
        PropertyAsset asset = new PropertyAsset();
        asset.setId(propertyId);
        asset.setApprovalStatus(ApprovalStatus.APPROVED);
        when(propertyAssets.findForUpdateById(propertyId)).thenReturn(Optional.of(asset));
        when(certificates.findByPropertyId(propertyId)).thenReturn(Optional.of(new Certificate()));

        var response = propertyService.approvePropertyAsset(
                new ApprovalRequest(ApprovalStatus.APPROVED, propertyId, null, null), "Bearer reviewer");

        assertTrue(response.getStatusCode().is2xxSuccessful());
        verify(propertyAssets).findForUpdateById(propertyId);
        verify(certificates, never()).saveAndFlush(org.mockito.ArgumentMatchers.any());
        verify(propertyAssets, never()).saveAndFlush(org.mockito.ArgumentMatchers.any());
        verify(userServiceClient, never()).getUser(org.mockito.ArgumentMatchers.anyLong(), org.mockito.ArgumentMatchers.anyString());
        verify(notificationService, never()).notifyUser(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }
}
