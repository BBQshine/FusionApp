package net.fusionapp.update;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Locale;
import java.util.TimeZone;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Minimal GitHub Releases API client using HttpURLConnection (no extra dependency). */
public final class GitHubUpdateClient {

    public static final String OWNER = "BBQshine";
    public static final String REPO = "FusionApp";
    private static final String API_URL =
            "https://api.github.com/repos/" + OWNER + "/" + REPO + "/releases/latest";
    private static final String USER_AGENT = "FusionApp-IDE-UpdateChecker";
    private static final int CONNECT_TIMEOUT_MS = 12000;
    private static final int READ_TIMEOUT_MS = 18000;

    private GitHubUpdateClient() {
    }

    public static UpdateInfo fetchLatest(Context context) throws IOException {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(API_URL).openConnection();
            connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
            connection.setReadTimeout(READ_TIMEOUT_MS);
            connection.setRequestMethod("GET");
            connection.setRequestProperty("Accept", "application/vnd.github+json");
            connection.setRequestProperty("User-Agent", USER_AGENT);
            connection.setRequestProperty("X-GitHub-Api-Version", "2022-11-28");
            int code = connection.getResponseCode();
            if (code != HttpURLConnection.HTTP_OK) {
                String detail = "";
                try {
                    InputStream errorStream = connection.getErrorStream();
                    if (errorStream != null) {
                        detail = readLimited(errorStream, 2048).trim();
                    }
                } catch (Throwable ignored) {
                }
                String message = "GitHub API HTTP " + code;
                if (code == 403 || code == 429) {
                    message += "（请求过于频繁或已达到未登录接口限额）";
                }
                if (!detail.isEmpty() && detail.length() < 180) {
                    message += "：" + detail;
                }
                throw new IOException(message);
            }
            String json = readLimited(connection.getInputStream(), 2 * 1024 * 1024);
            return parse(context, new JSONObject(json));
        } catch (IOException error) {
            throw error;
        } catch (Throwable error) {
            throw new IOException("解析 GitHub 更新信息失败：" + error.getMessage(), error);
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private static String readLimited(InputStream input, int limit) throws IOException {
        try (InputStream in = input; ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                if (out.size() + read > limit) {
                    throw new IOException("GitHub 响应超过大小限制");
                }
                out.write(buffer, 0, read);
            }
            return out.toString(StandardCharsets.UTF_8.name());
        }
    }

    static UpdateInfo parse(Context context, JSONObject release) {
        String tag = release.optString("tag_name", "").trim();
        String name = release.optString("name", tag).trim();
        String body = release.optString("body", "");
        String releaseUrl = release.optString("html_url", "");
        String versionName = firstGroup(
                Pattern.compile("versionName\\s*[:：]?\\s*[vV]?([0-9]+(?:\\.[0-9]+)+)", Pattern.CASE_INSENSITIVE),
                body, "");
        if (versionName.isEmpty()) {
            versionName = firstGroup(
                    Pattern.compile("[vV]?([0-9]+(?:\\.[0-9]+)+)"), tag, "");
        }
        int versionCode = -1;
        String codeText = firstGroup(
                Pattern.compile("versionCode\\s*[:：]?\\s*(\\d+)", Pattern.CASE_INSENSITIVE),
                body, "");
        if (!codeText.isEmpty()) {
            try {
                versionCode = Integer.parseInt(codeText);
            } catch (NumberFormatException ignored) {
            }
        }
        String assetName = "";
        String assetUrl = "";
        String digest = "";
        long assetSize = 0L;
        JSONArray assets = release.optJSONArray("assets");
        if (assets != null) {
            for (int i = 0; i < assets.length(); i++) {
                JSONObject asset = assets.optJSONObject(i);
                if (asset == null) {
                    continue;
                }
                String candidate = asset.optString("name", "");
                String state = asset.optString("state", "uploaded");
                if (candidate.toLowerCase(Locale.US).endsWith(".apk")
                        && "uploaded".equals(state)) {
                    assetName = candidate;
                    assetUrl = asset.optString("browser_download_url", "");
                    digest = asset.optString("digest", "");
                    assetSize = asset.optLong("size", 0L);
                    break;
                }
            }
        }
        if (context != null) {
            String debugUrl = UpdatePreferences.debugAssetUrl(context);
            if (!debugUrl.isEmpty()) {
                assetUrl = debugUrl;
                String debugName = UpdatePreferences.debugAssetName(context);
                assetName = debugName.isEmpty() ? "FusionApp-update-debug.apk" : debugName;
                digest = "";
                assetSize = UpdatePreferences.debugAssetSize(context);
            }
        }
        long published = 0L;
        String publishedText = release.optString("published_at", "");
        if (!publishedText.isEmpty()) {
            try {
                SimpleDateFormat format = new SimpleDateFormat(
                        "yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
                format.setTimeZone(TimeZone.getTimeZone("UTC"));
                published = format.parse(publishedText).getTime();
            } catch (Throwable ignored) {
            }
        }
        return new UpdateInfo(tag, name, body, releaseUrl, assetName, assetUrl,
                digest, assetSize, published, versionCode, versionName);
    }

    private static String firstGroup(Pattern pattern, String input, String fallback) {
        if (input == null) {
            return fallback;
        }
        Matcher matcher = pattern.matcher(input);
        return matcher.find() ? matcher.group(1) : fallback;
    }
}
