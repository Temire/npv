package org.pario.npv.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.pario.npv.dto.DetailedSearchReport;
import org.pario.npv.model.IssuedSearchReport;
import org.pario.npv.model.PropertyAsset;
import org.pario.npv.repository.IssuedSearchReports;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaidSearchReportService {
    private final SearchService searchService;
    private final IssuedSearchReports issuedReports;
    private final ObjectMapper objectMapper;
    private final RestClient.Builder restClientBuilder;

    @Value("${management-service.base-url:http://localhost:8594}")
    private String managementServiceBaseUrl;

    public DetailedSearchReport getOrIssueReport(String keyword, String reference, String userEmail, String authorization) {
        if (keyword == null || keyword.isBlank() || reference == null || reference.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Keyword and payment reference are required");
        }

        // An issued snapshot remains available to its original payer after consent is withdrawn.
        return issuedReports.findByPaymentReferenceAndUserEmailIgnoreCase(reference, userEmail)
                .map(snapshot -> {
                    if (!snapshot.getKeyword().equalsIgnoreCase(keyword.trim())) {
                        throw new ResponseStatusException(HttpStatus.CONFLICT, "This payment reference has already issued a report for another search");
                    }
                    return deserialize(snapshot);
                })
                .orElseGet(() -> issueNewReport(keyword, reference, userEmail, authorization));
    }

    private DetailedSearchReport issueNewReport(String keyword, String reference, String userEmail, String authorization) {
        verifyPayment(reference, authorization);
        List<PropertyAsset> properties;
        try {
            properties = searchService.searchProperties(Map.of("keyword", keyword), null).stream()
                    .filter(PropertyAsset::isPublicSearchConsent)
                    .toList();
        } catch (Exception e) {
            log.error("Could not build paid search report", e);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Search report is temporarily unavailable");
        }

        Instant issuedAt = Instant.now();
        DetailedSearchReport report = DetailedSearchReport.builder()
                .paymentReference(reference).keyword(keyword.trim()).issuedAt(issuedAt)
                .results(properties.stream().map(this::toDetails).toList()).build();
        IssuedSearchReport snapshot = new IssuedSearchReport();
        snapshot.setPaymentReference(reference);
        snapshot.setUserEmail(userEmail);
        snapshot.setKeyword(keyword.trim());
        snapshot.setIssuedAt(issuedAt);
        snapshot.setReportJson(serialize(report));
        issuedReports.save(snapshot);
        return report;
    }

    private void verifyPayment(String reference, String authorization) {
        try {
            Map<?, ?> response = restClientBuilder.build()
                    .post()
                    .uri(managementServiceBaseUrl + "/api/v1/subscription/user/search-payment/{reference}/verify", reference)
                    .header("Authorization", authorization)
                    .retrieve()
                    .body(Map.class);
            if (response == null || !Boolean.TRUE.equals(response.get("paid"))) {
                throw new ResponseStatusException(HttpStatus.PAYMENT_REQUIRED, "Verified payment is required for this report");
            }
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            log.warn("Management service payment verification failed", e);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Payment verification is temporarily unavailable");
        }
    }

    private DetailedSearchReport.PropertyDetails toDetails(PropertyAsset asset) {
        return DetailedSearchReport.PropertyDetails.builder()
                .id(asset.getId()).title(asset.getTitle())
                .buyerFirstName(asset.getBuyerFirstName()).buyerLastName(asset.getBuyerLastName()).buyerAddress(asset.getBuyerAddress())
                .sellerFirstName(asset.getSellerFirstName()).sellerLastName(asset.getSellerLastName()).sellerAddress(asset.getSellerAddress())
                .propertyAddress(asset.getPropertyAddress()).cost(asset.getCost()).city(asset.getCity())
                .lgaOrProvince(asset.getLgaOrProvince()).state(asset.getState()).country(asset.getCountry())
                .closestLandmark(asset.getClosestLandmark()).uploadedBy(asset.getUploadedBy())
                .uploaderName(asset.getUploaderName()).uploaderAddress(asset.getUploaderAddress())
                .relationshipToParties(asset.getRelationshipToParties()).dateOfTransaction(asset.getDateOfTransaction())
                .approvalStatus(asset.getApprovalStatus()).propertyTitle(asset.getPropertyTitle())
                .propertyType(asset.getPropertyType()).documentsToResubmit(asset.getDocumentsToResubmit()).build();
    }

    private String serialize(DetailedSearchReport report) {
        try { return objectMapper.writeValueAsString(report); }
        catch (JsonProcessingException e) { throw new IllegalStateException("Could not save issued report", e); }
    }

    private DetailedSearchReport deserialize(IssuedSearchReport report) {
        try { return objectMapper.readValue(report.getReportJson(), DetailedSearchReport.class); }
        catch (JsonProcessingException e) { throw new IllegalStateException("Could not read issued report", e); }
    }
}
