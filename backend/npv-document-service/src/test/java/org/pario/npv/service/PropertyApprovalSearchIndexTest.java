package org.pario.npv.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.pario.npv.api.request.ApprovalRequest;
import org.pario.npv.client.search.SearchIndexClient;
import org.pario.npv.client.user.User;
import org.pario.npv.client.user.UserServiceClient;
import org.pario.npv.model.Certificate;
import org.pario.npv.model.PropertyAsset;
import org.pario.npv.model.enums.ApprovalStatus;
import org.pario.npv.model.enums.PropertyTitle;
import org.pario.npv.model.enums.PropertyType;
import org.pario.npv.repo.Certificates;
import org.pario.npv.repo.CoordinatesRepo;
import org.pario.npv.repo.Documents;
import org.pario.npv.repo.GeomData;
import org.pario.npv.repo.PropertyAssets;
import org.pario.npv.repo.PropertyReviewEvents;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Approval is what makes a property searchable.
 *
 * <p>Nothing used to put properties into the search index, so a customer could buy a search and
 * correctly be shown nothing. These tests pin the rules the Board approved: an approved property
 * is published, consent decides whether it may be, and a search outage never undoes an approval
 * the admin has already made and the customer has already been emailed about.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PropertyApprovalSearchIndexTest {

    @Mock private PropertyAssets propertyAssets;
    @Mock private Documents documents;
    @Mock private Certificates certificates;
    @Mock private CoordinatesRepo coordinatesRepo;
    @Mock private GeomData geomData;
    @Mock private CoordinatesService coordinatesService;
    @Mock private UserServiceClient userServiceClient;
    @Mock private NotificationService notificationService;
    @Mock private PropertyReviewEvents propertyReviewEvents;
    @Mock private SearchIndexClient searchIndexClient;
    @org.mockito.Spy private CertificateStampKeys stampKeys = new CertificateStampKeys();

    @InjectMocks private PropertyService propertyService;

    private PropertyAsset pending(long id, boolean consent) {
        PropertyAsset asset = new PropertyAsset();
        asset.setId(id);
        asset.setUserId(7L);
        asset.setApprovalStatus(ApprovalStatus.PENDING);
        asset.setPropertyAddress("12 Allen Avenue, Ikeja");
        asset.setBuyerFirstName("Ada");
        asset.setBuyerLastName("Obi");
        asset.setUploaderName("Temire Emmanuel");
        asset.setUploadedBy("Buyer");
        asset.setPublicSearchConsent(consent);
        when(propertyAssets.findForUpdateById(id)).thenReturn(Optional.of(asset));
        when(userServiceClient.getUser(7L, "Bearer admin"))
                .thenReturn(User.builder().id(7L).email("owner@example.com").build());
        return asset;
    }

    @Test
    void anApprovedConsentedPropertyIsPublishedToSearchWithItsCertificateNumber() {
        PropertyAsset asset = pending(42L, true);

        var response = propertyService.approvePropertyAsset(
                new ApprovalRequest(ApprovalStatus.APPROVED, 42L, null, null), "Bearer admin");

        assertTrue(response.getStatusCode().is2xxSuccessful());
        ArgumentCaptor<Certificate> certificate = ArgumentCaptor.forClass(Certificate.class);
        verify(searchIndexClient).index(eq(asset), certificate.capture(), eq("Bearer admin"));
        assertNotNull(certificate.getValue().getCertificateNo(),
                "the certificate number issued at approval is what a search can be filtered to");
        assertEquals("Temire Emmanuel", certificate.getValue().getRegisteredBy(),
                "the certificate names the uploader, not their relationship to the parties");
        verify(searchIndexClient, never()).remove(anyLong(), anyString());
    }

    @Test
    void anApprovedPropertyWithoutConsentIsNotPublished() {
        pending(43L, false);

        propertyService.approvePropertyAsset(
                new ApprovalRequest(ApprovalStatus.APPROVED, 43L, null, null), "Bearer admin");

        verify(searchIndexClient, never()).index(any(), any(), anyString());
        verify(searchIndexClient).remove(43L, "Bearer admin");
    }

    @Test
    void aRejectedPropertyIsTakenOutOfSearch() {
        pending(44L, true);

        propertyService.approvePropertyAsset(
                new ApprovalRequest(ApprovalStatus.REJECTED, 44L, null, "Survey plan unreadable"),
                "Bearer admin");

        verify(searchIndexClient).remove(44L, "Bearer admin");
        verify(searchIndexClient, never()).index(any(), any(), anyString());
    }

    @Test
    void aSearchOutageDoesNotUndoAnApproval() {
        PropertyAsset asset = pending(45L, true);
        when(searchIndexClient.index(any(), any(), anyString()))
                .thenThrow(new RuntimeException("search service unreachable"));

        var response = propertyService.approvePropertyAsset(
                new ApprovalRequest(ApprovalStatus.APPROVED, 45L, null, null), "Bearer admin");

        assertTrue(response.getStatusCode().is2xxSuccessful());
        assertEquals(ApprovalStatus.APPROVED, asset.getApprovalStatus());
        verify(certificates).saveAndFlush(any(Certificate.class));
        verify(notificationService).notifyUser(ApprovalStatus.APPROVED, "12 Allen Avenue, Ikeja",
                "owner@example.com", "");
    }

    @Test
    void withdrawingConsentTakesAnApprovedPropertyOutOfSearchImmediately() {
        PropertyAsset asset = new PropertyAsset();
        asset.setId(46L);
        asset.setApprovalStatus(ApprovalStatus.APPROVED);
        asset.setPublicSearchConsent(false);

        propertyService.refreshSearchIndex(asset);

        verify(searchIndexClient).remove(46L, null);
        verify(searchIndexClient, never()).index(any(), any(), any());
    }

    @Test
    void theRebuildRepublishesApprovedConsentedPropertiesAndWithdrawsTheRest() {
        PropertyAsset published = new PropertyAsset();
        published.setId(1L);
        published.setApprovalStatus(ApprovalStatus.APPROVED);
        published.setPublicSearchConsent(true);
        PropertyAsset withheld = new PropertyAsset();
        withheld.setId(2L);
        withheld.setApprovalStatus(ApprovalStatus.PENDING);
        when(propertyAssets.findAll()).thenReturn(List.of(published, withheld));
        Certificate certificate = new Certificate();
        certificate.setCertificateNo("NPV-20261203-AB12CD34");
        when(certificates.findByPropertyId(1L)).thenReturn(Optional.of(certificate));
        when(searchIndexClient.index(eq(published), eq(certificate), anyString())).thenReturn(true);

        int count = propertyService.rebuildSearchIndex("Bearer admin");

        assertEquals(1, count);
        verify(searchIndexClient).index(published, certificate, "Bearer admin");
        verify(searchIndexClient).remove(2L, "Bearer admin");
    }

    // ------------------------------------------------------------------ what is published

    @Test
    void theIndexedDocumentCarriesLocationAndCertificateButNoPartyDetails() {
        PropertyAsset asset = new PropertyAsset();
        asset.setId(50L);
        asset.setUserId(7L);
        asset.setTitle("Deed of assignment, Allen Avenue");
        asset.setPropertyAddress("12 Allen Avenue, Ikeja");
        asset.setCity("Ikeja");
        asset.setLgaOrProvince("Ikeja");
        asset.setState("Lagos");
        asset.setCountry("Nigeria");
        asset.setClosestLandmark("Computer Village");
        asset.setBuyerFirstName("Ada");
        asset.setSellerLastName("Okonkwo");
        asset.setUploaderEmail("agent@example.com");
        asset.setPropertyTitle(PropertyTitle.CERTIFICATE_OF_OCCUPANCY);
        asset.setPropertyType(PropertyType.LAND);
        asset.setApprovalStatus(ApprovalStatus.APPROVED);
        asset.setPublicSearchConsent(true);
        asset.setDateOfTransaction(LocalDate.of(2026, 3, 14));
        Certificate certificate = new Certificate();
        certificate.setCertificateNo("NPV-20261203-AB12CD34");

        Map<String, Object> document =
                new SearchIndexClient("http://localhost:8595", "token").document(asset, certificate);

        assertEquals("NPV-20261203-AB12CD34", document.get("certificateNo"));
        assertEquals("Ikeja", document.get("city"));
        assertEquals("12 Allen Avenue, Ikeja", document.get("propertyAddress"));
        assertEquals("2026-03-14", document.get("dateOfTransaction"));
        assertEquals("APPROVED", document.get("approvalStatus"));
        assertEquals(true, document.get("publicSearchConsent"));
        // The increment script the index uses needs this field to exist.
        assertEquals(0, document.get("searchCount"));
        // Party details are not searchable and must not be copied into the index.
        List.of("buyerFirstName", "buyerLastName", "sellerFirstName", "sellerLastName",
                        "buyerAddress", "sellerAddress", "uploadedBy", "uploaderName",
                        "uploaderEmail", "uploaderPhone", "uploaderAddress", "relationshipToParties",
                        "consentLetterUrl")
                .forEach(field -> assertFalse(document.containsKey(field),
                        "the search index must not carry " + field));
    }
}
