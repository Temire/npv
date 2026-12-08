# Verified architecture

## Frontends
Both frontend package manifests declare React 18, TypeScript 5, Vite 5,
React Router 6, MUI 5, Axios and TanStack React Query. Scripts: dev, build, lint,
preview. Build: tsc && vite build. Customer src/main.tsx mounts App inside Router,
ThemeProvider and GlobalProvider.

## Backend
Nine independent Maven module directories exist under backend/, each with a Java
application entry point. api-gateway/pom.xml declares Java 17, Spring Boot parent,
Spring Cloud Gateway, OAuth2 resource server, Actuator and Resilience4j.

## Notification flow (verified at runtime 2026-12-02)
npv-notification-service on 8596 owns transactional email and one-time passcodes.
Endpoints under /api/v1/notifications: send (multi-channel, legacy contract),
send-email, send-otp, verify-otp. Passcodes live in MySQL schema
npv_notification_service, table one_time_passcode, stored as an HMAC-SHA256 of the
code with a configured pepper; one live code per email+purpose, with expiry,
single use, a resend interval and an attempt cap.
Callers: npv-document-service (property approval mail), npv-authorization-server
RecoveryMailer (recovery codes), npv-user-service (welcome, password reset,
password-change notice, support mail and the OTP workflow).
Password recovery keeps its own challenge/proof state in npv-authorization-server
(password_recovery) and uses the notification service only for delivery.
SMS is declared in the request contract but not implemented.

## Evidence boundary
Verified from manifests and customer bootstrap, not a deployed system. Database,
service routing and event flows remain unverified; inspect relevant modules only.
