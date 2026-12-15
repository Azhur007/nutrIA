# Security

🇧🇷 [Português](SECURITY.md) | 🇺🇸 **English**

## Reporting a vulnerability

Do not open a public issue. Use the repository's **Security → Report a vulnerability** tab (GitHub Private Vulnerability Reporting) or send an e-mail to the maintainer. Include steps to reproduce and the impact.

## What the project already does

| Area | Control |
|---|---|
| Authentication | Passwords with BCrypt (cost 12); comparison against a dummy hash so it does not reveal whether the e-mail exists; generic message "E-mail ou senha inválidos." ("Invalid e-mail or password.") |
| Session | `NUTRIA_SESSION` cookie HttpOnly, SameSite=Strict, `Secure` in production; session ID rotated at login; at most 5 simultaneous sessions |
| CSRF | Double token (`XSRF-TOKEN` + `X-XSRF-TOKEN`) on every write method |
| Brute force | Limit per e-mail and per IP on login (5/20 in 15 min), on password recovery (silent, without revealing the limit) and on password change. The front-end discards `X-Forwarded-For`/`X-Real-IP` sent by the client, so the IP cannot be forged to bypass the limit |
| Authorization | Separate roles (`/api/profissional/**`, `/api/paciente/**`), `anyRequest().denyAll()`; every access by a professional to a patient goes through a link check (anti-IDOR, 404 response) |
| First access / recovery | Single-use UUID token, valid for up to 2 days, consumed atomically |
| Data | Parameterized SQL only; `LIKE` escaping; CPF (Brazilian taxpayer ID) validated (check digits) and masked on the professional's screen; deletion is always logical (soft delete) |
| Database | Two users: `nutria_migrator` (schema owner, runs Flyway) and `nutria_app` (only SELECT/INSERT/UPDATE and EXECUTE; no DELETE or DDL) |
| Photo upload | Signature check (JPEG/PNG), dimension limit, downscaling on decode (anti decompression bomb), re-encoding to JPEG (removes EXIF), UUID name, path confined to the storage folder; photos are only served by an authenticated endpoint with `no-store` |
| Front-end | CSP with a per-request nonce and `strict-dynamic`, `X-Frame-Options: DENY`, `Referrer-Policy: no-referrer`, HSTS, Permissions-Policy; no `dangerouslySetInnerHTML` (lint rule set as error); path validation on every API call |
| Calculation service (ia-service) | Internal key compared in constant time, body limited to 4 KB, extra fields forbidden, automatic documentation disabled, no port exposed to the host |
| Containers | Non-root user, `cap_drop: ALL`, `no-new-privileges`, read-only file system where possible; database port only on `127.0.0.1` |
| Errors | No stack traces or internal details in responses |
| Availability | Body limited to 32 MB also in the Next.js proxy (same limit as the API) and a 15 s connection timeout in Tomcat, so large uploads do not hold connections |

## Before going to production

1. Leave `SPRING_PROFILES_ACTIVE` empty: the `dev` profile loads demo data (public password `Nutria@2026`) and writes e-mail links to the log.
2. Use HTTPS and `COOKIE_SECURE=true`.
3. Generate random passwords and `IA_CHAVE` (`openssl rand -base64 32`). Never commit the `.env`.
4. Configure real SMTP (`MAIL_*`).
5. Behind a reverse proxy (nginx etc.) that rewrites `X-Forwarded-For` with the real IP, set `CONFIAR_PROXY_REVERSO=true`. Without it, every request arrives with the proxy's IP and the per-IP limit applies to everyone together.
6. The attempt limiter is in memory, per instance. With more than one API instance, move it to Redis or to the database.
7. Put a reverse proxy with TLS and a request size limit in front of the front-end.
8. Make encrypted backups of the database volume and the photos folder (health data: LGPD, art. 11).
9. Review data retention and deletion according to the consent form.

## Known issues / to do

- The per-e-mail lock after 5 wrong attempts can also be used to lock someone else's account for 15 minutes. This is the usual trade-off against brute force; a CAPTCHA after 3 errors would reduce this effect.
- Two-factor authentication for the professional.
- Audit trail (who accessed which patient).
- Additional database constraints (for example `CHECK` on measurements) were not applied because the official schema cannot be changed without approval.
