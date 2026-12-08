#!/usr/bin/env node
/*
 * Builds infra/openbao/.local/secrets.env from the values this checkout is
 * already running on, so the OpenBao instance can be seeded without anyone
 * retyping, pasting or inventing a secret.
 *
 * The Board deferred rotation of the already-exposed values, so this
 * deliberately carries the CURRENT values across rather than generating new
 * ones. Nothing here rotates anything.
 *
 * No value is ever printed. Output is: key name, where it was found, and the
 * value's length and shape. The written file is git-ignored.
 *
 * Resolution order per key:
 *   1. the process environment (what a running service would actually use)
 *   2. a literal in the local application.yml
 *   3. the ${VAR:default} fallback baked into the local application.yml
 *
 * Usage: node harvest-local-secrets.cjs [--out <path>]
 */
'use strict';

const fs = require('fs');
const path = require('path');

const REPO = path.resolve(__dirname, '..', '..', '..');
const BACKEND = path.join(REPO, 'backend');

const argv = process.argv.slice(2);
const outIdx = argv.findIndex((a) => a === '--out' || a === '-o');
const OUT =
  outIdx >= 0 && argv[outIdx + 1]
    ? path.resolve(argv[outIdx + 1])
    : path.join(__dirname, '..', '.local', 'secrets.env');

/* ------------------------------------------------------------------ *
 * Minimal, dependency-free reader for a scalar at a nested key path.
 * These files are plain nested maps; block scalars are skipped so a
 * multi-line HTML template cannot be mistaken for nested keys.
 * ------------------------------------------------------------------ */
