# OpenBao first-time setup — simple operator walkthrough

This is the short version of [openbao-operations.md](openbao-operations.md). It needs
only your normal MobaXterm SSH terminal: no browser, no SSH tunnel, no certificate
download. Three commands, about five minutes.

OpenBao is already installed and running on the VPS. It is "sealed", which means it
is locked and cannot store or hand out anything yet. Only you can unlock it, because
only you may hold the unlock keys. That is the entire purpose of these steps.

Before you start, have your password manager open. You will be shown four secrets
once and never again.

## Step 0 — open a terminal on the VPS

Connect with MobaXterm exactly as you normally do, then run:

```sh
cd /opt/npv/infrastructure
```

Important: turn MobaXterm session logging OFF for this session if you use it. Step 1
prints secrets to the screen, and you do not want them written to a log file on your
workstation.

## Step 1 — create the keys (run once, ever)

```sh
sudo docker compose exec openbao bao operator init -key-shares=3 -key-threshold=2
```

This prints **3 unseal keys** and **1 initial root token**.

Do this now, before running anything else:

1. Copy all four values into your password manager as four separate entries.
2. Double-check you can read them back from the password manager.
3. Clear the terminal scrollback (MobaXterm: right-click the terminal, "Clear
   Scrollback", or press `Ctrl+L` then close and reopen the tab).

These values exist nowhere else. If you lose them, every secret stored in OpenBao is
unrecoverable and the whole thing must be rebuilt from scratch. Never paste them into
Paperclip, a task comment, a chat message, a file on the VPS, or to me.

"3 keys, threshold 2" means unlocking needs any 2 of the 3 keys. The third is your
spare in case one is lost.

## Step 2 — unlock it (run twice)

```sh
sudo docker compose exec openbao bao operator unseal
```

It asks for a key and hides what you type — paste one unseal key and press Enter.

Then run the **exact same command a second time** and paste a **different** unseal
key. Two different keys are required; the same key twice will not work.

After the second one, confirm it worked:

```sh
sudo docker compose exec openbao bao status
```

You want to see `Initialized  true` and `Sealed  false`. If `Sealed` still says
`true`, run the unseal command again with another key.

## Step 3 — set up the NPV structure

```sh
sudo python3 /opt/npv/scripts/provision/bootstrap-openbao.py
```

It asks for the root token at a hidden prompt — paste the initial root token from
Step 1 and press Enter. The script does not save or print it.

Success looks like:

```
KV v2, service AppRoles and restricted provisioning token prepared.
Recovery keys and root token must remain in your external vault.
```

If it instead prints `Bootstrap failed`, the usual cause is that OpenBao is still
sealed (redo Step 2) or the token was pasted incompletely (retry Step 3).

## Step 4 — tell the task it is done

Reply on PARAAAA-14 with just the fact that it succeeded, for example:

> OpenBao initialized, keys stored in my password manager, unsealed, bootstrap script
> ran successfully.

**Do not include any key or token in your reply.** I do not need them and must not
receive them. That reply is all I need to continue with the database credentials and
the remaining validation.

## Afterwards: whenever the server reboots

A reboot re-locks OpenBao. Nothing is lost, but it must be unsealed again, and
applications correctly refuse to start until it is:

```sh
cd /opt/npv/infrastructure
sudo docker compose exec openbao bao operator unseal   # run twice, 2 different keys
```

Runtime secret files under `/run/npv-secrets` are deliberately erased by a reboot and
are recreated after unsealing. Never store unseal keys on the VPS.

For AppRole details, token lifetimes, revocation, rotation and audit retention, see
[openbao-operations.md](openbao-operations.md).
