# SWAGGA LAB 2.3 — AlphaBeat ID QA

Optional account linking; local mixing remains available without login. No telemetry or audio upload for account linking.

## OAuth client registration (required)
In the AlphaBeat ID Supabase project register a dedicated **public** OAuth client named AlphaBeat SWAGGA LAB, token endpoint authentication method none, authorization_code grant, exact redirect URI https://os.alphabeatworld.com/swagga/oauth/callback. Never reuse the Studio client or distribute a client secret. Publish Android Digital Asset Links at /.well-known/assetlinks.json for package com.alphabeat.daw.swaggalab with the actual release signing certificate SHA-256; verify domain ownership and routing before enabling. Pass the public client ID as Gradle property SWAGGA_OAUTH_CLIENT_ID. An unconfigured build must fail closed for login, not for offline mixing.

Use external browser, authorization code with PKCE S256, random state, one-time callback and 10-minute maximum pending authorization. Exchange over HTTPS. Request minimal scope. A backend must verify the access token signature, issuer, audience, expiry, user identity and dedicated client_id claim, then write one row per user to alphabeat_swagga_memberships using a trusted backend; never permit anonymous writes or accept a client-supplied user ID. Return only link status. Do not retain tokens if account linking alone is needed. Provide an authenticated unlink path before release.

## Dashboard
Count unique verified linked accounts separately from GitHub downloads; zero linked accounts is not zero users. The administrator-only counter already exists in the AlphaBeat ID QA branch.

## Release gates
Register client and verify redirect allowlist, consent UI and token claims. Test wrong state, expired/replayed code, cancelled login, offline mixing, duplicate link, non-SWAGGA token rejection, account deletion/unlink, admin-only counts, signed APK upgrade from 2.2.1. No live release before end-to-end testing.
