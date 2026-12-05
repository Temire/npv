package org.pario.npv.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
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

    @InjectMocks private CertificateContentService service;

    @BeforeEach
    void configure() {
        ReflectionTestUtils.setField(service, "signingKey", "test-signing-key");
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
        ReflectionTestUtils.setField(service, "signingKey", "");

        var content = service.byPropertyId(42L);

        assertNull(content.getVerificationCode());
        assertFalse(content.getVerificationUrl().contains("code="));
        assertFalse(service.codeMatches(issued, "anything"));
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