function readScalar(file, keyPath) {
  if (!fs.existsSync(file)) return null;
  const lines = fs.readFileSync(file, 'utf8').split(/\r?\n/);

  let depth = 0; // how many segments of keyPath are currently matched
  let matchedIndent = [-1]; // indentation at which each matched segment sat
  let blockIndent = null; // inside a |/> block scalar

  for (const raw of lines) {
    if (!raw.trim() || /^\s*#/.test(raw)) continue;
    const indent = raw.match(/^ */)[0].length;

    if (blockIndent !== null) {
      if (indent > blockIndent) continue; // still inside the block scalar
      blockIndent = null;
    }

    const m = raw.match(/^(\s*)([A-Za-z0-9_.\-$]+):\s*(.*)$/);
    if (!m) continue;
    const key = m[2];
    const value = m[3];

    // Leaving the subtree we had matched into.
    while (depth > 0 && indent <= matchedIndent[depth]) {
      depth -= 1;
      matchedIndent.pop();
    }

    if (key !== keyPath[depth]) {
      if (value === '|' || value === '>' || value === '|-' || value === '>-') blockIndent = indent;
      continue;
    }

    if (depth === keyPath.length - 1) {
      if (value === '' || value === '|' || value === '>') return null; // not a scalar
      return stripQuotes(value.replace(/\s+#.*$/, '').trim());
    }

    depth += 1;
    matchedIndent.push(indent);
  }
  return null;
}

function stripQuotes(v) {
  if (v.length >= 2 && ((v[0] === '"' && v.endsWith('"')) || (v[0] === "'" && v.endsWith("'")))) {
    return v.slice(1, -1);
  }
  return v;
}

/* Split `${VAR:default}` into its default, if that is the whole value. */
function placeholderDefault(v) {
  if (typeof v !== 'string') return null;
  const m = v.match(/^\$\{([A-Za-z0-9_]+):([\s\S]*)\}$/);
  return m ? m[2] : null;
}
function isBarePlaceholder(v) {
  return typeof v === 'string' && /^\$\{[A-Za-z0-9_]+\}$/.test(v);
}

const yml = (svc) => path.join(BACKEND, svc, 'src', 'main', 'resources', 'application.yml');

const TARGETS = [
  { key: 'NPV_JWT_SECRET', file: yml('npv-authorization-server'), at: ['security', 'jwt', 'secret-key'] },
  { key: 'NPV_DB_PASSWORD', file: yml('npv-authorization-server'), at: ['spring', 'datasource', 'password'] },
  { key: 'NPV_OAUTH_CLIENT_SECRET', file: yml('npv-user-service'), at: ['springdoc', 'swagger-ui', 'oauth', 'clientSecret'] },
  { key: 'PAYMENT_API_KEY', file: yml('npv-management-service'), at: ['payment', 'api-key'] },
  { key: 'NPV_MAIL_PASSWORD', file: yml('npv-notification-service'), at: ['spring', 'mail', 'password'] },
  { key: 'NPV_OTP_SECRET', file: yml('npv-notification-service'), at: ['notification', 'otp', 'secret'] },
  { key: 'NPV_INDEX_TOKEN', file: yml('npv-document-service'), at: ['search-service', 'index-token'] },
  { key: 'NPV_CERTIFICATE_SIGNING_KEY', file: yml('npv-document-service'), at: ['certificate', 'signing-key'] },
  {
    key: 'CDN_LINK_SIGNING_SECRET',
    // The local launch scripts derive this from a git-ignored file rather than
    // from configuration, so configuration has only an empty default.
    fromFile: path.join(REPO, '.local-run', 'cdn-signing-secret.local'),
    file: yml('cdn-service'),
    at: ['app', 'cdn', 'link-signing-secret'],
  },
];

function shape(v) {
  const classes = [];
  if (/[a-z]/.test(v)) classes.push('lower');
  if (/[A-Z]/.test(v)) classes.push('upper');
  if (/[0-9]/.test(v)) classes.push('digit');
  if (/[^A-Za-z0-9]/.test(v)) classes.push('symbol');
  return `len=${v.length} ${classes.join('+') || 'empty'}`;
}

const resolved = [];
const missing = [];

for (const t of TARGETS) {
  let value = null;
  let source = null;

  if (process.env[t.key] && process.env[t.key].length > 0) {
    value = process.env[t.key];
    source = 'process environment';
  }

  if (value === null && t.fromFile && fs.existsSync(t.fromFile)) {
    const fromFile = fs.readFileSync(t.fromFile, 'utf8').trim();
    if (fromFile) {
      value = fromFile;
      source = path.relative(REPO, t.fromFile).replace(/\\/g, '/');
    }
  }

  if (value === null && t.file) {
    const raw = readScalar(t.file, t.at);
    if (raw !== null && raw !== '' && !isBarePlaceholder(raw)) {
      const dflt = placeholderDefault(raw);
      if (dflt !== null) {
        if (dflt !== '') {
          value = dflt;
          source = `${path.relative(REPO, t.file).replace(/\\/g, '/')} (\${...:default})`;
        }
      } else {
        value = raw;
        source = `${path.relative(REPO, t.file).replace(/\\/g, '/')} (literal)`;
      }
    }
  }

  if (value === null) {
    missing.push(t.key);
    console.log(`${t.key.padEnd(30)} NOT FOUND - set it in the environment or add it to the output file by hand`);
  } else {
    resolved.push([t.key, value]);
    console.log(`${t.key.padEnd(30)} ${shape(value).padEnd(28)} from ${source}`);
  }
}

const dir = path.dirname(OUT);
fs.mkdirSync(dir, { recursive: true });

const header = [
  '# Generated by infra/openbao/scripts/harvest-local-secrets.cjs',
  '# CURRENT values from this checkout, carried across unrotated by Board decision.',
  '# GIT-IGNORED. Do not commit, paste into a comment, or copy into project memory.',
  '',
];
fs.writeFileSync(OUT, header.concat(resolved.map(([k, v]) => `${k}=${v}`)).join('\n') + '\n', {
  encoding: 'utf8',
  mode: 0o600,
});

console.log('');
console.log(`Wrote ${resolved.length} key(s) to ${OUT}`);
if (missing.length) {
  console.log(`Missing ${missing.length}: ${missing.join(', ')}`);
  process.exitCode = 1;
}
