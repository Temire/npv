package org.pario.npv.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.pario.npv.api.response.CertificateContentResponse;
import org.pario.npv.exception.ItemNotFoundException;
import org.pario.npv.model.Certificate;
import org.pario.npv.model.Document;
import org.pario.npv.model.PropertyAsset;
import org.pario.npv.model.enums.DocumentType;
import org.pario.npv.repo.Certificates;
import org.pario.npv.repo.Documents;
import org.pario.npv.repo.PropertyAssets;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Composes the certificate of submission the product owner specified.
 *
 * <p>The specified certificate is more than a number on an image: it states what was registered
 * for whom and by whom, lists the documents that were actually submitted, and carries a stamp
 * holding something unique to the record so that one certificate cannot be passed off as
 * another.
 *
 * <p>Two rules this follows deliberately:
 * <ul>
 *   <li><strong>Only what was submitted is listed.</strong> The documents-submitted section is
 *       built from the documents on the record, so a certificate never claims a deed or a
 *       receipt that nobody uploaded.</li>
 *   <li><strong>Only what is held is asserted.</strong> The specified wording has blanks the
 *       system does not capture — land size, survey plan number, surveyor, certificate of
 *       occupancy number. Those clauses are left out rather than printed with an empty blank or
 *       a guess, which on a document of title would be worse than silence.</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CertificateContentService {

    private static final DateTimeFormatter LONG_DATE = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH);

    private final Certificates certificates;
    private final PropertyAssets propertyAssets;
    private final Documents documents;

    /**
     * The keys a stamp code may be derived with, by id. Keyed rather than single so that
     * replacing the key for new certificates does not invalidate the stamp on every
     * certificate already issued and printed. See {@link CertificateStampKeys}.
     */
    private final CertificateStampKeys stampKeys;

    /** Draws the composed certificate onto the base design template. */
    private final CertificatePdfRenderer pdfRenderer;

    /** Where a certificate holder is told to go to have it checked. */
    @Value("${certificate.verification-url:http://localhost:5174/verify-certificate}")
    private String verificationBaseUrl;

    /** The composed certificate for one approved property. */
    public CertificateContentResponse byPropertyId(long propertyId) {
        Certificate certificate = certificates.findByPropertyId(propertyId)
                .orElseThrow(() -> new ItemNotFoundException(
                        "No certificate of submission has been issued for that property"));
        return compose(certificate);
    }

    /**
     * The certificate of submission for one approved property as a PDF, drawn from exactly the
     * content {@link #byPropertyId} returns, so the download and the screen cannot disagree.
     */
    public byte[] pdfByPropertyId(long propertyId) {
        return pdfRenderer.render(byPropertyId(propertyId));
    }

    /** The composed certificate for one certificate number. */
    public CertificateContentResponse byCertificateNo(String certificateNo) {
        Certificate certificate = certificates.findByCertificateNo(certificateNo)
                .orElseThrow(() -> new ItemNotFoundException("No certificate with that number was found"));
        return compose(certificate);
    }

    private CertificateContentResponse compose(Certificate certificate) {
        PropertyAsset asset = propertyAssets.findById(certificate.getPropertyId()).orElse(null);
        String owner = text(certificate.getOwner());
        // Certificates issued before the uploader's name was stored hold their relationship to
        // the parties instead ("Buyer"), which reads as "registered by Buyer". Prefer the name
        // on the property record so those certificates read correctly too.
        String registeredBy = asset != null && !text(asset.getUploaderName()).isEmpty()
                ? text(asset.getUploaderName())
                : text(certificate.getRegisteredBy());
        String location = text(certificate.getLocation());
        String registeredOn = certificate.getRegisteredDate() == null
                ? "" : LONG_DATE.format(certificate.getRegisteredDate());

        return CertificateContentResponse.builder()
                .certificateNo(certificate.getCertificateNo())
                .propertyId(certificate.getPropertyId())
                .registeredDate(certificate.getRegisteredDate())
                .owner(owner)
                .registeredBy(registeredBy)
                .location(location)
                .statement(statement(registeredOn, owner, location, registeredBy))
                .documentsSubmitted(documentLines(certificate.getPropertyId(), asset, owner))
                .signatory("Nigeria Property Vault")
                .verificationCode(verificationCode(certificate))
                .verificationUrl(verificationUrl(certificate))
                .build();
    }

    private String statement(String registeredOn, String owner, String location, String registeredBy) {
        StringBuilder statement = new StringBuilder("This Certificate of Submission shows that");
        if (!registeredOn.isEmpty()) {
            statement.append(" on ").append(registeredOn).append(",");
        }
        statement.append(" the interest of ").append(owner.isEmpty() ? "the registered owner" : owner)
                .append(" in land located at ").append(location.isEmpty() ? "the address on record" : location)
                .append(" was registered");
        if (!registeredBy.isEmpty()) {
            statement.append(" by ").append(registeredBy);
        }
        return statement.append(".").toString();
    }

    /**
     * One line per submitted document, in the order the specification lists them.
     *
     * <p>Duplicate uploads of the same kind of document produce one line, not several: the
     * certificate describes what was submitted, not how many files it took.
     */
    private List<String> documentLines(long propertyId, PropertyAsset asset, String owner) {
        List<Document> submitted = documents.findByPropertyAssetId(propertyId);
        Set<DocumentType> types = new LinkedHashSet<>();
        submitted.stream().map(Document::getDocumentType).filter(Objects::nonNull).forEach(types::add);
        if (types.isEmpty()) {
            return List.of();
        }
        Map<DocumentType, String> lines = new EnumMap<>(DocumentType.class);
        String buyer = buyer(asset, owner);
        String seller = seller(asset);
        String property = property(asset);
        String transactionDate = asset == null || asset.getDateOfTransaction() == null
                ? "" : LONG_DATE.format(asset.getDateOfTransaction());

        lines.put(DocumentType.SURVEY_PLAN,
                "Survey plan showing the land said to belong to " + buyer + " at " + property + ".");
        lines.put(DocumentType.PURCHASE_RECEIPT, "Receipt of purchase issued to " + buyer
                + (transactionDate.isEmpty() ? "" : " on " + transactionDate)
                + " for the purchase of " + property + ".");
        lines.put(DocumentType.DEED_OF_ASSIGNMENT, "Deed of assignment between " + seller
                + " as seller and " + buyer + " as buyer for the purchase of " + property + ".");
        lines.put(DocumentType.CONTRACT_OF_SALE, "Contract of sale between " + seller
                + " as seller and " + buyer + " as buyer for the purchase of " + property + ".");
        lines.put(DocumentType.CERTIFICATE_OF_OCCUPANCY,
                "Certificate of occupancy submitted in respect of " + property + ".");
        lines.put(DocumentType.CONSENT_LETTER,
                "Letter of consent authorising this submission on behalf of " + buyer + ".");
        lines.put(DocumentType.AGENT_AFFIDAVIT,
                "Affidavit of the agent who submitted this registration on behalf of " + buyer + ".");
        lines.put(DocumentType.OTHER, "Further supporting document submitted for " + property + ".");

        List<String> ordered = new ArrayList<>();
        for (DocumentType type : DocumentType.values()) {
            if (types.contains(type)) {
                ordered.add(lines.get(type));
            }
        }
        return List.copyOf(ordered);
    }

    private String buyer(PropertyAsset asset, String owner) {
        if (asset != null) {
            String name = join(asset.getBuyerFirstName(), asset.getBuyerLastName());
            if (!name.isEmpty()) {
                return name;
            }
        }
        return owner.isEmpty() ? "the registered owner" : owner;
    }

    private String seller(PropertyAsset asset) {
        if (asset == null) {
            return "the seller named on the document";
        }
        String name = join(asset.getSellerFirstName(), asset.getSellerLastName());
        return name.isEmpty() ? "the seller named on the document" : name;
    }

    private String property(PropertyAsset asset) {
        if (asset == null || text(asset.getPropertyAddress()).isEmpty()) {
            return "the property on record";
        }
        return asset.getPropertyAddress().trim();
    }

    /**
     * The stamp's code: an HMAC over this certificate's own identity.
     *
     * <p>Derived rather than stored, so it cannot drift from the record, and keyed, so it cannot
     * be recomputed for a forged certificate. If no key is configured the code is omitted
     * entirely rather than quietly downgraded to a plain digest that anyone could reproduce.
     */
    public String verificationCode(Certificate certificate) {
        // The key this certificate was stamped with, not whichever key is current.
        // That is what lets a stamp key be replaced for new issuance without
        // invalidating certificates already in circulation.
        String signingKey = stampKeys.keyFor(certificate.getStampKeyId());
        if (signingKey == null || signingKey.isBlank()) {
            log.warn("No certificate signing key is available for certificate {}; it has no verifiable stamp code",
                    certificate.getCertificateNo());
            return null;
        }
        String identity = String.join("|",
                String.valueOf(certificate.getCertificateNo()),
                String.valueOf(certificate.getPropertyId()),
                String.valueOf(certificate.getUserId()),
                String.valueOf(certificate.getRegisteredDate()));
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(signingKey.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] digest = mac.doFinal(identity.getBytes(StandardCharsets.UTF_8));
            StringBuilder code = new StringBuilder();
            for (int index = 0; index < 8; index++) {
                code.append(String.format("%02X", digest[index]));
            }
            return code.toString();
        } catch (Exception failure) {
            log.error("Could not derive the stamp code for certificate {}", certificate.getCertificateNo(), failure);
            return null;
        }
    }

    /** True when a presented stamp code belongs to this certificate. */
    public boolean codeMatches(Certificate certificate, String presented) {
        String expected = verificationCode(certificate);
        if (expected == null || presented == null || presented.isBlank()) {
            return false;
        }
        return java.security.MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                presented.trim().toUpperCase(Locale.ENGLISH).getBytes(StandardCharsets.UTF_8));
    }

    private String verificationUrl(Certificate certificate) {
        String code = verificationCode(certificate);
        StringBuilder url = new StringBuilder(verificationBaseUrl.trim())
                .append(verificationBaseUrl.contains("?") ? "&" : "?")
                .append("certificateNo=")
                .append(java.net.URLEncoder.encode(
                        String.valueOf(certificate.getCertificateNo()), StandardCharsets.UTF_8));
        if (code != null) {
            url.append("&code=").append(code);
        }
        return url.toString();
    }

    private String join(String first, String last) {
        return (text(first) + " " + text(last)).trim();
    }

    private String text(String value) {
        return value == null ? "" : value.trim();
    }
}
