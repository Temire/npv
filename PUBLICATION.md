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

Apply management migrations V20261203190000 and V20261204080000 explicitly to other existing databases before using the corresponding billing changes. Retain earlier migration/deployment requirements in each service.

Validation carried from implementation: frontend TypeScript/build and targeted lint; 80 visual comparisons; 12 review-state checks; 28 session browser checks; 14 recovery checks; 13 live renewal checks; 7 document-table checks. Earlier payment/lifecycle evidence retains its original scope and date. Publication configuration changes require environment provisioning; they were not deployed to the running local services.