package net.fusionapp.permission;

import android.content.Context;
import android.content.pm.PackageManager;
import android.content.pm.PermissionInfo;
import android.util.Log;

import com.androlua.LuaApplication;

import org.json.JSONArray;
import org.json.JSONObject;
import org.w3c.dom.Comment;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.Attributes;
import org.xml.sax.InputSource;
import org.xml.sax.Locator;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;
import org.xml.sax.helpers.DefaultHandler;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.SAXParser;
import javax.xml.parsers.SAXParserFactory;

/**
 * Manages the per-project AndroidManifest.xml preset.
 *
 * <p>The file is a complete editable XML document with a {@code <manifest>} root. New
 * projects get a FusionApp manifest template populated from app.json; old projects are
 * migrated from the former permission.xml snippet without losing their permissions.
 * The class keeps its historical name because several bytecode hooks call these static
 * entry points.</p>
 */
public final class PermissionXml {

    private static final String TAG = "PermissionXml";
    public static final String FILE_NAME = "AndroidManifest.xml";
    public static final String LEGACY_FILE_NAME = "permission.xml";
    private static final String ASSET_PATH = "pm/AndroidManifest.xml";

    private static final String PLACEHOLDER_APP_NAME = "{{APP_NAME}}";
    private static final String PLACEHOLDER_PACKAGE = "{{PACKAGE_NAME}}";
    private static final String PLACEHOLDER_VERSION_CODE = "{{VERSION_CODE}}";
    private static final String PLACEHOLDER_VERSION_NAME = "{{VERSION_NAME}}";
    private static final String PLACEHOLDER_PERMISSIONS = "{{USES_PERMISSIONS}}";
    /** Width budget for leaving a whole self-closing element on one line in the phone editor. */
    private static final int MAX_INLINE_WIDTH = 80;

    private static final String[] DEFAULT_PERMISSIONS = {
            "android.permission.INTERNET",
            "android.permission.ACCESS_NETWORK_STATE",
            "android.permission.ACCESS_WIFI_STATE",
            "android.permission.REQUEST_INSTALL_PACKAGES"
    };

    private static final String[] DEFAULT_PERMISSION_LABELS = {
            "拥有完全的网络访问权限",
            "查看网络连接",
            "查看WLAN连接",
            "请求安装文件包"
    };

    private PermissionXml() {
    }

    public static final class ValidationResult {
        public final boolean valid;
        public final String message;
        public final int line;
        public final int column;
        public final List<String> permissionNames;

        private ValidationResult(boolean valid, String message, int line, int column,
                                 List<String> permissionNames) {
            this.valid = valid;
            this.message = message;
            this.line = line;
            this.column = column;
            this.permissionNames = permissionNames;
        }
    }

    public static File fileFor(File projectDir) {
        return new File(projectDir, FILE_NAME);
    }

    public static File legacyFileFor(File projectDir) {
        return new File(projectDir, LEGACY_FILE_NAME);
    }

    /**
     * Ensures an existing project has AndroidManifest.xml. An old permission.xml is
     * migrated into the new template with its exact permission list; otherwise the
     * historical app.json userPermission list is merged with the default permissions.
     */
    public static void ensure(File projectDir) {
        if (projectDir == null) {
            return;
        }
        File file = fileFor(projectDir);
        if (file.exists()) {
            return;
        }
        File legacy = legacyFileFor(projectDir);
        try {
            Context context = LuaApplication.getInstance();
            List<String> names = null;
            boolean fromLegacy = legacy.isFile();
            if (fromLegacy) {
                names = readLegacyPermissions(readText(legacy));
            }
            boolean parsedLegacy = names != null;
            if (names == null) {
                names = new ArrayList<>();
                Collections.addAll(names, DEFAULT_PERMISSIONS);
                addLegacyAppPermissions(context, projectDir, names);
            }
            write(file, buildProjectManifest(context, projectDir, names));
            if (fromLegacy && parsedLegacy) {
                boolean deleted = legacy.delete();
                Log.d(TAG, "migrated permission.xml to AndroidManifest.xml, oldDeleted="
                        + deleted);
            }
        } catch (Throwable t) {
            Log.d(TAG, "ensure AndroidManifest.xml failed: " + t);
        }
    }

