# Publication and runtime configuration

All nine backend services and both web apps are ordinary source folders in Temire/npv. This replaces the incomplete gitlinks; no child repository checkout is required.

Provide configuration through the deployment environment. Embedded local credentials have been removed from published application.yml files:

- NPV_DB_PASSWORD: database password (set separately for each service).
- NPV_JWT_SECRET: shared JWT signing/verification key matching the existing services.
- NPV_OAUTH_CLIENT_SECRET: Swagger OAuth client secret where configured.
- PAYMENT_API_KEY: Paystack credential for management service.
- NPV_MAIL_PASSWORD: notification SMTP credential.
- NPV_OTP_SECRET: notification OTP HMAC key.
- NPV_INDEX_TOKEN: shared document/search service authorization token.
- NPV_CERTIFICATE_SIGNING_KEY: certificate stamp HMAC key.

Existing file/CDN link-signing settings remain environment-driven. Supply the same shared keys to their corresponding services. Do not commit local environment files or private keys.

## File storage, delivery and maps

File delivery requires the file service and the CDN service to agree on one storage directory and one link-signing secret. Both now read the same settings and create the directory on start, so a new environment needs no manual provisioning:

- CDN_STORAGE_DIR: shared upload directory, read by both npv-file-service and cdn-service. Defaults to `${user.home}/.npv/cdn`. Both services must resolve it to the same location; on separate hosts it must be the same shared volume.
- CDN_LINK_SIGNING_SECRET: shared signing key for download links, at least 32 characters. Must be identical in both services or every link is refused.
- CDN_PUBLIC_URL: public base URL that stored file URLs are built from. Defaults to `https://cdn.pario.ng/cdn`; set it to this deployment's CDN origin.
- CDN_ALLOWED_ORIGINS: browser origins permitted to embed a served file in a preview frame (Content-Security-Policy frame-ancestors). Defaults to the local app origins; set it to the deployed customer and admin origins.
- VITE_GOOGLE_MAPS_KEY: Google Maps browser key for both web apps, supplied at build time through the environment. It is no longer present in source. Where it is absent, the map panels state that no key is configured instead of rendering empty.

Stored file URLs are signed and expire. Clients must request a fresh link from the file service rather than linking or embedding a stored URL directly.

The Google Maps browser key that was hardcoded in two source files before this change remains exposed in this repository's history and must be rotated and restricted to the deployed domains.

Apply management migrations V20261203190000 and V20261204080000 explicitly to other existing databases before using the corresponding billing changes. Retain earlier migration/deployment requirements in each service.

Validation carried from implementation: frontend TypeScript/build and targeted lint; 80 visual comparisons; 12 review-state checks; 28 session browser checks; 14 recovery checks; 13 live renewal checks; 7 document-table checks. Earlier payment/lifecycle evidence retains its original scope and date. Publication configuration changes require environment provisioning; they were not deployed to the running local services.