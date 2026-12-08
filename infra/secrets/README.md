# NPV secrets: provider-agnostic by construction

The requirement this is built to satisfy: **we must be able to replace OpenBao with
any alternative without incident.**

That is not achieved by picking a popular provider. It is achieved by making sure
no application code, dependency or configuration file ever names one.

## The shape of it

```
   provider (OpenBao, Vault, AWS, Azure, GCP, SOPS, k8s, a plain env var ...)
        |
        |  one adapter per provider  --  providers/<name>.ps1
        v
   materialize.ps1  ----- reads -----> manifest.json   (provider-neutral contract)
        |
        |  writes one file per Spring property
        v
   <NPV_SECRETS_DIR>/app.cdn.link-signing-secret
        |
        |  Spring Boot's built-in "configtree" config import
        v
   the service, which has no idea any of the above happened
```

Only the top box is provider-specific, and it runs **outside** the application.

## What each piece is

| File | Role |
| --- | --- |
| `manifest.json` | The contract. For every service: which logical secret ids it needs, and which Spring property each one feeds. Names no provider. |
| `materialize.ps1` | The only provider-aware step. Asks an adapter for values, writes the config-tree directory. Writes nothing else and prints no value. |
| `providers/openbao.ps1` | Adapter for OpenBao, and for HashiCorp Vault unchanged - they share the HTTP API. AppRole auth. |
| `providers/env.ps1` | Adapter for "no provider at all". What the repo did before, reachable through the same contract. The default. |
| `providers/file.ps1` | Adapter for anything that can put a secret on disk. See below; this is the one that makes most migrations a non-event. |
| `../openbao/` | The OpenBao instance itself: compose file, config, layout, admin script. Provider-specific by definition, and quarantined here. |

## Why this mechanism and not a secrets-manager client library

The first attempt added `spring-cloud-starter-vault-config` to a service. It was
removed, for three separate reasons, each sufficient on its own:

1. **It is the lock-in.** A Vault-shaped client in every pom, with
   Vault-shaped keys in every `application.yml`, means switching provider is a
   nine-service code change - exactly the incident to be avoided.
2. **It is not inert.** It auto-configures on classpath presence alone, defaults
   to TOKEN authentication, and fails context start-up with *"Cannot create
   authentication mechanism for TOKEN"* for anyone with no Vault running. It
   needed an explicit `enabled: false` just to keep the service bootable.
3. **It does not fit this repository.** Spring Boot here spans 3.1.6 to 4.0.1.
   One Spring Cloud release train does not cover that range, so
   notification-service on Boot 4 would have needed a different version from the
   other eight. `spring.config.import: configtree:` is core Spring Boot and
   behaves the same in every one of those versions, so that problem disappears
   rather than being managed.

The service-side cost of all this is **one line** of `application.yml` and **zero**
dependencies.

## The service side, in full

```yaml
spring:
  config:
    import: optional:configtree:${NPV_SECRETS_DIR:${user.home}/.npv/secrets/<service>}/
```

That is the entire integration. Notes that matter:

- `optional:` means a developer or a CI job with no provider still starts, falling
  back to the `${...}` defaults already in `application.yml`.
- Imported values take precedence over the file that imports them, so a
  materialized secret beats the fallback.
- A **per-service** directory, not one shared one. cdn-service has no business
  being able to read another service's database password off the disk.
- Do not pass a secret as a command-line argument. It lands in the process list
  for anyone with Task Manager. `.local-run/start-cdn-service.ps1` used to do
  this and no longer does.

## Switching provider

**Case 1 - the new provider can write a file or set an environment variable.**
No new code at all. Point `providers/file.ps1` at what it produces:

```powershell
$env:NPV_SECRETS_SOURCE = "C:\path\to\provider\output"   # dir or dotenv file
./materialize.ps1 -Service cdn-service -Provider file
```