    /** Creates a new project's manifest from the template without inheriting userPermission. */
    public static void ensureDefault(Context context, File projectDir) {
        if (projectDir == null) {
            return;
        }
        File file = fileFor(projectDir);
        if (file.exists()) {
            return;
        }
        try {
            List<String> names = new ArrayList<>();
            Collections.addAll(names, DEFAULT_PERMISSIONS);
            write(file, buildProjectManifest(context, projectDir, names));
        } catch (Throwable t) {
            Log.d(TAG, "ensure default AndroidManifest.xml failed: " + t);
        }
    }

    public static void ensureDefault(File projectDir) {
        ensureDefault(LuaApplication.getInstance(), projectDir);
    }

    /**
     * Returns a fresh default manifest for the project without writing it.
     * The reset action in the editor uses this so the user can still cancel
     * or leave the page without changing AndroidManifest.xml on disk.
     */
    public static String defaultProjectManifest(Context context, File projectDir) {
        if (context == null || projectDir == null) {
            return "";
        }
        try {
            List<String> names = new ArrayList<>();
            Collections.addAll(names, DEFAULT_PERMISSIONS);
            return buildProjectManifest(context, projectDir, names);
        } catch (Throwable t) {
            Log.d(TAG, "build default AndroidManifest.xml failed: " + t);
            return "";
        }
    }

    public static String read(File file) {
        if (file == null) {
            return "";
        }
        try {
            return readText(file);
        } catch (Throwable t) {
            return "";
        }
    }

    public static void write(File file, String text) throws IOException {
        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        byte[] data = (text == null ? "" : text).getBytes(StandardCharsets.UTF_8);
        try (FileOutputStream out = new FileOutputStream(file)) {
            out.write(data);
        }
    }

    /**
     * Validates a complete manifest document. The parser is namespace-unaware so
     * android:name / xmlns declarations can be checked without depending on a particular
     * namespace prefix; Android manifests conventionally use the android prefix.
     */
    public static ValidationResult validate(String text) {
        String source = text == null ? "" : text;
        if (source.trim().isEmpty()) {
            return error("文件为空，根节点必须是 <manifest>", 1, 1);
        }
        ManifestSaxHandler handler = new ManifestSaxHandler();
        try {
            SAXParserFactory factory = SAXParserFactory.newInstance();
            factory.setNamespaceAware(false);
            setFeature(factory, "http://apache.org/xml/features/disallow-doctype-decl", true);
            setFeature(factory, "http://xml.org/sax/features/external-general-entities", false);
            setFeature(factory, "http://xml.org/sax/features/external-parameter-entities", false);
            SAXParser parser = factory.newSAXParser();
            parser.parse(new InputSource(new StringReader(source)), handler);
        } catch (SAXParseException e) {
            int line = Math.max(1, e.getLineNumber());
            String message = "XML 语法错误：" + cleanSaxMessage(e.getMessage());
            return error(message, line, Math.max(1, e.getColumnNumber()));
        } catch (SAXException e) {
            if (handler.semanticMessage != null) {
                return error(handler.semanticMessage, handler.semanticLine,
                        handler.semanticColumn);
            }
            return error(cleanSaxMessage(e.getMessage()), 1, 1);
        } catch (Throwable t) {
            return error("XML 解析失败：" + t.getMessage(), 1, 1);
        }
        if (handler.semanticMessage != null) {
            return error(handler.semanticMessage, handler.semanticLine, handler.semanticColumn);
        }
        if (!handler.rootSeen) {
            return error("缺少根节点 <manifest>", 1, 1);
        }
        return new ValidationResult(true, "", 0, 0,
                Collections.unmodifiableList(new ArrayList<>(handler.permissions)));
    }

    /** Returns the root uses-permission names for packaging or MCP callers. */
    public static String[] manifestPermissions(File projectDir) {
        ensure(projectDir);
        ValidationResult check = validate(read(fileFor(projectDir)));
        if (!check.valid) {
            String reason = check.message + (check.line > 0 ? "（第 " + check.line + " 行）" : "");
            throw new IllegalArgumentException("AndroidManifest.xml 校验失败：" + reason);
        }
        return check.permissionNames.toArray(new String[0]);
    }

    /** Pretty-prints a complete manifest while preserving tags, attributes and comments. */
    public static String format(String text) {
        String source = text == null ? "" : text;
        ValidationResult check = validate(source);
        if (!check.valid) {
            throw new IllegalArgumentException(check.message
                    + (check.line > 0 ? "（第 " + check.line + " 行）" : ""));
        }
        try {
            return formatDocument(parseDocument(source));
        } catch (Throwable t) {
            throw new IllegalArgumentException("格式化失败：" + t.getMessage(), t);
        }
    }

