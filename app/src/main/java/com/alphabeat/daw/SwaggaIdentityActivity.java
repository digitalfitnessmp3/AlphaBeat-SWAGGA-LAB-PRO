package com.alphabeat.daw;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.widget.Toast;
import org.json.JSONObject;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;

/** QA only: optional account linking, no token persistence or background telemetry. */
public final class SwaggaIdentityActivity extends Activity {
    private static final String BASE = "https://zibsxuveoekuenppgkah.supabase.co";
    private static final String REDIRECT = "https://os.alphabeatworld.com/swagga/oauth/callback";
    private static final String PREFS = "swagga_oauth_pending";
    private static final long TTL = 10 * 60 * 1000L;
    private static final SecureRandom RANDOM = new SecureRandom();

    static void start(Activity activity, boolean unlink) {
        String client = BuildConfig.SWAGGA_OAUTH_CLIENT_ID;
        if (!client.matches("[0-9a-fA-F-]{36}")) {
            Toast.makeText(activity, "AlphaBeat ID: client OAuth QA non configurato", Toast.LENGTH_LONG).show();
            return;
        }
        try {
            String state = random(), verifier = random();
            String challenge = encode(MessageDigest.getInstance("SHA-256").digest(verifier.getBytes(StandardCharsets.US_ASCII)));
            SharedPreferences p = activity.getSharedPreferences(PREFS, MODE_PRIVATE);
            if (!p.edit().clear().putString("state", state).putString("verifier", verifier)
                    .putBoolean("unlink", unlink).putLong("created", System.currentTimeMillis()).commit())
                throw new IllegalStateException();
            Uri uri = Uri.parse(BASE + "/auth/v1/oauth/authorize").buildUpon()
                    .appendQueryParameter("response_type", "code").appendQueryParameter("client_id", client)
                    .appendQueryParameter("redirect_uri", REDIRECT).appendQueryParameter("scope", "openid")
                    .appendQueryParameter("state", state).appendQueryParameter("code_challenge", challenge)
                    .appendQueryParameter("code_challenge_method", "S256").build();
            activity.startActivity(new Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE));
        } catch (Exception e) {
            activity.getSharedPreferences(PREFS, MODE_PRIVATE).edit().clear().apply();
            Toast.makeText(activity, "Impossibile aprire AlphaBeat ID", Toast.LENGTH_LONG).show();
        }
    }

    private static String random() { byte[] b = new byte[32]; RANDOM.nextBytes(b); return encode(b); }
    private static String encode(byte[] b) { return Base64.encodeToString(b, Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING); }

    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        Uri uri = getIntent().getData();
        SharedPreferences p = getSharedPreferences(PREFS, MODE_PRIVATE);
        String expected = p.getString("state", ""), verifier = p.getString("verifier", "");
        long age = System.currentTimeMillis() - p.getLong("created", 0);
        if (uri == null || !"https".equals(uri.getScheme()) || !"os.alphabeatworld.com".equals(uri.getHost())
                || uri.getPort() != -1 || !"/swagga/oauth/callback".equals(uri.getEncodedPath())
                || uri.getFragment() != null || uri.getUserInfo() != null) { done("Callback non valido"); return; }
        String state = uri.getQueryParameter("state");
        if (expected.isEmpty() || state == null || !MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), state.getBytes(StandardCharsets.UTF_8))) {
            done("Richiesta AlphaBeat ID non valida"); return;
        }
        boolean unlink = p.getBoolean("unlink", false);
        if (!p.edit().clear().commit()) { done("Impossibile completare la richiesta"); return; }
        String code = uri.getQueryParameter("code");
        if (age < 0 || age > TTL || verifier.isEmpty() || code == null || code.isEmpty() || uri.getQueryParameter("error") != null) {
            done("Accesso annullato o scaduto"); return;
        }
        new Thread(() -> {
            try {
                String form = new Uri.Builder().appendQueryParameter("grant_type", "authorization_code")
                        .appendQueryParameter("client_id", BuildConfig.SWAGGA_OAUTH_CLIENT_ID)
                        .appendQueryParameter("redirect_uri", REDIRECT).appendQueryParameter("code", code)
                        .appendQueryParameter("code_verifier", verifier).build().getEncodedQuery();
                JSONObject tokens = post(BASE + "/auth/v1/oauth/token", "application/x-www-form-urlencoded", form, null);
                String token = tokens.getString("access_token");
                JSONObject result = post(BASE + "/functions/v1/swagga-account-link", "application/json",
                        new JSONObject().put("action", unlink ? "unlink" : "link").toString(), token);
                if (!result.optBoolean("ok") || result.optBoolean("linked", unlink) == unlink) throw new IllegalStateException();
                runOnUiThread(() -> done(unlink ? "Account SWAGGA scollegato" : "AlphaBeat ID collegato a SWAGGA"));
            } catch (Exception e) { runOnUiThread(() -> done("Collegamento non completato. Riprova.")); }
        }, "swagga-oauth").start();
    }

    private static JSONObject post(String url, String type, String body, String bearer) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        try {
            c.setInstanceFollowRedirects(false); c.setConnectTimeout(15000); c.setReadTimeout(15000);
            c.setRequestMethod("POST"); c.setDoOutput(true); c.setRequestProperty("Content-Type", type);
            c.setRequestProperty("Accept", "application/json");
            if (bearer != null) c.setRequestProperty("Authorization", "Bearer " + bearer);
            try (java.io.OutputStream out = c.getOutputStream()) { out.write(body.getBytes(StandardCharsets.UTF_8)); }
            if (c.getResponseCode() < 200 || c.getResponseCode() >= 300) throw new IllegalStateException();
            try (InputStream in = c.getInputStream(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                byte[] b = new byte[4096]; int n; while ((n = in.read(b)) != -1) { if (out.size() + n > 131072) throw new IllegalStateException(); out.write(b, 0, n); }
                return new JSONObject(new String(out.toByteArray(), StandardCharsets.UTF_8));
            }
        } finally { c.disconnect(); }
    }

    private void done(String message) { Toast.makeText(this, message, Toast.LENGTH_LONG).show(); finish(); }
}
