# OpenBao server configuration - LOCAL DEVELOPMENT ONLY.
# TLS is off and the listener answers without a certificate. The container only
# publishes to 127.0.0.1, so this does not leave the host.
# For deployment, start from openbao.prod.hcl.example instead.

ui = true

# mlock needs a capability the container may not have, and OpenBao refuses to
# start when it cannot lock memory unless this is set. The compose file grants
# IPC_LOCK so locking still works where the platform allows it.
disable_mlock = true

# Integrated raft storage, not "file". OpenBao 2.x removed the file backend
# ("unknown storage type file"), and raft is what the deployment config uses
# too, so dev and production differ in TLS and unseal rather than in storage
# engine. Data lives in a named volume, so seeded secrets survive a restart -
# unlike -dev mode, which is in-memory and loses everything on stop.
#
# The path is /openbao/file rather than a tidier /openbao/data because the image
# entrypoint only chowns /openbao/config, /openbao/logs and /openbao/file to the
# non-root "openbao" user it runs as. A volume mounted anywhere else is owned by
# root and raft fails with "failed to open bolt file: permission denied".
storage "raft" {
  path    = "/openbao/file"
  node_id = "npv-openbao-dev"
}

listener "tcp" {
  address     = "0.0.0.0:8200"
  tls_disable = true
}

api_addr     = "http://127.0.0.1:8200"
cluster_addr = "http://127.0.0.1:8201"

# Audit device. This MUST be declared here: OpenBao 2.7 rejects enabling one
# through the API with "cannot enable audit device via API; use declarative,
# config-based audit device management instead", unlike Vault.
#
# Note the standing caveat: if OpenBao cannot write to an enabled audit device
# it stops serving requests rather than losing the audit trail. The path is
# inside the openbao-logs volume, under a directory the image already owns.
# The declarative form wants all three: the block label is not read as either
# the type or the mount path, so "type" and "path" are both required even when
# they repeat the label. Device-specific settings go in "options".
audit "file" {
  type = "file"
  path = "file/"
  options = {
    file_path = "/openbao/logs/audit.log"
  }
}

log_level = "info"
