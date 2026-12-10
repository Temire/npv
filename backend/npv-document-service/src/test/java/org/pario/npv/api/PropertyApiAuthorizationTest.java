package org.pario.npv.api;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.pario.npv.api.request.ApprovalRequest;
import org.pario.npv.client.user.User;
import org.pario.npv.client.user.UserServiceClient;
import org.pario.npv.repo.Documents;
import org.pario.npv.repo.PropertyAssets;
import org.pario.npv.repo.Certificates;
import org.pario.npv.service.PropertyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.anyLong;
import static org.mockito.Mockito.any;
import java.util.Optional;
import org.pario.npv.model.PropertyAsset;
import org.pario.npv.model.Certificate;
import org.pario.npv.model.Document;
import org.pario.npv.model.enums.ApprovalStatus;

@ExtendWith(SpringExtension.class)
@Import(PropertyApiAuthorizationTest.MethodSecurityTestConfig.class)
class PropertyApiAuthorizationTest {
    @Autowired
    private PropertyApi propertyApi;
    @Autowired
    private PropertyService propertyService;
    @Autowired
    private UserServiceClient userServiceClient;
    @Autowired
    private PropertyAssets propertyAssets;
    @Autowired
    private Certificates certificates;
    @Autowired
    private Documents documents;
    @Autowired
    private org.pario.npv.service.CertificateContentService certificateContentService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
        org.mockito.Mockito.clearInvocations(propertyService, userServiceClient, propertyAssets, certificates, documents,
                certificateContentService);
    }

    @Test
    void regularUserCannotReviewProperty() {
        authenticateAs("ROLE_USER");

        assertThrows(AccessDeniedException.class, () -> propertyApi.approvePropertyAsset(mock(ApprovalRequest.class), "Bearer reviewer"));
    }

    @Test
    void publicSearchForwardsEveryFilter() {
        var title = org.pario.npv.model.enums.PropertyTitle.values()[0];
        propertyApi.searchPropertiesMinimal("Ikeja", "Lagos", "Lagos", "NG", "Home", title, 1, 20);
        verify(propertyService).searchPropertiesMinimal("Ikeja", "Lagos", "Lagos", "NG", "Home", title, 1, 20);
        propertyApi.searchPropertyAssets("Ikeja", "Lagos", "Lagos", "NG", title, 0, 20);
        verify(propertyService).searchPropertiesMinimal("Ikeja", "Lagos", "Lagos", "NG", null, title, 0, 20);
    }

    @Test
    void adminAndSuperAdminCanReviewProperty() {
        authenticateAs("ROLE_ADMIN");
        assertDoesNotThrow(() -> propertyApi.approvePropertyAsset(mock(ApprovalRequest.class), "Bearer reviewer"));

        authenticateAs("ROLE_SUPER_ADMIN");
        assertDoesNotThrow(() -> propertyApi.approvePropertyAsset(mock(ApprovalRequest.class), "Bearer reviewer"));
    }

    @Test
    void onlyAdminsCanReadTheReviewerQueue() {
        authenticateAs("ROLE_USER");
        assertThrows(AccessDeniedException.class, () -> propertyApi.getAllPropertyAssets(0, 20, null, null));

        authenticateAs("ROLE_ADMIN");
        assertDoesNotThrow(() -> propertyApi.getAllPropertyAssets(0, 20, null, null));
    }

    @Test
    void ownerCanReadOwnPropertyListButCannotSubstituteAnotherUserId() {
        when(userServiceClient.getUserByEmail("owner@example.com", "Bearer test"))
                .thenReturn(User.builder().id(42L).email("owner@example.com").build());
        authenticateAs("ROLE_USER", "owner@example.com");

        assertDoesNotThrow(() -> propertyApi.getPropertyAssetByUserId(42L, 0, 20,
                SecurityContextHolder.getContext().getAuthentication(), "Bearer test"));
        verify(propertyService).findPropertyByUserId(42L, 0, 20);

        assertThrows(AccessDeniedException.class, () -> propertyApi.getPropertyAssetByUserId(77L, 0, 20,
                SecurityContextHolder.getContext().getAuthentication(), "Bearer test"));
        verify(propertyService, never()).findPropertyByUserId(77L, 0, 20);
    }

    @Test
    void anotherUserCannotReadPrivatePropertyDetailOrDocument() {
        when(propertyAssets.findById(12L)).thenReturn(Optional.of(property(12L, 77L, ApprovalStatus.PENDING)));
        Document document = new Document();
        document.setPropertyAssetId(12L);
        when(documents.findById(8L)).thenReturn(Optional.of(document));
        when(userServiceClient.getUserByEmail("owner@example.com", "Bearer test"))
                .thenReturn(User.builder().id(42L).email("owner@example.com").build());
        authenticateAs("ROLE_USER", "owner@example.com");

        assertThrows(AccessDeniedException.class, () -> propertyApi.getPropertyAssetById(12L,
                SecurityContextHolder.getContext().getAuthentication(), "Bearer test"));
        assertThrows(AccessDeniedException.class, () -> propertyApi.findDocumentbyDocumentId(8L,
                SecurityContextHolder.getContext().getAuthentication(), "Bearer test"));
        verify(propertyService, never()).findAssetById(12L);
    }

    @Test
    void approvedPropertyDetailAndCertificateRemainOwnerScoped() {
        when(propertyAssets.findById(12L)).thenReturn(Optional.of(property(12L, 42L, ApprovalStatus.APPROVED)));
        Certificate certificate = new Certificate();
        certificate.setUserId(77L);
        when(userServiceClient.getUserByEmail("owner@example.com", "Bearer test"))
                .thenReturn(User.builder().id(42L).email("owner@example.com").build());
        when(certificates.findById(9L)).thenReturn(Optional.of(certificate));
        authenticateAs("ROLE_USER", "owner@example.com");
        assertDoesNotThrow(() -> propertyApi.getPropertyAssetById(12L,
                SecurityContextHolder.getContext().getAuthentication(), "Bearer test"));
        assertThrows(AccessDeniedException.class, () -> propertyApi.getPropertyAssetById(12L, null, null));
        assertThrows(AccessDeniedException.class, () -> propertyApi.findCertificateById(9L,
                SecurityContextHolder.getContext().getAuthentication(), "Bearer test"));
        verify(propertyService, never()).findCertificateById(9L);
    }

    @Test
    void certificatePdfIsOwnerScopedAndServedAsAnAttachment() {
        when(propertyAssets.findById(12L)).thenReturn(Optional.of(property(12L, 42L, ApprovalStatus.APPROVED)));
        when(userServiceClient.getUserByEmail("intruder@example.com", "Bearer test"))
                .thenReturn(User.builder().id(77L).email("intruder@example.com").build());
        when(userServiceClient.getUserByEmail("owner@example.com", "Bearer test"))
                .thenReturn(User.builder().id(42L).email("owner@example.com").build());
        when(certificateContentService.pdfByPropertyId(12L)).thenReturn(new byte[]{'%', 'P', 'D', 'F'});

        authenticateAs("ROLE_USER", "intruder@example.com");
        assertThrows(AccessDeniedException.class, () -> propertyApi.getCertificatePdf(12L,
                SecurityContextHolder.getContext().getAuthentication(), "Bearer test"));
        verify(certificateContentService, never()).pdfByPropertyId(12L);
        assertThrows(AccessDeniedException.class, () -> propertyApi.getCertificatePdf(12L, null, null));

        authenticateAs("ROLE_USER", "owner@example.com");
        var response = propertyApi.getCertificatePdf(12L,
                SecurityContextHolder.getContext().getAuthentication(), "Bearer test");
        org.junit.jupiter.api.Assertions.assertEquals(org.springframework.http.MediaType.APPLICATION_PDF,
                response.getHeaders().getContentType());
        org.junit.jupiter.api.Assertions.assertTrue(response.getHeaders()
                .getFirst(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION)
                .startsWith("attachment; filename=\"certificate-of-submission-12.pdf\""));
    }

    @Test
    void adminsCanReadAnotherOwnersPrivateProperty() {
        when(propertyAssets.findById(12L)).thenReturn(Optional.of(property(12L, 42L, ApprovalStatus.PENDING)));
        authenticateAs("ROLE_ADMIN");
        assertDoesNotThrow(() -> propertyApi.getPropertyAssetById(12L,
                SecurityContextHolder.getContext().getAuthentication(), "Bearer test"));
        verify(propertyService).findAssetById(12L);
    }

    private static PropertyAsset property(long id, long ownerId, ApprovalStatus status) {
        PropertyAsset asset = new PropertyAsset();
        asset.setId(id);
        asset.setUserId(ownerId);
        asset.setApprovalStatus(status);
        return asset;
    }

    private static void authenticateAs(String role) {
        authenticateAs(role, "reviewer");
    }

    private static void authenticateAs(String role, String email) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                email, "", java.util.List.of(new SimpleGrantedAuthority(role))));
    }

    @TestConfiguration
    @EnableMethodSecurity
    static class MethodSecurityTestConfig {
        @Bean
        PropertyService propertyService() { return mock(PropertyService.class); }

        @Bean
        Documents documents() { return mock(Documents.class); }

        @Bean
        UserServiceClient userServiceClient() { return mock(UserServiceClient.class); }

        @Bean
        PropertyAssets propertyAssets() { return mock(PropertyAssets.class); }

        @Bean
        Certificates certificates() { return mock(Certificates.class); }

        @Bean
        org.pario.npv.service.CertificateContentService certificateContentService() {
            return mock(org.pario.npv.service.CertificateContentService.class);
        }

        @Bean
        PropertyApi propertyApi(PropertyService propertyService, Documents documents, UserServiceClient userServiceClient,
                                PropertyAssets propertyAssets, Certificates certificates,
                                org.pario.npv.service.CertificateContentService certificateContentService) {
            return new PropertyApi(propertyService, documents, userServiceClient, propertyAssets, certificates,
                    certificateContentService);
        }
    }
}