    /** Removes matching root-level uses-permission elements from the manifest. */
    public static String removePermissions(String text, Collection<String> permissionNames) {
        ValidationResult check = validate(text);
        if (!check.valid) {
            String reason = check.message + (check.line > 0 ? "（第 " + check.line + " 行）" : "");
            throw new IllegalArgumentException(reason);
        }
        if (permissionNames == null || permissionNames.isEmpty()) {
            return text == null ? "" : text;
        }
        Set<String> remove = new HashSet<>(permissionNames);
        String source = text == null ? "" : text;
        try {
            Document document = parseDocument(source);
            Element root = document.getDocumentElement();
            NodeList children = root.getChildNodes();
            boolean removed = false;
            for (int i = children.getLength() - 1; i >= 0; i--) {
                Node node = children.item(i);
                if (node.getNodeType() == Node.ELEMENT_NODE
                        && "uses-permission".equals(node.getNodeName())
                        && remove.contains(((Element) node).getAttribute("android:name"))) {
                    root.removeChild(node);
                    removed = true;
                }
            }
            return removed ? formatDocument(document) : source;
        } catch (Throwable t) {
            throw new IllegalArgumentException("移除权限失败：" + t.getMessage(), t);
        }
    }

    /**
     * Inserts a permission (and its human-readable comment) before the application block.
     * The rest of the manifest is left byte-for-byte intact.
     */
    public static String insertPermission(String text, String fullName, String label) {
        ValidationResult check = validate(text);
        if (!check.valid) {
            String reason = check.message + (check.line > 0 ? "（第 " + check.line + " 行）" : "");
            throw new IllegalArgumentException(reason);
        }
        if (fullName == null || fullName.trim().isEmpty()) {
            return text;
        }
        fullName = fullName.trim();
        if (check.permissionNames.contains(fullName)) {
            return text;
        }
        String source = text == null ? "" : text;
        int insertAt = -1;
        String indent = "    ";
        int application = source.indexOf("<application");
        if (application >= 0) {
            int lineStart = source.lastIndexOf('\n', application - 1) + 1;
            String prefix = source.substring(lineStart, application);
            if (prefix.trim().isEmpty()) {
                insertAt = lineStart;
                if (!prefix.isEmpty()) {
                    indent = prefix;
                }
            }
        }
        if (insertAt < 0) {
            int close = source.lastIndexOf("</manifest>");
            if (close >= 0) {
                int lineStart = source.lastIndexOf('\n', close - 1) + 1;
                String prefix = source.substring(lineStart, close);
                if (prefix.trim().isEmpty()) {
                    insertAt = lineStart;
                    if (!prefix.isEmpty()) {
                        indent = prefix;
                    }
                } else {
                    insertAt = close;
                }
            }
        }
        if (insertAt < 0) {
            throw new IllegalArgumentException("未找到 </manifest> 根节点结束标签");
        }
        StringBuilder addition = new StringBuilder();
        if (insertAt > 0 && source.charAt(insertAt - 1) != '\n') {
            addition.append('\n');
        }
        String safeLabel = label == null ? "" : label
                .replace("--", "- -").replace('\r', ' ').replace('\n', ' ').trim();
        if (!safeLabel.isEmpty()) {
            addition.append(indent).append("<!-- ").append(safeLabel).append(" -->\n");
        }
        addition.append(indent).append("<uses-permission android:name=\"")
                .append(escapeAttribute(fullName)).append("\" />\n");
        return source.substring(0, insertAt) + addition + source.substring(insertAt);
    }

