package net.fusionapp.update;

/** Parsed GitHub release information shown by the IDE update sheet. */
public final class UpdateInfo {

    public final String tagName;
    public final String releaseName;
    public final String changelog;
    public final String releaseUrl;
    public final String assetName;
    public final String assetUrl;
    public final String assetDigest;
    public final long assetSize;
    public final long publishedAtMillis;
    public final int versionCode;
    public final String versionName;

    public UpdateInfo(String tagName, String releaseName, String changelog,
                      String releaseUrl, String assetName, String assetUrl,
                      String assetDigest, long assetSize, long publishedAtMillis,
                      int versionCode, String versionName) {
        this.tagName = tagName == null ? "" : tagName;
        this.releaseName = releaseName == null ? this.tagName : releaseName;
        this.changelog = changelog == null ? "" : changelog;
        this.releaseUrl = releaseUrl == null ? "" : releaseUrl;
        this.assetName = assetName == null ? "" : assetName;
        this.assetUrl = assetUrl == null ? "" : assetUrl;
        this.assetDigest = assetDigest == null ? "" : assetDigest;
        this.assetSize = Math.max(0L, assetSize);
        this.publishedAtMillis = publishedAtMillis;
        this.versionCode = versionCode;
        this.versionName = versionName == null ? "" : versionName;
    }

    public String displayVersion() {
        if (!versionName.isEmpty()) {
            return "v" + versionName;
        }
        return tagName;
    }

    /**
     * GitHub release bodies include the authoritative Android versionCode.
     * Fall back to comparing the semantic version parsed from the tag only if
     * that field is missing.
     */
    public boolean isNewerThan(int currentCode, String currentName) {
        if (versionCode > 0 && currentCode > 0) {
            return versionCode > currentCode;
        }
        int[] release = parseVersion(versionName);
        int[] current = parseVersion(currentName);
        if (release == null || current == null) {
            return false;
        }
        for (int i = 0; i < 3; i++) {
            int a = i < release.length ? release[i] : 0;
            int b = i < current.length ? current[i] : 0;
            if (a != b) {
                return a > b;
            }
        }
        return false;
    }

    static int[] parseVersion(String value) {
        if (value == null) {
            return null;
        }
        String cleaned = value.trim();
        if (cleaned.startsWith("v") || cleaned.startsWith("V")) {
            cleaned = cleaned.substring(1);
        }
        String[] parts = cleaned.split("[^0-9]+");
        if (parts.length < 2) {
            return null;
        }
        try {
            int[] result = new int[Math.min(3, parts.length)];
            for (int i = 0; i < result.length; i++) {
                if (parts[i].isEmpty()) {
                    return null;
                }
                result[i] = Integer.parseInt(parts[i]);
            }
            return result;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }
}
