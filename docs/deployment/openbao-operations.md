# OpenBao operator custody and operations

Staging runs OpenBao 2.7.3 with Raft, TLS, declarative audit logging and persistent
data under /opt/npv/data/openbao. The API is published only on 127.0.0.1:8200.
The container cannot swap; host swap uses a random ephemeral encryption key.
Initialization and unsealing are reserved for the operator. Never post recovery
keys or tokens in Paperclip, shell arguments or repository files.

For first-time setup, follow [openbao-quickstart.md](openbao-quickstart.md) instead:
it does the same thing with three commands in the normal MobaXterm SSH terminal and
needs no tunnel, certificate download or browser. The section below documents the
alternative web-UI route and the reasoning behind the custody rules.

## First initialization — operator workstation (web UI alternative)

Use the existing verified MobaXterm connection. Retrieve only the public file
`/opt/npv/configuration/tls/openbao/server.crt` via its SFTP pane. Trust that
certificate locally for the OpenBao connection. Do not download server.key.
Create a local SSH tunnel: local 8200 to remote 127.0.0.1:8200 using the existing
VPS host, username and SSH port. Open https://localhost:8200 with certificate
validation enabled. The certificate includes localhost and 127.0.0.1.

Initialize with 3 key shares and a threshold of 2. Store the resulting recovery
material directly in your encrypted workstation password vault, outside the VPS.
Keep shares under separate authorized custody where possible. Unseal using two
different shares. No initialization output should pass through the agent.

In your private SSH terminal run:

```sh
python3 /opt/npv/scripts/provision/bootstrap-openbao.py
```

Enter the root token at its hidden prompt. The script creates KV v2, nine scoped
service AppRoles and a one-hour restricted provisioning token in root-only tmpfs.
It does not persist the root token. Tell the task only that initialization,
external custody, unsealing and bootstrap succeeded. The agent can then finish
database credentials and validation without receiving recovery material.

## Restart and revocation

After OpenBao restart it is sealed. Reopen the verified SSH tunnel and enter two
shares through the trusted UI. Applications must fail closed while required
secrets are unavailable. Runtime secret files live in /run/npv-secrets and disappear
on host restart. Recreate them only after unsealing; never save unseal shares here.

Service tokens last 15 minutes with a one-hour maximum; SecretIDs expire in 24
hours and allow 10 uses. Revoke a compromised token/accessor or destroy its
AppRole SecretID through the operator UI. Rotate a service credential and verify
the replacement before revoking the old one. Revoke the initial root token after
an operator administration identity and recovery procedure have been verified;
that final identity setup is still outstanding.

Audit retention is 14 daily rotations. Offsite encrypted backup destination and
recovery-custody verification remain operator dependencies. A responding sealed
or uninitialized server is not a healthy operational secrets manager.
