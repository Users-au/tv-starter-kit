package au.users.starter.tv;

import android.net.Uri;
import android.os.SystemClock;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.StringJoiner;

import javax.net.ssl.HttpsURLConnection;

final class DeviceSignIn {
    private static final String GRANT = "urn:ietf:params:oauth:grant-type:device_code";
    private final URI issuer;
    private final String clientId;

    record Code(String text, URI verification, URI complete, String deviceCode, long expiresAt, long intervalMs) { }
    record Result(int status, JSONObject data, long retryAfterMs) { }

    DeviceSignIn(String origin, String clientId) {
        if (origin.isBlank() || clientId.isBlank()) {
            throw new IllegalArgumentException("Configure your project issuer and Device code Client ID in Gradle.");
        }
        issuer = https(origin);
        if (issuer.getQuery() != null || issuer.getFragment() != null
            || !(issuer.getPath().isEmpty() || issuer.getPath().equals("/"))) {
            throw new IllegalArgumentException("Use your project’s HTTPS origin.");
        }
        this.clientId = clientId;
    }

    Code start() throws Exception {
        Result result = request("/oauth/device/code", Map.of(
            "client_id", clientId, "scope", "openid profile email"), null);
        if (result.status != 200) {
            throw new IOException("Could not request a code. Check that this is a Device code application.");
        }
        JSONObject data = result.data;
        URI verification = https(data.getString("verification_uri"));
        URI complete = null;
        if (data.has("verification_uri_complete")) {
            URI candidate = https(data.getString("verification_uri_complete"));
            if (sameOrigin(verification, candidate) && verification.getPath().equals(candidate.getPath())) {
                complete = candidate;
            }
        }
        return new Code(
            data.getString("user_code"), verification, complete, data.getString("device_code"),
            SystemClock.elapsedRealtime() + data.getLong("expires_in") * 1000L,
            Math.max(5, data.optLong("interval", 5)) * 1000L
        );
    }

    String finish(Code code) throws Exception {
        long interval = code.intervalMs;
        while (SystemClock.elapsedRealtime() + interval < code.expiresAt) {
            Thread.sleep(interval);
            Result result;
            try {
                result = request("/oauth/token", Map.of(
                    "client_id", clientId, "grant_type", GRANT, "device_code", code.deviceCode), null);
            } catch (IOException unavailable) {
                interval *= 2;
                continue;
            }
            if (result.status == 200) {
                String token = result.data.getString("access_token");
                JSONObject profile = request("/api/user", null, token).data;
                return profile.optString("name", profile.optString("email", profile.optString("sub", "Signed in")));
            }
            if (result.status == 429) {
                interval = Math.max(interval + 5000, result.retryAfterMs);
                continue;
            }
            String error = result.data.optString("error");
            switch (error) {
                case "authorization_pending": continue;
                case "slow_down":
                    interval += 5000;
                    continue;
                case "access_denied": throw new IOException("Access was denied. Request a new code to try again.");
                case "expired_token": throw new IOException("This code expired. Request a new code.");
                default: throw new IOException("The project rejected the sign-in request.");
            }
        }
        throw new IOException("This code expired. Request a new code.");
    }

    private Result request(String path, Map<String, String> fields, String accessToken) throws Exception {
        HttpsURLConnection connection = (HttpsURLConnection) issuer.resolve(path).toURL().openConnection();
        connection.setConnectTimeout(10_000);
        connection.setReadTimeout(10_000);
        connection.setInstanceFollowRedirects(false);
        connection.setRequestProperty("Accept", "application/json");
        connection.setUseCaches(false);
        if (accessToken != null) connection.setRequestProperty("Authorization", "Bearer " + accessToken);
        try {
            if (fields != null) {
                StringJoiner form = new StringJoiner("&");
                fields.forEach((key, value) -> form.add(key + "=" + Uri.encode(value)));
                connection.setRequestMethod("POST");
                connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
                connection.setDoOutput(true);
                try (var output = connection.getOutputStream()) {
                    output.write(form.toString().getBytes(StandardCharsets.UTF_8));
                }
            }
            int status = connection.getResponseCode();
            long retryAfterMs = 0;
            String retryAfter = connection.getHeaderField("Retry-After");
            if (retryAfter != null && retryAfter.matches("[0-9]{1,6}")) {
                retryAfterMs = Long.parseLong(retryAfter) * 1000L;
            }
            try (InputStream input = status < 400 ? connection.getInputStream() : connection.getErrorStream()) {
                if (status == 429 || input == null) return new Result(status, new JSONObject(), retryAfterMs);
                ByteArrayOutputStream output = new ByteArrayOutputStream();
                byte[] chunk = new byte[2048];
                int bytesRead;
                while ((bytesRead = input.read(chunk)) != -1) {
                    if (output.size() + bytesRead > 65_536) throw new IOException("Unexpected response size.");
                    output.write(chunk, 0, bytesRead);
                }
                String body = new String(output.toByteArray(), StandardCharsets.UTF_8);
                return new Result(status, new JSONObject(body), retryAfterMs);
            }
        } finally {
            connection.disconnect();
        }
    }

    private static URI https(String value) {
        URI uri = URI.create(value);
        if (!"https".equals(uri.getScheme()) || uri.getHost() == null || uri.getUserInfo() != null) {
            throw new IllegalArgumentException("The project must use HTTPS.");
        }
        return uri;
    }

    private static boolean sameOrigin(URI first, URI second) {
        int firstPort = first.getPort() == -1 ? 443 : first.getPort();
        int secondPort = second.getPort() == -1 ? 443 : second.getPort();
        return first.getHost().equalsIgnoreCase(second.getHost()) && firstPort == secondPort;
    }
}