    /**
     * Inserts the Activity alias template at the end of the application block,
     * preserving the rest of the editable manifest text. Only the attributes
     * supplied by the caller are written.
     *
     * @return the updated manifest, or the original text when aliasName already
     *         exists (so the one-click action is idempotent)
     */
    public static String insertActivityAlias(String text, String aliasName,
                                             String pageName, String label) {
        ValidationResult check = validate(text);
        if (!check.valid) {
            String reason = check.message + (check.line > 0 ? "（第 " + check.line + " 行）" : "");
            throw new IllegalArgumentException(reason);
        }
        String source = text == null ? "" : text;
        aliasName = aliasName == null ? "" : aliasName.trim();
        pageName = pageName == null ? "" : pageName.trim();
        label = label == null ? "" : label.trim();
        if (aliasName.isEmpty()) {
            throw new IllegalArgumentException("Activity 入口名称不能为空");
        }
        if (pageName.isEmpty() || ".".equals(pageName) || "..".equals(pageName)
                || pageName.indexOf('/') >= 0 || pageName.indexOf('\\') >= 0) {
            throw new IllegalArgumentException("页面名必须是 pages 下的单级目录名");
        }
        if (label.isEmpty()) {
            label = aliasName.startsWith(".") ? aliasName.substring(1) : aliasName;
        }
        if (hasActivityAlias(source, aliasName)) {
            return source;
        }

        int close = source.lastIndexOf("</application>");
        if (close < 0) {
            throw new IllegalArgumentException("未找到 </application> 结束标签");
        }
        int lineStart = source.lastIndexOf('\n', close - 1) + 1;
        String beforeClose = source.substring(lineStart, close);
        String closingIndent = beforeClose;
        if (closingIndent.endsWith("\r")) {
            closingIndent = closingIndent.substring(0, closingIndent.length() - 1);
        }
        String indent = closingIndent + "    ";
        int insertAt = lineStart;
        if (!closingIndent.trim().isEmpty()) {
            // Compact one-line manifest: insert before </application> with a safe indent.
            insertAt = close;
            indent = "        ";
        }
        StringBuilder addition = new StringBuilder();
        if (insertAt == close) {
            addition.append('\n');
        }
        addition.append(indent).append("<activity-alias\n")
                .append(indent).append("    android:name=\"")
                .append(escapeAttribute(aliasName)).append("\"\n")
                .append(indent).append("    android:targetActivity=\"")
                .append("net.fusionapp.core.PageEntryActivity").append("\"\n")
                .append(indent).append("    android:label=\"")
                .append(escapeAttribute(label)).append("\">\n")
                .append(indent).append("    <meta-data\n")
                .append(indent).append("        android:name=\"net.fusionapp.page_name\"\n")
                .append(indent).append("        android:value=\"")
                .append(escapeAttribute(pageName)).append("\" />\n")
                .append(indent).append("</activity-alias>\n");
        return source.substring(0, insertAt) + addition + source.substring(insertAt);
    }

    private static boolean hasActivityAlias(String source, String aliasName) {
        try {
            Document document = parseDocument(source);
            Element root = document.getDocumentElement();
            NodeList applications = root.getElementsByTagName("application");
            for (int a = 0; a < applications.getLength(); a++) {
                NodeList children = applications.item(a).getChildNodes();
                for (int i = 0; i < children.getLength(); i++) {
                    Node node = children.item(i);
                    if (node.getNodeType() == Node.ELEMENT_NODE
                            && "activity-alias".equals(node.getNodeName())
                            && aliasName.equals(((Element) node).getAttribute("android:name"))) {
                        return true;
                    }
                }
            }
            return false;
        } catch (Throwable ignored) {
            return source.contains("android:name=\"" + escapeAttribute(aliasName) + "\"");
        }
    }

    private static String buildProjectManifest(Context context, File projectDir,
                                               List<String> permissionNames) throws Exception {
        String template = defaultContent(context);
        JSONObject appJson = readAppJson(projectDir);
        String appName = appJson == null ? "" : appJson.optString("name", "");
        if (appName.trim().isEmpty()) {
            appName = "我的应用";
        }
        appName = appName.replace('\r', ' ').replace('\n', ' ').trim();
        String packageName = appJson == null ? "" : appJson.optString("packageName", "");
        if (packageName.trim().isEmpty()) {
            packageName = "com.example.app";
        }
        int versionCode = appJson == null ? 1 : appJson.optInt("versionCode", 1);
        String versionName = appJson == null ? "" : appJson.optString("versionName", "");
        if (versionName.trim().isEmpty()) {
            versionName = "1.0.0";
        }
        String permissions = renderPermissions(context, permissionNames);
        return template
                .replace(PLACEHOLDER_PACKAGE, escapeAttribute(packageName.trim()))
                .replace(PLACEHOLDER_VERSION_CODE, String.valueOf(versionCode))
                .replace(PLACEHOLDER_VERSION_NAME, escapeAttribute(versionName.trim()))
                .replace(PLACEHOLDER_APP_NAME, escapeAttribute(appName))
                .replace(PLACEHOLDER_PERMISSIONS, permissions);
    }

