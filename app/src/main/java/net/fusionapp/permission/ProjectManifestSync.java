package net.fusionapp.permission;

import android.util.Log;

import net.fusionapp.core.config.AppConfig;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Keeps the editable project AndroidManifest.xml in sync with the four app.json
 * fields shown on the project's 清单 page: name, packageName, versionName and
 * versionCode.
 *
 * This is an in-place text update (not a DOM reserialization), so user comments,
 * permissions, formatting and custom components remain byte-for-byte intact
 * except for the affected attribute values.
 */
public final class ProjectManifestSync {

    private static final String TAG = "PermissionXml";
    private static final Pattern ATTRIBUTE = Pattern.compile(
            "(\\s+)([A-Za-z_:][A-Za-z0-9_.:-]*)(\\s*=\\s*)([\"'])(.*?)\\4",
            Pattern.DOTALL);

    private ProjectManifestSync() {
    }

    /** Manifest follows the values currently held by the in-memory AppConfig. */
    public static void sync(File projectDir, AppConfig config) {
        if (projectDir == null || config == null) {
            return;
        }
        sync(projectDir, config.getName(), config.getPackageName(),
                config.getVersionCode(), config.getVersionName());
    }

    /**
     * Public entry for MCP or other app.json writers. Errors are logged instead of
     * thrown so a manifest problem never breaks the app config save itself.
     */
    public static void sync(File projectDir, String appName, String packageName,
                            int versionCode, String versionName) {
        if (projectDir == null) {
            return;
        }
        try {
            File manifest = PermissionXml.fileFor(projectDir);
            if (!manifest.isFile()) {
                // Existing projects already have one; create it for a legacy project
                // which never migrated, then apply the in-memory/new values below.
                PermissionXml.ensure(projectDir);
            }
            if (!manifest.isFile()) {
                Log.w(TAG, "manifest sync skipped: AndroidManifest.xml is missing");
                return;
            }
            String source = PermissionXml.read(manifest);
            PermissionXml.ValidationResult check = PermissionXml.validate(source);
            if (!check.valid) {
                Log.w(TAG, "manifest sync skipped: invalid AndroidManifest.xml: "
                        + check.message);
                return;
            }
            String updated = updateText(source, appName, packageName, versionCode,
                    versionName);
            if (!source.equals(updated)) {
                PermissionXml.write(manifest, updated);
                Log.i(TAG, "AndroidManifest.xml synced from project config");
            }
        } catch (Throwable error) {
            Log.w(TAG, "manifest sync failed", error);
        }
    }

    /**
     * Pure text transform used by sync() and host tests. Invalid/absent manifest
     * roots simply return the input unchanged.
     */
    public static String updateText(String source, String appName, String packageName,
                                    int versionCode, String versionName) {
        if (source == null || source.isEmpty()) {
            return source == null ? "" : source;
        }
        String newName = normalize(appName, "我的应用", true);
        String newPackage = normalize(packageName, "com.example.app", false);
        String newVersionName = normalize(versionName, "1.0.0", false);
        String newNameRaw = escapeAttribute(newName);
        String newPackageRaw = escapeAttribute(newPackage);
        String newVersionNameRaw = escapeAttribute(newVersionName);
        String newVersionCode = String.valueOf(versionCode);

        List<int[]> tags = findStartTags(source);
        String oldPackageRaw = null;
        String oldLabelRaw = null;
        boolean hasManifest = false;
        boolean hasApplication = false;
        for (int[] span : tags) {
            String tag = source.substring(span[0], span[1]);
            String tagName = tagName(tag);
            if ("manifest".equals(tagName)) {
                hasManifest = true;
                oldPackageRaw = rawAttribute(tag, "package");
            } else if ("application".equals(tagName) && oldLabelRaw == null) {
                hasApplication = true;
                oldLabelRaw = rawAttribute(tag, "android:label");
            }
        }
        if (!hasManifest || oldPackageRaw == null) {
            return source;
        }

        StringBuilder out = new StringBuilder(source.length() + 32);
        int last = 0;
        for (int[] span : tags) {
            String tag = source.substring(span[0], span[1]);
            String tagName = tagName(tag);
            boolean root = "manifest".equals(tagName);
            boolean application = "application".equals(tagName);
            String updated = rewriteAttributeValues(tag, root, application,
                    oldPackageRaw, newPackageRaw, oldLabelRaw, newNameRaw,
                    newVersionCode, newVersionNameRaw);
            if (root) {
                updated = setAttribute(updated, "package", newPackageRaw);
                updated = setAttribute(updated, "android:versionCode", newVersionCode);
                updated = setAttribute(updated, "android:versionName", newVersionNameRaw);
            }
            if (application) {
                updated = setAttribute(updated, "android:label", newNameRaw);
            }
            out.append(source, last, span[0]);
            out.append(updated);
            last = span[1];
        }
        out.append(source, last, source.length());
        return out.toString();
    }

