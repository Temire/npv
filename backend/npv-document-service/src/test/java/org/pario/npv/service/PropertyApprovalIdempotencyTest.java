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
                new ApprovalRequest(ApprovalStatus.APPROVED, propertyId, null, null));

        assertTrue(response.getStatusCode().is2xxSuccessful());
        verify(propertyAssets).findForUpdateById(propertyId);
        verify(certificates, never()).saveAndFlush(org.mockito.ArgumentMatchers.any());
        verify(propertyAssets, never()).saveAndFlush(org.mockito.ArgumentMatchers.any());
        verify(userServiceClient, never()).getUser(org.mockito.ArgumentMatchers.anyLong());
        verify(notificationService, never()).notifyUser(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }
}