This covers OpenBao/Vault Agent templates, Kubernetes secret volumes and the
Secrets Store CSI driver, Docker `/run/secrets`, AWS Secrets Manager, Azure Key
Vault and Google Secret Manager (all three have CSI providers and CLIs), SOPS,
age, 1Password, Infisical and Doppler. In practice this is most migrations.

**Case 2 - you want the provider's API called directly.** Write
`providers/<name>.ps1` defining one function:

```powershell
function Resolve-NpvSecrets {
    param([string]$Service, [string[]]$Ids)
    # return a hashtable: id -> value
}
```

Add it to `manifest.json` under `providers`. Then
`./materialize.ps1 -Service <svc> -Provider <name>`. `providers/openbao.ps1` is
about 120 lines including its comments and error handling; a new adapter is a
morning's work, not a project.

**Either way: no service is rebuilt, no pom changes, no `application.yml` changes,
no application redeploy.**

A test enforces this. `SecretsConfigTreeTest.doesNotDependOnAnySecretsManagerClient`
fails if a Vault, AWS or Azure secrets client ever reappears on the classpath.

## Changing a secret without restarting the service

Spring reads the config-tree directory **once**, while the context is built, and
`@Value` captures each value at injection time. So re-running `materialize.ps1`
against a running service rewrites the files and changes nothing else: the
service keeps using what it started with.

Spring Cloud's answer to this is `/actuator/refresh` plus `@RefreshScope`. We do
not have it - it comes from the Vault client that was removed as lock-in - so
there is a small core-Spring replacement instead, with no dependency:

```powershell
./reload.ps1 -Service cdn-service -Provider openbao      # materialize, then reload
./reload.ps1 -Service cdn-service -ReloadOnly            # reload what is already on disk
```

That is `POST /internal/secrets/reload` on the service, which re-reads the
directory and swaps in whatever changed. The response names each property and
whether it rotated. It never contains a value.

**Where it is implemented.** `cdn-service` (verifies signed links) and
`npv-file-service` (signs them) - the pair that shares
`app.cdn.link-signing-secret`. A signed link lives at most 600 seconds, which is
what makes this secret safe to swap under live traffic.

**Three properties worth knowing, because they are what stop a rotation becoming
an outage:**

- **The retired secret stays acceptable for a grace window**
  (`app.secrets.reload-grace-seconds`, default 600) on the verifying side only.
  Links already handed to a browser were signed with the old secret; dropping it
  the instant a new one arrives would 404 every one of them. The signing side
  always signs with the new secret, so the old one really does retire when the
  window closes. **Set the window at least as long as the lifetime of whatever
  the secret signs** - here, `app.cdn.link-ttl-seconds`.
- **A reload is all-or-nothing.** Every declared property is read and validated
  before any is applied, so a provider that half-wrote the directory leaves the
  service on its previous working values. A refused reload answers **422** and
  says which property was at fault. Treat that as a failed rotation: the service
  is still running, but on the old secret.
- **Rotate the signing and verifying service in either order, but within the
  window.** Both must be reloaded; neither order breaks.

**Who may call it.** Rotation is an operator action on the host, run at the
moment the materializer writes, so there is no user token to authenticate with.
The endpoint therefore checks the connection itself and answers 404 - not 403 -
to everything else:

1. the socket's remote address must be loopback, read from the socket, never
   from a header; and
2. the request must carry no proxy header (`X-Forwarded-For` and friends).
   This is not optional nicety: the api-gateway route `Path=/file/**` rewrites
   straight to file-service's root, and nginx fronts these services on the
   deployed host, so a request from the internet arrives over loopback from a
   same-host proxy. A direct operator call carries no such header and a caller
   cannot remove one a proxy added.

Optionally set `app.secrets.reload-token` (materialize it like any other secret,
or pass `NPV_SECRETS_RELOAD_TOKEN`) and the endpoint additionally requires that
value in `X-Npv-Secrets-Reload`, compared in constant time. Off by default so
that adopting reload requires generating nothing. Turn it on where a same-host
proxy is in play.

