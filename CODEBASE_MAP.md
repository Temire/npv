# Codebase map

## Frontends
- frontend/npv-web/package.json: dependencies and npm commands.
- frontend/npv-web/src/main.tsx: customer application bootstrap.
- frontend/npv-web/src/App.tsx: root component; inspect before routing work.
- frontend/npv-web/src/pages/: auth, dashboard and landing screens.
- frontend/npv-web/src/components/: shared UI; src/themes/: theme providers.
- frontend/npv-web-admin/package.json: admin dependencies and commands.

## Backend
All modules below are under backend/, have pom.xml and application classes under
src/main/java/org/pario/npv/ except CDN (org/pario/cdn/).

| Module | Entry class |
| --- | --- |
| api-gateway | ApiGatewayApplication |
| npv-authorization-server | AuthApiApplication |
| npv-user-service | NpvUserServiceApplication |
| npv-management-service | NpvManagementServiceApplication |
| npv-document-service | NpvDocumentServiceApplication |
| npv-search-service | NpvSearchServiceApplication |
| npv-file-service | NpvFileServiceApplication |
| cdn-service | NpvFileServiceApplication |
| npv-notification-service | NotificationServiceApplication |

npv-notification-service detail: api/Api.java (send, send-email, send-otp,
verify-otp), service/OtpService.java (passcode policy),
service/EmailNotificationService.java (HTML + plain-text delivery),
service/NotificationService.java (channel dispatch), model/OneTimePasscode.java,
repo/OneTimePasscodes.java, config/OtpProperties.java. Boot 4 / Jackson 3 module:
@Jacksonized and com.fasterxml.jackson.databind are unavailable here, and
@AutoConfigureMockMvc lives in org.springframework.boot.webmvc.test.autoconfigure.
It targets Java 17, so List.getFirst() does not compile.
OTP callers: npv-user-service client/notification/ (NotificationClient, OTP, EMail).

## Certificates and paid search (PARAAAA-11)
- npv-document-service: service/PropertyService.java issues the certificate at approval
  and publishes to search after commit; service/CertificateContentService.java composes
  the specified certificate and derives its stamp code; client/search/SearchIndexClient.java
  builds the indexed document (location/title/status/certificateNo only, no party details);
  api/response/CertificateContentResponse.java and PublicCertificateResponse.java.
  Endpoints: /property/certificate/content/property/{id}, /property/certificate/verify/{no}?code=,
  admin /property/search-index/rebuild.
- npv-search-service: service/SearchService.java holds SEARCHABLE_FIELDS and the exact
  certificateNo.keyword filter; service/PaidSearchService.java owns one-purchase-one-search;
  model/IssuedSearch.java stores the criteria including certificateNumber; api/SearchApi.java
  gates index writes on admin or the X-NPV-Index-Token service token.
- frontend/npv-web: components/certificate-of-submission/ (certificate document plus
  dependency-free Code 39 barcode.tsx), pages/verify-certificate/ (public check),
  pages/dashboard/data-portal/components/paid-search.tsx (keyword and certificate filter),
  services/property.ts and services/search.ts for the matching calls.

## Stored files and maps
Delivery: backend/npv-file-service FileUploadApi (/files/upload, /files/download-link) and
FileStorageService (signs links); backend/cdn-service SignedDownloadApi (serves signed links,
declares content type and inline disposition), config/SecurityConfig (frame-ancestors) and
config/ResourceWebConfig (CORS). Frontend: components/stored-image.tsx (useStoredFileUrl,
StoredImage) in both apps, components/stored-pdf.tsx (customer),
components/file-preview-dialog.tsx (admin, images and PDFs in page).
Maps: config/maps.ts in both apps; customer
pages/dashboard/assets/view-asset/components/map-view.tsx and
pages/dashboard/data-portal/components/overlap-{alert,map}-modal.tsx (also used by create-asset
and resubmit-documents); admin components/property-map.tsx with types/google-maps.d.ts.
Backend overlaps: PropertyApi /{id}/overlaps, PropertyService.findPropertyOverlaps,
api/response/PropertyOverlapResponse, repo/GeomData.findOverlapping.

## Agent tooling
agent-knowledge/: audit, measurements, launchers. .agent-tools/: local binaries,
venv and caches (ignored). .agents/skills/codex-token-optimizer/: pinned skill.