    private static String rewriteAttributeValues(String tag, boolean root,
                                                 boolean application,
                                                 String oldPackageRaw, String newPackageRaw,
                                                 String oldLabelRaw, String newLabelRaw,
                                                 String newVersionCode,
                                                 String newVersionNameRaw) {
        Matcher matcher = ATTRIBUTE.matcher(tag);
        StringBuilder out = new StringBuilder(tag.length() + 16);
        int last = 0;
        while (matcher.find()) {
            String name = matcher.group(2);
            String rawValue = matcher.group(5);
            String value = rawValue;
            if (!name.startsWith("xmlns")) {
                if (root) {
                    if ("package".equals(name)) {
                        value = newPackageRaw;
                    } else if ("android:versionCode".equals(name)) {
                        value = newVersionCode;
                    } else if ("android:versionName".equals(name)) {
                        value = newVersionNameRaw;
                    }
                }
                if (application && "android:label".equals(name)) {
                    value = newLabelRaw;
                }
                // Package rename: follow package-qualified values (provider
                // authorities, task affinity, process names, ...) which used the
                // old manifest package prefix.
                if (oldPackageRaw != null && !oldPackageRaw.isEmpty()
                        && !oldPackageRaw.equals(newPackageRaw)) {
                    if (value.equals(oldPackageRaw)) {
                        value = newPackageRaw;
                    } else if (value.startsWith(oldPackageRaw + ".")) {
                        value = newPackageRaw + value.substring(oldPackageRaw.length());
                    }
                }
                // App display-name rename: update the application label and any
                // component label that still carried the old application label.
                if ("android:label".equals(name) && oldLabelRaw != null
                        && !oldLabelRaw.isEmpty() && rawValue.equals(oldLabelRaw)) {
                    value = newLabelRaw;
                }
            }
            out.append(tag, last, matcher.start(5));
            out.append(value);
            last = matcher.end(5);
        }
        out.append(tag, last, tag.length());
        return out.toString();
    }

    private static String normalize(String value, String fallback, boolean singleLine) {
        String out = value == null ? "" : value;
        if (singleLine) {
            out = out.replace('\r', ' ').replace('\n', ' ');
        }
        out = out.trim();
        return out.isEmpty() ? fallback : out;
    }

    private static String escapeAttribute(String value) {
        StringBuilder out = new StringBuilder(value.length() + 8);
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '&':
                    out.append("&amp;");
                    break;
                case '<':
                    out.append("&lt;");
                    break;
                case '>':
                    out.append("&gt;");
                    break;
                case '"':
                    out.append("&quot;");
                    break;
                case '\r':
                    out.append("&#13;");
                    break;
                case '\n':
                    out.append("&#10;");
                    break;
                case '\t':
                    out.append("&#9;");
                    break;
                default:
                    out.append(c);
                    break;
            }
        }
        return out.toString();
    }

    private static String setAttribute(String tag, String name, String rawValue) {
        Matcher matcher = ATTRIBUTE.matcher(tag);
        while (matcher.find()) {
            if (name.equals(matcher.group(2))) {
                return tag.substring(0, matcher.start(5)) + rawValue
                        + tag.substring(matcher.end(5));
            }
        }
        int insert;
        if (tag.endsWith("/>")) {
            insert = tag.length() - 2;
        } else {
            insert = tag.length() - 1;
        }
        return tag.substring(0, insert) + " " + name + "=\"" + rawValue + "\""
                + tag.substring(insert);
    }

    private static String rawAttribute(String tag, String name) {
        Matcher matcher = ATTRIBUTE.matcher(tag);
        while (matcher.find()) {
            if (name.equals(matcher.group(2))) {
                return matcher.group(5);
            }
        }
        return null;
    }

    private static String tagName(String tag) {
        int i = 1;
        while (i < tag.length() && Character.isWhitespace(tag.charAt(i))) {
            i++;
        }
        int start = i;
        while (i < tag.length()) {
            char c = tag.charAt(i);
            if (Character.isWhitespace(c) || c == '/' || c == '>') {
                break;
            }
            i++;
        }
        return tag.substring(start, i);
    }

    /** Returns [start,end) spans of every XML start tag, skipping comments and PIs. */
    private static List<int[]> findStartTags(String source) {
        List<int[]> result = new ArrayList<>();
        int n = source.length();
        int i = 0;
        while (i < n) {
            int open = source.indexOf('<', i);
            if (open < 0) {
                break;
            }
            if (source.startsWith("<!--", open)) {
                int end = source.indexOf("-->", open + 4);
                i = end < 0 ? n : end + 3;
                continue;
            }
            if (source.startsWith("<![CDATA[", open)) {
                int end = source.indexOf("]]>", open + 9);
                i = end < 0 ? n : end + 3;
                continue;
            }
            if (open + 1 >= n) {
                break;
            }
            char next = source.charAt(open + 1);
            if (next == '/' || next == '!' || next == '?') {
                int end = source.indexOf('>', open + 2);
                i = end < 0 ? n : end + 1;
                continue;
            }
            int j = open + 1;
            char quote = 0;
            while (j < n) {
                char c = source.charAt(j);
                if (quote != 0) {
                    if (c == quote) {
                        quote = 0;
                    }
                } else if (c == '"' || c == '\'') {
                    quote = c;
                } else if (c == '>') {
                    break;
                }
                j++;
            }
            if (j >= n) {
                break;
            }
            result.add(new int[]{open, j + 1});
            i = j + 1;
        }
        return result;
    }
}
