ui = true
storage "raft" {
  path = "/openbao/file"
  node_id = "npv-staging-1"
}
listener "tcp" {
  address = "0.0.0.0:8200"
  tls_cert_file = "/openbao/tls/server.crt"
  tls_key_file = "/openbao/tls/server.key"
  tls_min_version = "tls12"
}
api_addr = "https://openbao:8200"
cluster_addr = "https://openbao:8201"
audit "file" {
  type = "file"
  path = "file/"
  options = {file_path = "/openbao/logs/audit.log"}
}
log_level = "info"
