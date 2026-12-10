package org.pario.npv.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.pario.npv.exception.ItemNotFoundException;
import org.pario.npv.model.Certificate;
import org.pario.npv.model.Document;
import org.pario.npv.model.PropertyAsset;
import org.pario.npv.model.enums.DocumentType;
import org.pario.npv.repo.Certificates;
import org.pario.npv.repo.Documents;
import org.pario.npv.repo.PropertyAssets;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/**
 * The certificate of submission the product owner specified, as a document rather than a number.
 *
 * <p>These tests hold it to three things: it says what was registered for whom and by whom, it
 * lists only the documents that were actually submitted, and its stamp code belongs to that one
 * record so a certificate cannot be passed off as another.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CertificateContentServiceTest {

    @Mock private Certificates certificates;
    @Mock private PropertyAssets propertyAssets;
    @Mock private Documents documents;

    private CertificateStampKeys stampKeys;
    private CertificateContentService service;

    @BeforeEach
    void configure() {
        // A real keyring rather than a mock: what a stamp code is derived with is the
        // behaviour under test, not a collaborator to stub. With only the single
        // pre-versioning key set, this is exactly how the service is configured today.
        stampKeys = new CertificateStampKeys();
        stampKeys.setSigningKey("test-signing-key");
        service = new CertificateContentService(certificates, propertyAssets, documents, stampKeys,
                new CertificatePdfRenderer("Nigeria Property Vault"));
        ReflectionTestUtils.setField(service, "verificationBaseUrl", "https://portal.example/verify-certificate");
    }

    private Certificate certificate() {
        Certificate certificate = new Certificate();
        certificate.setId(5L);
        certificate.setUserId(7L);
        certificate.setPropertyId(42L);
        certificate.setCertificateNo("NPV-20261203-AB12CD34");
        certificate.setOwner("Ada Obi");
        certificate.setRegisteredBy("Chidi Eze");
        certificate.setLocation("12 Allen Avenue, Ikeja, Lagos");
        certificate.setRegisteredDate(LocalDateTime.of(2026, 12, 3, 10, 15));
        when(certificates.findByPropertyId(42L)).thenReturn(Optional.of(certificate));
        when(certificates.findByCertificateNo("NPV-20261203-AB12CD34")).thenReturn(Optional.of(certificate));
        return certificate;
    }

    private PropertyAsset asset() {
        PropertyAsset asset = new PropertyAsset();
        asset.setId(42L);
        asset.setUserId(7L);
        asset.setBuyerFirstName("Ada");
        asset.setBuyerLastName("Obi");
        asset.setSellerFirstName("Emeka");
        asset.setSellerLastName("Okonkwo");
        asset.setPropertyAddress("12 Allen Avenue, Ikeja, Lagos");
        asset.setDateOfTransaction(LocalDate.of(2026, 3, 14));
        when(propertyAssets.findById(42L)).thenReturn(Optional.of(asset));
        return asset;
    }

    private void submitted(DocumentType... types) {
        List<Document> uploaded = java.util.Arrays.stream(types).map(type -> {
            Document document = new Document();
            document.setDocumentType(type);
            return document;
        }).toList();
        when(documents.findByPropertyAssetId(42L)).thenReturn(uploaded);
    }

    @Test
    void theCertificateStatesWhatWasRegisteredForWhomAndByWhom() {
        certificate();
        asset();
        submitted(DocumentType.SURVEY_PLAN);

        var content = service.byPropertyId(42L);

        assertEquals("This Certificate of Submission shows that on 3 December 2026, the interest of Ada Obi "
                + "in land located at 12 Allen Avenue, Ikeja, Lagos was registered by Chidi Eze.",
                content.getStatement());
        // The certificate number is also the unique title identification number on the document.
        assertEquals("NPV-20261203-AB12CD34", content.getCertificateNo());
        assertEquals("Nigeria Property Vault", content.getSignatory());
    }

    @Test
    void thePdfIsDrawnFromTheSameComposedContent() throws Exception {
        certificate();
        asset();
        submitted(DocumentType.SURVEY_PLAN);

        byte[] pdf = service.pdfByPropertyId(42L);

        try (var document = org.apache.pdfbox.Loader.loadPDF(pdf)) {
            String text = new org.apache.pdfbox.text.PDFTextStripper().getText(document).replaceAll("\\s+", " ");
            assertTrue(text.contains("the interest of Ada Obi in land located at 12 Allen Avenue"), text);
            assertTrue(text.contains("Survey plan showing the land said to belong to Ada Obi"), text);
            assertTrue(text.contains("Stamp code " + service.byPropertyId(42L).getVerificationCode()), text);
        }
    }

    @Test
    void noPdfForAPropertyWithoutACertificate() {
        when(certificates.findByPropertyId(99L)).thenReturn(Optional.empty());
        assertThrows(ItemNotFoundException.class, () -> service.pdfByPropertyId(99L));
    }

    @Test
    void onlyTheDocumentsActuallySubmittedAreListedAndInTheSpecifiedOrder() {
        certificate();
        asset();
        submitted(DocumentType.DEED_OF_ASSIGNMENT, DocumentType.SURVEY_PLAN, DocumentType.PURCHASE_RECEIPT);

        var lines = service.byPropertyId(42L).getDocumentsSubmitted();

        assertEquals(3, lines.size());
        assertTrue(lines.get(0).startsWith("Survey plan showing the land said to belong to Ada Obi"));
        assertTrue(lines.get(1).startsWith("Receipt of purchase issued to Ada Obi on 14 March 2026"));
        assertTrue(lines.get(2).startsWith("Deed of assignment between Emeka Okonkwo as seller and Ada Obi as buyer"));
        // Nothing claims a contract of sale or a certificate of occupancy that was never uploaded.
        assertTrue(lines.stream().noneMatch(line -> line.contains("Contract of sale")));
        assertTrue(lines.stream().noneMatch(line -> line.contains("Certificate of occupancy")));
    }

    @Test
    void theCertificateNamesTheUploaderRatherThanTheirRelationshipToTheParties() {
        Certificate issued = certificate();
        // What approval stored on older records: the relationship, not a name.
        issued.setRegisteredBy("Buyer");
        PropertyAsset asset = asset();
        asset.setUploaderName("Temire Emmanuel");
        asset.setUploadedBy("Buyer");
        submitted(DocumentType.SURVEY_PLAN);

        var content = service.byPropertyId(42L);

        assertEquals("Temire Emmanuel", content.getRegisteredBy());
        assertTrue(content.getStatement().endsWith("was registered by Temire Emmanuel."),
                content.getStatement());
    }

    @Test
    void repeatedUploadsOfOneKindOfDocumentAreOneLine() {
        certificate();
        asset();
        submitted(DocumentType.SURVEY_PLAN, DocumentType.SURVEY_PLAN);

        assertEquals(1, service.byPropertyId(42L).getDocumentsSubmitted().size());
    }

    @Test
    void aCertificateWithNoDocumentsOnRecordListsNone() {
        certificate();
        asset();
        submitted();

        assertTrue(service.byPropertyId(42L).getDocumentsSubmitted().isEmpty());
    }

    @Test
    void theStampCodeBelongsToOneRecordAndCannotBeMovedToAnother() {
        Certificate issued = certificate();
        asset();
        submitted(DocumentType.SURVEY_PLAN);

        var content = service.byPropertyId(42L);
        assertNotNull(content.getVerificationCode());
        assertTrue(content.getVerificationUrl().contains("certificateNo=NPV-20261203-AB12CD34"));
        assertTrue(content.getVerificationUrl().contains("code=" + content.getVerificationCode()));
        assertTrue(service.codeMatches(issued, content.getVerificationCode()));
        assertTrue(service.codeMatches(issued, content.getVerificationCode().toLowerCase(java.util.Locale.ENGLISH)),
                "a code read off a printed certificate should verify whatever case it is typed in");

        Certificate other = new Certificate();
        other.setCertificateNo("NPV-20261203-ZZ99YY88");
        other.setPropertyId(99L);
        other.setUserId(8L);
        other.setRegisteredDate(issued.getRegisteredDate());
        assertFalse(service.codeMatches(other, content.getVerificationCode()),
                "another property's certificate must not accept this stamp code");
    }

    @Test
    void anEmptyOrWrongStampCodeIsNotAccepted() {
        Certificate issued = certificate();

        assertFalse(service.codeMatches(issued, null));
        assertFalse(service.codeMatches(issued, "   "));
        assertFalse(service.codeMatches(issued, "DEADBEEFDEADBEEF"));
    }

    @Test
    void withoutASigningKeyNoStampCodeIsIssuedRatherThanOneAnybodyCouldReproduce() {
        Certificate issued = certificate();
        asset();
        submitted(DocumentType.SURVEY_PLAN);
        stampKeys.setSigningKey("");

        var content = service.byPropertyId(42L);

        assertNull(content.getVerificationCode());
        assertFalse(content.getVerificationUrl().contains("code="));
        assertFalse(service.codeMatches(issued, "anything"));
    }

    // ---------------------------------------------------------------------------------
    // Stamp key versioning. The requirement these cover: a stamp key can be replaced for
    // new certificates WITHOUT invalidating certificates already issued and printed,
    // which cannot be reissued because nobody knows who holds a printed copy.
    // ---------------------------------------------------------------------------------

    @Test
    void aCertificateIssuedBeforeVersioningVerifiesUnchangedUnderTheLegacyKey() {
        Certificate issued = certificate();
        issued.setStampKeyId(null); // every certificate in the existing database

        String code = service.verificationCode(issued);

        assertNotNull(code);
        assertTrue(service.codeMatches(issued, code));
        // Filing the same key under an explicit id must not change the code it derives,
        // or adopting versioning would itself invalidate every certificate in circulation.
        stampKeys.setSigningKeys(java.util.Map.of("v1", "test-signing-key"));
        assertEquals(code, service.verificationCode(issued),
                "adopting the keyring must leave existing codes byte for byte identical");
    }

    @Test
    void afterARotationAlreadyIssuedCertificatesStillVerifyAndNewOnesUseTheNewKey() {
        Certificate old = certificate();
        old.setStampKeyId("v1");
        String codeIssuedUnderV1 = service.verificationCode(old);
        assertNotNull(codeIssuedUnderV1);

        // The rotation: ADD a key, point new issuance at it, keep the old one.
        stampKeys.setSigningKeys(new java.util.LinkedHashMap<>(java.util.Map.of(
                "v1", "test-signing-key", "v2", "a-different-stamp-key")));
        stampKeys.setActiveSigningKeyId("v2");

        assertEquals("v2", stampKeys.activeKeyId(), "new certificates must be stamped with the new key");
        assertEquals(codeIssuedUnderV1, service.verificationCode(old),
                "a certificate already in someone's hands must keep the stamp it was issued with");
        assertTrue(service.codeMatches(old, codeIssuedUnderV1));

        Certificate fresh = new Certificate();
        fresh.setCertificateNo(old.getCertificateNo());
        fresh.setPropertyId(old.getPropertyId());
        fresh.setUserId(old.getUserId());
        fresh.setRegisteredDate(old.getRegisteredDate());
        fresh.setStampKeyId(stampKeys.activeKeyId());

        // Same certificate identity, different key: the codes must differ, which is the
        // whole reason the id has to be recorded rather than inferred.
        assertFalse(codeIssuedUnderV1.equals(service.verificationCode(fresh)));
        assertFalse(service.codeMatches(fresh, codeIssuedUnderV1),
                "a code from the old key must not verify against a certificate stamped with the new one");
    }

    @Test
    void aCertificateWhoseKeyHasBeenDroppedFailsRatherThanBeingRestampedUnderTheCurrentKey() {
        Certificate issued = certificate();
        issued.setStampKeyId("v1");
        String codeIssuedUnderV1 = service.verificationCode(issued);

        // An operator replaced the key instead of adding one - the mistake this design
        // exists to make visible.
        stampKeys.setSigningKeys(java.util.Map.of("v2", "a-different-stamp-key"));
        stampKeys.setSigningKey("");
        stampKeys.setActiveSigningKeyId("v2");

        assertNull(service.verificationCode(issued),
                "with its key gone the certificate has no verifiable code");
        assertFalse(service.codeMatches(issued, codeIssuedUnderV1),
                "silently re-deriving under the current key would accept a stamp the certificate never carried");
    }

    @Test
    void theActiveKeyIdDefaultsToTheLegacyOneSoNothingHasToBeConfiguredToDeployThis() {
        CertificateStampKeys defaults = new CertificateStampKeys();
        defaults.setSigningKey("test-signing-key");

        assertEquals("v1", defaults.activeKeyId());
        assertEquals("test-signing-key", defaults.keyFor(null), "a certificate with no recorded id");
        assertEquals("test-signing-key", defaults.keyFor("v1"));
        assertNull(defaults.keyFor("v9"));
        assertTrue(defaults.canStamp());
    }

    @Test
    void aPropertyWithNoIssuedCertificateIsNotFound() {
        when(certificates.findByPropertyId(43L)).thenReturn(Optional.empty());

        assertThrows(ItemNotFoundException.class, () -> service.byPropertyId(43L));
    }

    @Test
    void aCertificateWhoseAssetIsGoneStillComposesFromTheCertificateItself() {
        certificate();
        when(propertyAssets.findById(42L)).thenReturn(Optional.empty());
        submitted(DocumentType.DEED_OF_ASSIGNMENT);

        var content = service.byCertificateNo("NPV-20261203-AB12CD34");

        assertEquals("Ada Obi", content.getOwner());
        assertEquals("12 Allen Avenue, Ikeja, Lagos", content.getLocation());
        assertTrue(content.getDocumentsSubmitted().get(0)
                .contains("the seller named on the document"));
    }
}
