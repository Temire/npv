package org.pario.npv.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.pario.npv.client.user.UserServiceClient;
import org.pario.npv.model.Coordinates;
import org.pario.npv.model.Document;
import org.pario.npv.model.GeomDatum;
import org.pario.npv.model.PropertyAsset;
import org.pario.npv.model.enums.ApprovalStatus;
import org.pario.npv.model.enums.DocumentType;
import org.pario.npv.repo.Certificates;
import org.pario.npv.repo.CoordinatesRepo;
import org.pario.npv.repo.Documents;
import org.pario.npv.repo.GeomData;
import org.pario.npv.repo.PropertyAssets;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/** The boundary comparison behind the map shown to an owner and to a reviewer. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PropertyOverlapServiceTest {
    private static final long PROPERTY_ID = 42L;
    private static final long SURVEY_DOCUMENT_ID = 5L;
    private static final long RECEIPT_DOCUMENT_ID = 6L;
    private static final long NEIGHBOUR_DOCUMENT_ID = 9L;
    private static final long NEIGHBOUR_PROPERTY_ID = 77L;

    @Mock private PropertyAssets propertyAssets;
    @Mock private Documents documents;
    @Mock private Certificates certificates;
    @Mock private CoordinatesRepo coordinatesRepo;
    @Mock private GeomData geomData;
    @Mock private CoordinatesService coordinatesService;
    @Mock private UserServiceClient userServiceClient;
    @Mock private NotificationService notificationService;
    @Mock private org.pario.npv.repo.PropertyReviewEvents propertyReviewEvents;
    @org.mockito.Spy private CertificateStampKeys stampKeys = new CertificateStampKeys();

    @InjectMocks private PropertyService propertyService;

    private Document document(long id, DocumentType type, long propertyAssetId) {
        Document document = new Document();
        document.setId(id);
        document.setDocumentType(type);
        document.setPropertyAssetId(propertyAssetId);
        return document;
    }

    private List<Coordinates> square(double offset) {
        return List.of(
                new Coordinates(3.3 + offset, 6.5 + offset),
                new Coordinates(3.4 + offset, 6.5 + offset),
                new Coordinates(3.4 + offset, 6.6 + offset),
                new Coordinates(3.3 + offset, 6.6 + offset));
    }

    private GeomDatum geom(long documentId) {
        GeomDatum datum = new GeomDatum();
        datum.setDocumentId(documentId);
        return datum;
    }

    private void givenPropertyWithSurveyPlan() {
        PropertyAsset asset = new PropertyAsset();
        asset.setId(PROPERTY_ID);
        when(propertyAssets.findById(PROPERTY_ID)).thenReturn(Optional.of(asset));
        when(documents.findByPropertyAssetId(PROPERTY_ID)).thenReturn(List.of(
                document(RECEIPT_DOCUMENT_ID, DocumentType.PURCHASE_RECEIPT, PROPERTY_ID),
                document(SURVEY_DOCUMENT_ID, DocumentType.SURVEY_PLAN, PROPERTY_ID)));
        when(coordinatesRepo.findByDocumentId(SURVEY_DOCUMENT_ID)).thenReturn(square(0));
        // Coordinates is a JPA entity without value equality, so the polygon argument is matched
        // by type rather than by instance.
        when(coordinatesService.toPolygonWkt(org.mockito.ArgumentMatchers.anyList())).thenReturn("POLYGON((3.3 6.5))");
    }

    @Test
    void reviewerSeesTheOverlappingRegistrationAndNotTheOwnPolygon() {
        givenPropertyWithSurveyPlan();
        // The register answers the property's own geometry too: a saved polygon always
        // intersects itself, and reporting that as an overlap would be false.
        when(geomData.findOverlapping("POLYGON((3.3 6.5))")).thenReturn(List.of(
                geom(SURVEY_DOCUMENT_ID), geom(NEIGHBOUR_DOCUMENT_ID)));
        when(documents.findById(NEIGHBOUR_DOCUMENT_ID)).thenReturn(Optional.of(
                document(NEIGHBOUR_DOCUMENT_ID, DocumentType.SURVEY_PLAN, NEIGHBOUR_PROPERTY_ID)));
        when(coordinatesRepo.findByDocumentId(NEIGHBOUR_DOCUMENT_ID)).thenReturn(square(0.01));
        PropertyAsset neighbour = new PropertyAsset();
        neighbour.setId(NEIGHBOUR_PROPERTY_ID);
        neighbour.setTitle("Plot 14 Ikoyi");
        neighbour.setApprovalStatus(ApprovalStatus.APPROVED);
        when(propertyAssets.findById(NEIGHBOUR_PROPERTY_ID)).thenReturn(Optional.of(neighbour));

        var body = propertyService.findPropertyOverlaps(PROPERTY_ID, true).getBody();

        assertEquals(4, body.getPropertyCoordinates().size());
        assertEquals(6.5, body.getPropertyCoordinates().get(0).getLatitude());
        assertEquals(3.3, body.getPropertyCoordinates().get(0).getLongitude());
        assertEquals(1, body.getOverlaps().size());
        var overlap = body.getOverlaps().get(0);
        assertEquals(NEIGHBOUR_PROPERTY_ID, overlap.getPropertyId());
        assertEquals("Plot 14 Ikoyi", overlap.getTitle());
        assertEquals("APPROVED", overlap.getApprovalStatus());
        assertEquals(4, overlap.getCoordinates().size());
        assertTrue(body.getMessage().contains("1 overlap"), body.getMessage());
    }

    @Test
    void ownerSeesTheOverlapButNotWhosePropertyItIs() {
        givenPropertyWithSurveyPlan();
        when(geomData.findOverlapping("POLYGON((3.3 6.5))")).thenReturn(List.of(geom(NEIGHBOUR_DOCUMENT_ID)));
        when(documents.findById(NEIGHBOUR_DOCUMENT_ID)).thenReturn(Optional.of(
                document(NEIGHBOUR_DOCUMENT_ID, DocumentType.SURVEY_PLAN, NEIGHBOUR_PROPERTY_ID)));
        when(coordinatesRepo.findByDocumentId(NEIGHBOUR_DOCUMENT_ID)).thenReturn(square(0.01));

        var body = propertyService.findPropertyOverlaps(PROPERTY_ID, false).getBody();

        assertEquals(1, body.getOverlaps().size());
        var overlap = body.getOverlaps().get(0);
        assertNull(overlap.getPropertyId());
        assertNull(overlap.getTitle());
        assertNull(overlap.getApprovalStatus());
        assertEquals(4, overlap.getCoordinates().size());
    }

    @Test
    void propertyWithoutSurveyCoordinatesSaysSoInsteadOfFailing() {
        PropertyAsset asset = new PropertyAsset();
        asset.setId(PROPERTY_ID);
        when(propertyAssets.findById(PROPERTY_ID)).thenReturn(Optional.of(asset));
        when(documents.findByPropertyAssetId(PROPERTY_ID)).thenReturn(List.of(
                document(RECEIPT_DOCUMENT_ID, DocumentType.PURCHASE_RECEIPT, PROPERTY_ID)));

        var body = propertyService.findPropertyOverlaps(PROPERTY_ID, true).getBody();

        assertTrue(body.getPropertyCoordinates().isEmpty());
        assertTrue(body.getOverlaps().isEmpty());
        assertTrue(body.getMessage().contains("no survey coordinates"), body.getMessage());
    }

    @Test
    void noIntersectionIsReportedAsNoOverlap() {
        givenPropertyWithSurveyPlan();
        when(geomData.findOverlapping("POLYGON((3.3 6.5))")).thenReturn(List.of());

        var body = propertyService.findPropertyOverlaps(PROPERTY_ID, true).getBody();

        assertTrue(body.getOverlaps().isEmpty());
        assertEquals("No overlap found with another registered property.", body.getMessage());
    }
}