    private static JSONObject readAppJson(File projectDir) {
        try {
            File file = new File(projectDir, "app.json");
            return file.isFile() ? new JSONObject(readText(file)) : null;
        } catch (Throwable t) {
            Log.d(TAG, "read app.json for manifest template failed: " + t);
            return null;
        }
    }

    /**
     * Software name shown for the project in the IDE (app.json "name"). Used as
     * the launcher label of activity entry templates added from the manifest editor.
     */
    public static String projectAppName(File projectDir) {
        JSONObject json = readAppJson(projectDir);
        String appName = json == null ? "" : json.optString("name", "");
        appName = appName == null ? "" : appName.replace('\r', ' ').replace('\n', ' ').trim();
        if (appName.isEmpty() && projectDir != null) {
            appName = projectDir.getName();
        }
        return appName;
    }

    private static void addLegacyAppPermissions(Context context, File projectDir,
                                                List<String> names) {
        JSONObject json = readAppJson(projectDir);
        if (json == null) {
            return;
        }
        JSONArray permissions = json.optJSONArray("userPermission");
        if (permissions == null) {
            return;
        }
        Set<String> existing = new LinkedHashSet<>(names);
        for (int i = 0; i < permissions.length(); i++) {
            String shortName = permissions.optString(i, "");
            if (shortName == null || shortName.trim().isEmpty()) {
                continue;
            }
            shortName = shortName.trim();
            String fullName = shortName.startsWith("android.permission.")
                    ? shortName : "android.permission." + shortName;
            if (existing.add(fullName)) {
                names.add(fullName);
            }
        }
    }

    private static String renderPermissions(Context context, List<String> names) {
        if (names == null || names.isEmpty()) {
            return "";
        }
        StringBuilder out = new StringBuilder();
        Set<String> seen = new LinkedHashSet<>();
        for (String raw : names) {
            if (raw == null) {
                continue;
            }
            String fullName = raw.trim();
            if (fullName.isEmpty() || !seen.add(fullName)) {
                continue;
            }
            String label = defaultPermissionLabel(fullName);
            if (label == null) {
                label = permissionLabel(context, fullName);
            }
            if (label != null && !label.trim().isEmpty()) {
                label = label.replace("--", "- -").replace('\r', ' ').replace('\n', ' ').trim();
                if (!label.isEmpty()) {
                    out.append("    <!-- ").append(label).append(" -->\n");
                }
            }
            out.append("    <uses-permission android:name=\"")
                    .append(escapeAttribute(fullName)).append("\" />\n");
        }
        return out.toString();
    }

    private static String defaultPermissionLabel(String fullName) {
        for (int i = 0; i < DEFAULT_PERMISSIONS.length; i++) {
            if (DEFAULT_PERMISSIONS[i].equals(fullName)) {
                return DEFAULT_PERMISSION_LABELS[i];
            }
        }
        return null;
    }

    /** Parses the former permission.xml fragment (uses-permission list without a root). */
    private static List<String> readLegacyPermissions(String text) {
        if (text == null) {
            return null;
        }
        try {
            String wrapped = "<permissionFragment xmlns:android=\"http://schemas.android.com/apk/res/android\">\n"
                    + text + "\n</permissionFragment>";
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(false);
            setDocumentFeature(factory, "http://apache.org/xml/features/disallow-doctype-decl", true);
            setDocumentFeature(factory, "http://xml.org/sax/features/external-general-entities", false);
            setDocumentFeature(factory, "http://xml.org/sax/features/external-parameter-entities", false);
            DocumentBuilder builder = factory.newDocumentBuilder();
            builder.setErrorHandler(new DefaultHandler() {
                @Override
                public void error(SAXParseException e) throws SAXException {
                    throw e;
                }

                @Override
                public void fatalError(SAXParseException e) throws SAXException {
                    throw e;
                }
            });
            Document document = builder.parse(new InputSource(new StringReader(wrapped)));
            NodeList nodes = document.getDocumentElement().getChildNodes();
            List<String> names = new ArrayList<>();
            for (int i = 0; i < nodes.getLength(); i++) {
                Node node = nodes.item(i);
                if (node.getNodeType() != Node.ELEMENT_NODE) {
                    continue;
                }
                Element element = (Element) node;
                if (!"uses-permission".equals(element.getTagName())) {
                    continue;
                }
                String name = element.getAttribute("android:name");
                if (name != null && !name.trim().isEmpty()) {
                    names.add(name.trim());
                }
            }
            return names;
        } catch (Throwable t) {
            Log.d(TAG, "read legacy permission.xml failed: " + t);
            return null;
        }
    }