**What is deliberately not reloadable.** The JWT signing key, the OTP pepper and
the certificate stamping key. A grace window is the wrong tool for those: issued
JWTs and stamped certificates outlive any window worth having, so they need key
*versioning* instead - the verifier must know which key signed a given artefact.
That is the next section.

## Rotating a key that signs something that outlives it

Three of the four signing keys cannot be replaced in place. Not because of how
they are delivered, but because something durable was signed with them:

| Key | What was signed with it | Why replacement breaks it |
| --- | --- | --- |
| `security.jwt.secret-key` | every access token in circulation | replacing it signs every user out at once |
| `notification.otp.secret` | the HMAC of every live passcode | a code already emailed stops verifying, and the holder cannot tell that from typing it wrong |
| `certificate.signing-key` | the stamp on every certificate ever issued | **permanent**: a printed, barcoded certificate cannot be reissued, because nobody knows who holds it |

So these are **versioned, not replaced**. Each artefact records which key it was
made with - a JWT in its own `kid` header, a passcode row in `key_id`, a
certificate in `stamp_key_id` - and verification uses *that* key. Rotation means
**adding** a key and pointing new issuance at it. Nothing already issued changes
meaning, and nothing is verified against a key it was not signed with.

The implementations are `JwtKeyring`, `OtpProperties` and `CertificateStampKeys`;
each class comments its own constraints.

**Nothing has to change to deploy any of this.** With no keyring configured, the
single existing key is filed under the legacy id (`v1`), which is also the active
id, and an artefact with no recorded id is verified under exactly that key. The
mechanism is inert until you declare a version.

### How a rotation is delivered, provider-neutrally

A keyring is a *map* of properties rather than a single one, so the contract
carries it. In `manifest.json`, give the secret a version and an active version:

```json
"NPV_JWT_SECRET": {
  "id": "shared/jwt/NPV_JWT_SECRET",
  "versioned": true,
  "versions": { "v2": "shared/jwt/NPV_JWT_SECRET_V2" },
  "activeVersion": "v2"
}
```

`v2`'s value is resolved from its own logical id, so put the new value in the
provider at that path first. **No adapter changes** - a key version is just
another id to resolve - which is why this does not cost provider agnosticism.
`materialize.ps1` then writes `security.jwt.secret-keys.v2` alongside the
existing `security.jwt.secret-key`, and writes the active-version selector only
for the service that actually signs.

### The order, which is the part that matters

For the JWT key, done backwards, every verifier rejects every new token:

1. Put the new value in the provider under its new id. Declare it in
   `manifest.json` with `activeVersion` still unchanged.
2. `materialize.ps1` for **every** service, and restart or reload each one.
   Confirm each holds the new key before continuing - at this point nothing
   uses it, so there is nothing to break.
3. Only now set `activeVersion` to the new id and materialize the
   authorization server again. New sign-ins get the new key; everyone already
   signed in is unaffected.
4. Leave the old key in place. Remove it only after the longest possible session
   has elapsed - renewal re-verifies an expired access token's signature, so
   dropping its key ends that session early. With the shipped
   `absolute-timeout` of 12h and a 30-day remembered session, that is **30 days**.

The OTP pepper is the same sequence, but the wait is only one
`notification.otp.time-to-live` (10 minutes), because nothing it hashed outlives
its expiry. It is the only one of the three with a genuine end.

**The certificate key is different and needs saying plainly: never remove a
retired stamp key.** It is not a secret you are finished with, it is the only
verification material for certificates that are already in people's hands. A
dropped key makes those certificates fail verification forever. The code refuses
to re-derive a stamp under a different key for exactly this reason - that would
be a certificate verifying against a stamp it was never issued with, which is
the forgery the stamp exists to prevent.

### Checking a rotation worked

`materialize.ps1 -Check` validates the manifest without contacting a provider,
and refuses an `activeVersion` that is not in the versions list - materializing
that would stop the service signing. After materializing, the written file names
are the keyring: a verifier should show `secret-keys.<new>` *and* the old key,
and no `active-key-id`.