    private static Document parseDocument(String source) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(false);
        factory.setIgnoringComments(false);
        factory.setCoalescing(false);
        setDocumentFeature(factory, "http://apache.org/xml/features/disallow-doctype-decl", true);
        setDocumentFeature(factory, "http://xml.org/sax/features/external-general-entities", false);
        setDocumentFeature(factory, "http://xml.org/sax/features/external-parameter-entities", false);
        DocumentBuilder builder = factory.newDocumentBuilder();
        builder.setErrorHandler(new DefaultHandler() {
            @Override
            public void error(SAXParseException e) throws SAXException {
                throw e;
            }

            @Override
            public void fatalError(SAXParseException e) throws SAXException {
                throw e;
            }
        });
        return builder.parse(new InputSource(new StringReader(source)));
    }

    private static String formatDocument(Document document) {
        StringBuilder out = new StringBuilder();
        out.append("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n");
        NodeList nodes = document.getChildNodes();
        for (int i = 0; i < nodes.getLength(); i++) {
            Node node = nodes.item(i);
            if (node.getNodeType() == Node.ELEMENT_NODE) {
                if (hasBlankLineBefore(node) && out.length() > 0) {
                    out.append('\n');
                }
                writeElementPretty((Element) node, 0, out);
            } else if (node.getNodeType() == Node.COMMENT_NODE) {
                if (hasBlankLineBefore(node) && out.length() > 0) {
                    out.append('\n');
                }
                appendIndent(out, 0);
                out.append("<!--").append(((Comment) node).getData()).append("-->\n");
            }
        }
        return out.toString();
    }

    private static void writeElementPretty(Element element, int depth, StringBuilder out) {
        NodeList children = element.getChildNodes();
        boolean hasStructure = false;
        boolean hasText = false;
        for (int i = 0; i < children.getLength(); i++) {
            Node child = children.item(i);
            int type = child.getNodeType();
            if (type == Node.ELEMENT_NODE || type == Node.COMMENT_NODE) {
                hasStructure = true;
            } else if ((type == Node.TEXT_NODE || type == Node.CDATA_SECTION_NODE)
                    && child.getNodeValue() != null && !child.getNodeValue().trim().isEmpty()) {
                hasText = true;
            }
        }
        appendIndent(out, depth);
        if (hasText) {
            writeElementInline(element, out);
            out.append('\n');
            return;
        }
        if (!hasStructure) {
            writeEmptyElement(element, depth, out);
            return;
        }
        out.append('<').append(element.getTagName());
        appendStructureAttributes(element.getAttributes(), depth, out);
        out.append(">\n");
        for (int i = 0; i < children.getLength(); i++) {
            Node child = children.item(i);
            if (child.getNodeType() == Node.ELEMENT_NODE) {
                if (hasBlankLineBefore(child) && out.charAt(out.length() - 1) == '\n') {
                    out.append('\n');
                }
                writeElementPretty((Element) child, depth + 1, out);
            } else if (child.getNodeType() == Node.COMMENT_NODE) {
                if (hasBlankLineBefore(child) && out.charAt(out.length() - 1) == '\n') {
                    out.append('\n');
                }
                appendIndent(out, depth + 1);
                out.append("<!--").append(((Comment) child).getData()).append("-->\n");
            }
        }
        appendIndent(out, depth);
        out.append("</").append(element.getTagName()).append(">\n");
    }

    /**
     * A short leaf stays on one line. A long leaf opens on its own line and puts each
     * attribute on a continuation line, so permission/meta-data entries with long names
     * do not run off a phone screen.
     */
    private static void writeEmptyElement(Element element, int depth, StringBuilder out) {
        String inline = inlineEmptyElement(element);
        if (depth * 4 + inline.length() <= MAX_INLINE_WIDTH) {
            out.append(inline).append('\n');
            return;
        }
        out.append('<').append(element.getTagName());
        appendAttributeLines(element.getAttributes(), depth, out);
        out.append(" />\n");
    }

    private static String inlineEmptyElement(Element element) {
        StringBuilder out = new StringBuilder();
        out.append('<').append(element.getTagName());
        NamedNodeMap attributes = element.getAttributes();
        for (int i = 0; i < attributes.getLength(); i++) {
            Node attribute = attributes.item(i);
            out.append(' ').append(attribute.getNodeName()).append("=\"")
                    .append(escapeAttribute(attribute.getNodeValue())).append('"');
        }
        out.append(" />");
        return out.toString();
    }

    /**
     * Android Studio style: namespace declarations stay with the opening tag name
     * ({@code <manifest xmlns:android="..."}), then ordinary attributes align one per
     * continuation line. Other structures (application, activity, provider) start with
     * the tag name alone and follow the same one-attribute-per-line rule.
     */
    private static void appendStructureAttributes(NamedNodeMap attributes, int depth,
                                                  StringBuilder out) {
        // Emit namespace declarations first even if the platform DOM returns attributes
        // in a different order (this also keeps the root start tag idiomatic on every JVM).
        for (int i = 0; i < attributes.getLength(); i++) {
            Node attribute = attributes.item(i);
            String name = attribute.getNodeName();
            if ("xmlns".equals(name) || name.startsWith("xmlns:")) {
                out.append(' ').append(name).append("=\"")
                        .append(escapeAttribute(attribute.getNodeValue())).append('"');
            }
        }
        for (int i = 0; i < attributes.getLength(); i++) {
            Node attribute = attributes.item(i);
            String name = attribute.getNodeName();
            if ("xmlns".equals(name) || name.startsWith("xmlns:")) {
                continue;
            }
            out.append('\n');
            appendIndent(out, depth + 1);
            out.append(name).append("=\"")
                    .append(escapeAttribute(attribute.getNodeValue())).append('"');
        }
    }

    /** Structures put every attribute on a fresh, deeper-indented line. */
    private static void appendAttributeLines(NamedNodeMap attributes, int depth, StringBuilder out) {
        for (int i = 0; i < attributes.getLength(); i++) {
            Node attribute = attributes.item(i);
            out.append('\n');
            appendIndent(out, depth + 1);
            out.append(attribute.getNodeName()).append("=\"")
                    .append(escapeAttribute(attribute.getNodeValue())).append('"');
        }
    }

    private static void writeElementInline(Element element, StringBuilder out) {
        writeStartTag(element, out);
        out.append('>');
        NodeList children = element.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node child = children.item(i);
            int type = child.getNodeType();
            if (type == Node.ELEMENT_NODE) {
                writeElementInline((Element) child, out);
            } else if (type == Node.TEXT_NODE || type == Node.CDATA_SECTION_NODE) {
                out.append(escapeText(child.getNodeValue()));
            } else if (type == Node.COMMENT_NODE) {
                out.append("<!--").append(((Comment) child).getData()).append("-->");
            }
        }
        out.append("</").append(element.getTagName()).append('>');
    }

    private static void writeStartTag(Element element, StringBuilder out) {
        out.append('<').append(element.getTagName());
        NamedNodeMap attributes = element.getAttributes();
        for (int i = 0; i < attributes.getLength(); i++) {
            Node attribute = attributes.item(i);
            out.append(' ').append(attribute.getNodeName()).append("=\"")
                    .append(escapeAttribute(attribute.getNodeValue())).append('"');
        }
    }

    /**
     * Returns true when the whitespace immediately before this node contains a blank
     * line (two or more line breaks). This keeps the user's grouping blank lines while
     * collapsing runs of multiple empty lines to one.
     */
    private static boolean hasBlankLineBefore(Node node) {
        for (Node prev = node.getPreviousSibling(); prev != null; prev = prev.getPreviousSibling()) {
            short type = prev.getNodeType();
            if (type == Node.TEXT_NODE || type == Node.CDATA_SECTION_NODE) {
                String value = prev.getNodeValue();
                if (value == null || value.trim().isEmpty()) {
                    if (value != null && containsBlankLine(value)) {
                        return true;
                    }
                    continue;
                }
                return false;
            }
            return false;
        }
        return false;
    }

    private static boolean containsBlankLine(String value) {
        int lineBreaks = 0;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '\n') {
                lineBreaks++;
                if (lineBreaks >= 2) {
                    return true;
                }
            } else if (c != '\r' && c != ' ' && c != '\t') {
                lineBreaks = 0;
            }
        }
        return false;
    }

    private static void appendIndent(StringBuilder out, int depth) {
        for (int i = 0; i < depth; i++) {
            out.append("    ");
        }
    }

    private static String escapeText(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static ValidationResult error(String message, int line, int column) {
        return new ValidationResult(false, message, line, column,
                Collections.<String>emptyList());
    }

    private static void setFeature(SAXParserFactory factory, String name, boolean value) {
        try {
            factory.setFeature(name, value);
        } catch (Throwable ignored) {
        }
    }

    private static void setDocumentFeature(DocumentBuilderFactory factory, String name, boolean value) {
        try {
            factory.setFeature(name, value);
        } catch (Throwable ignored) {
        }
    }

    private static String cleanSaxMessage(String message) {
        if (message == null || message.trim().isEmpty()) {
            return "XML 语法错误";
        }
        if (message.startsWith("At line ")) {
            int colon = message.indexOf(": ");
            if (colon > 0) {
                message = message.substring(colon + 2);
            }
        }
        int cut = message.lastIndexOf("; ");
        if (cut >= 0 && cut + 2 < message.length()) {
            message = message.substring(cut + 2);
        }
        return message.trim();
    }

    private static String escapeAttribute(String value) {
        if (value == null) {
            return "";
        }
        StringBuilder out = new StringBuilder(value.length());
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
                default:
                    out.append(c);
                    break;
            }
        }
        return out.toString();
    }

    private static String readText(File file) throws IOException {
        try (FileInputStream in = new FileInputStream(file)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int count;
            while ((count = in.read(buffer)) > 0) {
                out.write(buffer, 0, count);
            }
            String text = new String(out.toByteArray(), StandardCharsets.UTF_8);
            if (!text.isEmpty() && text.charAt(0) == '\uFEFF') {
                text = text.substring(1);
            }
            return text;
        }
    }

    private static String defaultContent(Context context) throws IOException {
        Context ctx = context != null ? context : LuaApplication.getInstance();
        if (ctx == null) {
            throw new IOException("Context 不可用，无法读取 Manifest 模板");
        }
        try (InputStream in = ctx.getAssets().open(ASSET_PATH)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int count;
            while ((count = in.read(buffer)) > 0) {
                out.write(buffer, 0, count);
            }
            String text = new String(out.toByteArray(), StandardCharsets.UTF_8);
            if (!text.isEmpty() && text.charAt(0) == '\uFEFF') {
                text = text.substring(1);
            }
            if (text.isEmpty()) {
                throw new IOException("Manifest 模板为空");
            }
            return text;
        }
    }

    private static String permissionLabel(Context context, String fullName) {
        if (context == null) {
            return null;
        }
        try {
            PackageManager packageManager = context.getPackageManager();
            PermissionInfo info = packageManager.getPermissionInfo(fullName, 0);
            if (info != null) {
                CharSequence label = info.loadLabel(packageManager);
                if (label != null && label.length() > 0) {
                    return label.toString();
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static final class ManifestSaxHandler extends DefaultHandler {
        private final LinkedHashSet<String> permissions = new LinkedHashSet<>();
        private Locator locator;
        private int depth;
        private boolean rootSeen;
        private String semanticMessage;
        private int semanticLine = 1;
        private int semanticColumn = 1;

        @Override
        public void setDocumentLocator(Locator locator) {
            this.locator = locator;
        }

        @Override
        public void startElement(String uri, String localName, String qName,
                                 Attributes attributes) {
            depth++;
            if (semanticMessage != null) {
                return;
            }
            if (depth == 1) {
                if (!"manifest".equals(qName)) {
                    fail("根节点必须是 <manifest>，当前是 <" + qName + ">");
                    return;
                }
                String pkg = attributes.getValue("package");
                if (pkg == null || pkg.trim().isEmpty()) {
                    fail("根节点 <manifest> 缺少 package 属性");
                    return;
                }
                rootSeen = true;
            } else if (depth == 2 && "uses-permission".equals(qName)) {
                String name = attributes.getValue("android:name");
                if (name == null || name.trim().isEmpty()) {
                    fail("uses-permission 缺少 android:name");
                    return;
                }
                String trimmed = name.trim();
                if (!permissions.contains(trimmed)) {
                    permissions.add(trimmed);
                }
            }
        }

        @Override
        public void endElement(String uri, String localName, String qName) {
            depth--;
        }

        private void fail(String message) {
            if (semanticMessage != null) {
                return;
            }
            semanticMessage = message;
            if (locator != null) {
                semanticLine = Math.max(1, locator.getLineNumber());
                semanticColumn = Math.max(1, locator.getColumnNumber());
            }
        }
    }
}