## What provider agnosticism does *not* buy you

Stated plainly, because the gap is where the "incident" would actually come from:

- **Dynamic database credentials are a provider capability, not a contract.**
  Built as an optional capability with static fallback; see the next section for
  how, and for the lease problem it brings with it.
- **Secrets still land in plaintext on local disk** for the lifetime of the
  process. `materialize.ps1` restricts the directory to the current account, but
  this moves the storage problem, it does not remove it. In a container the
  directory should be a `tmpfs`.
- **Audit trails, lease semantics and rotation APIs differ between providers.**
  The *delivery* of a secret is portable. "Who read this secret when" is not.
- **A build-time value can never be protected by any of this.**
  `VITE_GOOGLE_MAPS_KEY` is substituted into the shipped JavaScript bundle and is
  readable by anyone who loads the site. No secrets manager of any brand changes
  that; only Google-side domain restriction and rotation do.
- **A secret whose value contains `${`** would be re-read as a Spring placeholder.
  None of the current fifteen do. Worth knowing before generating a new one.

## Dynamic database credentials (optional, off by default)

OpenBao and Vault can create a database user on demand, hand it out with a lease,
and remove it when the lease ends. Most alternatives cannot. So this is wired as
a **capability of the adapter**, not part of the contract:

```powershell
./materialize.ps1 -Service npv-document-service -Provider openbao -DynamicDatabase
```

With the flag, the adapter is asked for a credential and the issued username and
password are written to `spring.datasource.username` and
`spring.datasource.password`, replacing the static password. Without the flag -
the default - the static password is materialized exactly as before.

**What that buys for provider independence.** An adapter that does not define
`Resolve-NpvDynamicDatabase` is not broken. Asking for the flag anyway gets a
refusal that names the fallback, and nothing is written:

```
Provider 'env' does not implement dynamic database credentials. This is a
provider capability, not part of the contract: omit -DynamicDatabase to use the
static database password, which is the designed fallback [...]
```

So leaving OpenBao for a provider without this loses a feature and changes one
command-line flag. It does not break start-up, and it needs no application
change - the service reads two ordinary Spring properties either way.

**The lease, which is the real cost and the reason this is off by default.**
A dynamic credential expires, and when it does *the database user is removed*.
A running service holds pooled connections that keep working, so nothing appears
wrong - until the pool opens a new connection and cannot authenticate. There is
no application-side renewal here, so one of these must be true:

- the role's TTL exceeds the service's expected uptime, or
- the service is re-materialized and restarted before the lease ends.

`materialize.ps1` prints the lease duration and this warning every time it
issues one. It prints no username and no password.

**Before it can be switched on** the provider needs its database secrets engine
enabled, with a role named after each service (`npv-document-service` and so on)
and a connection whose own credentials may create and drop users. That is
instance configuration, not repository configuration, so it lives with the
OpenBao deployment rather than here. Note what enabling it means in practice: it
**creates real database users and generates credential values**, so it is a
decision to take deliberately rather than a flag to flip while testing.

The six services that hold a database password declare the capability in
`manifest.json`; `cdn-service`, `npv-file-service` and `api-gateway` have no
database and declare none.

## Operating it locally

```powershell
# OpenBao itself (first time, and after a host restart)
../openbao/scripts/openbao-admin.ps1 up
../openbao/scripts/openbao-admin.ps1 verify          # key names and presence only

# materialize for a service
./materialize.ps1 -Service cdn-service -Provider openbao
./materialize.ps1 -Service cdn-service -Check        # validate manifest, contact nothing
./materialize.ps1 -Service cdn-service -Clear        # remove the directory again
```

`materialize.ps1` refuses to write a partial directory: if the provider cannot
supply every declared secret, it writes none of them, rather than letting a
service start with one silently missing.

No secret value appears in this repository, in `manifest.json`, in any log this
produces, or in any command line it runs.
