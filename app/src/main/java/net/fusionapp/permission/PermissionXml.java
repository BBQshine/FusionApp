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
 * Reads, validates and migrates the per-project permission.xml file.
 *
 * <p>The file is a list of {@code <uses-permission>} elements and comments, not a complete
 * XML document. It intentionally has no {@code <manifest>} root, matching the Android
 * manifest permission snippet it replaces. A synthetic root is added while parsing.</p>
 */
public final class PermissionXml {

    private static final String TAG = "PermissionXml";
    public static final String FILE_NAME = "permission.xml";
    private static final String ASSET_PATH = "pm/permission.xml";

    private static final String WRAPPER_OPEN =
            "<permissionFragment xmlns:android=\"http://schemas.android.com/apk/res/android\">\n";
    private static final String WRAPPER_CLOSE = "\n</permissionFragment>";

    /** Mirrors app/src/main/assets/pm/permission.xml, used when the asset is unavailable. */
    private static final String DEFAULT_XML =
            "<!-- 拥有完全的网络访问权限 -->\n"
            + "<uses-permission android:name=\"android.permission.INTERNET\" />\n"
            + "<!-- 查看网络连接 -->\n"
            + "<uses-permission android:name=\"android.permission.ACCESS_NETWORK_STATE\" />\n"
            + "<!-- 查看WLAN连接 -->\n"
            + "<uses-permission android:name=\"android.permission.ACCESS_WIFI_STATE\" />\n"
            + "<!-- 请求安装文件包 -->\n"
            + "<uses-permission android:name=\"android.permission.REQUEST_INSTALL_PACKAGES\" />";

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

    /**
     * Creates the missing file for an existing project. The default project permissions are
     * used as the base, then any permissions still stored in app.json are retained.
     */
    public static void ensure(File projectDir) {
        if (projectDir == null) {
            return;
        }
        File file = fileFor(projectDir);
        if (file.exists()) {
            return;
        }
        try {
            Context context = LuaApplication.getInstance();
            String base = defaultContent(context);
            String tail = legacyTail(context, projectDir, base);
            write(file, base + tail);
        } catch (Throwable t) {
            Log.d(TAG, "ensure permission.xml failed: " + t);
        }
    }

    /** Creates a new project's permission.xml without inheriting app.json userPermission. */
    public static void ensureDefault(Context context, File projectDir) {
        if (projectDir == null) {
            return;
        }
        File file = fileFor(projectDir);
        if (file.exists()) {
            return;
        }
        try {
            write(file, defaultContent(context));
        } catch (Throwable t) {
            Log.d(TAG, "ensure default permission.xml failed: " + t);
        }
    }

    public static void ensureDefault(File projectDir) {
        ensureDefault(LuaApplication.getInstance(), projectDir);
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

    public static ValidationResult validate(String text) {
        String source = text == null ? "" : text;
        String wrapped = WRAPPER_OPEN + source + WRAPPER_CLOSE;
        PermissionSaxHandler handler = new PermissionSaxHandler();
        try {
            SAXParserFactory factory = SAXParserFactory.newInstance();
            factory.setNamespaceAware(false);
            setFeature(factory, "http://apache.org/xml/features/disallow-doctype-decl", true);
            setFeature(factory, "http://xml.org/sax/features/external-general-entities", false);
            setFeature(factory, "http://xml.org/sax/features/external-parameter-entities", false);
            SAXParser parser = factory.newSAXParser();
            parser.parse(new InputSource(new StringReader(wrapped)), handler);
        } catch (SAXParseException e) {
            int line = contentLine(e.getLineNumber(), source);
            String message = "XML 语法错误：" + cleanSaxMessage(e.getMessage());
            return error(message, line, Math.max(1, e.getColumnNumber()));
        } catch (SAXException e) {
            int line = handler.semanticMessage != null
                    ? handler.semanticLine : contentLine(1, source);
            String message = handler.semanticMessage != null
                    ? handler.semanticMessage : cleanSaxMessage(e.getMessage());
            return error(message, line, Math.max(1, handler.semanticColumn));
        } catch (Throwable t) {
            return error("无法解析 XML：" + t.getMessage(), 1, 1);
        }
        if (handler.semanticMessage != null) {
            return error(handler.semanticMessage, handler.semanticLine,
                    Math.max(1, handler.semanticColumn));
        }
        return new ValidationResult(true, "", 1, 1,
                Collections.unmodifiableList(new ArrayList<>(handler.permissions)));
    }

    /** Returns a copy of the permission list from a valid file. */
    public static String[] manifestPermissions(File projectDir) {
        if (projectDir == null) {
            throw new IllegalArgumentException("projectDir == null");
        }
        ensure(projectDir);
        String text = read(fileFor(projectDir));
        ValidationResult result = validate(text);
        if (!result.valid) {
            throw new IllegalStateException("permission.xml 语法错误（第 " + result.line + " 行）："
                    + result.message);
        }
        return result.permissionNames.toArray(new String[0]);
    }

    /**
     * Reformats one uses-permission element per line, dropping blank lines and extra
     * indentation. Comments are kept in their current order.
     */
    public static String format(String text) {
        ValidationResult check = validate(text);
        if (!check.valid) {
            String reason = check.message + (check.line > 0 ? "（第 " + check.line + " 行）" : "");
            throw new IllegalArgumentException(reason);
        }
        String source = text == null ? "" : text;
        String wrapped = WRAPPER_OPEN + source + WRAPPER_CLOSE;
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(false);
            factory.setIgnoringComments(false);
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
            Element root = document.getDocumentElement();
            NodeList children = root.getChildNodes();
            StringBuilder out = new StringBuilder();
            for (int i = 0; i < children.getLength(); i++) {
                Node node = children.item(i);
                if (node.getNodeType() == Node.COMMENT_NODE) {
                    appendSeparator(out);
                    out.append("<!--").append(((Comment) node).getData()).append("-->");
                } else if (node.getNodeType() == Node.ELEMENT_NODE) {
                    Element element = (Element) node;
                    appendSeparator(out);
                    out.append('<').append(element.getTagName());
                    NamedNodeMap attributes = element.getAttributes();
                    for (int j = 0; j < attributes.getLength(); j++) {
                        Node attribute = attributes.item(j);
                        out.append(' ').append(attribute.getNodeName()).append("=\"")
                                .append(escapeAttribute(attribute.getNodeValue())).append('"');
                    }
                    out.append(" />");
                }
            }
            if (out.length() > 0) {
                out.append('\n');
            }
            return out.toString();
        } catch (Throwable t) {
            throw new IllegalArgumentException("格式化失败：" + t.getMessage(), t);
        }
    }

    /**
     * Removes matching root-level {@code uses-permission} elements while keeping comments and
     * all unrelated elements in order. The returned text is reformatted like {@link #format}.
     */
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
        String wrapped = WRAPPER_OPEN + source + WRAPPER_CLOSE;
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(false);
            factory.setIgnoringComments(false);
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
            Element root = document.getDocumentElement();
            NodeList children = root.getChildNodes();
            StringBuilder out = new StringBuilder();
            boolean removed = false;
            for (int i = 0; i < children.getLength(); i++) {
                Node node = children.item(i);
                if (node.getNodeType() == Node.COMMENT_NODE) {
                    appendSeparator(out);
                    out.append("<!--").append(((Comment) node).getData()).append("-->");
                } else if (node.getNodeType() == Node.ELEMENT_NODE) {
                    Element element = (Element) node;
                    if ("uses-permission".equals(element.getTagName())
                            && remove.contains(element.getAttribute("android:name"))) {
                        removed = true;
                        continue;
                    }
                    appendSeparator(out);
                    out.append('<').append(element.getTagName());
                    NamedNodeMap attributes = element.getAttributes();
                    for (int j = 0; j < attributes.getLength(); j++) {
                        Node attribute = attributes.item(j);
                        out.append(' ').append(attribute.getNodeName()).append("=\"")
                                .append(escapeAttribute(attribute.getNodeValue())).append('"');
                    }
                    out.append(" />");
                }
            }
            if (!removed) {
                return source;
            }
            if (out.length() > 0) {
                out.append('\n');
            }
            return out.toString();
        } catch (Throwable t) {
            throw new IllegalArgumentException("移除权限失败：" + t.getMessage(), t);
        }
    }

    private static void appendSeparator(StringBuilder out) {
        if (out.length() > 0) {
            out.append('\n');
        }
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

    private static int contentLine(int parserLine, String source) {
        int line = parserLine - 1;
        if (line < 1) {
            line = 1;
        }
        int count = 1;
        int lastContentLine = 1;
        boolean lineHasContent = false;
        for (int i = 0; i < source.length(); i++) {
            char c = source.charAt(i);
            if (c == '\n') {
                if (lineHasContent) {
                    lastContentLine = count;
                    lineHasContent = false;
                }
                count++;
            } else if (!Character.isWhitespace(c)) {
                lineHasContent = true;
            }
        }
        if (lineHasContent) {
            lastContentLine = count;
        }
        return Math.min(line, lastContentLine);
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

    private static String defaultContent(Context context) {
        Context ctx = context != null ? context : LuaApplication.getInstance();
        if (ctx != null) {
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
                if (!text.isEmpty()) {
                    return text;
                }
            } catch (Throwable t) {
                Log.d(TAG, "read assets/" + ASSET_PATH + " failed: " + t);
            }
        }
        return DEFAULT_XML;
    }

    private static String legacyTail(Context context, File projectDir, String base) {
        File appJson = new File(projectDir, "app.json");
        if (!appJson.isFile()) {
            return "";
        }
        try {
            JSONObject json = new JSONObject(readText(appJson));
            JSONArray permissions = json.optJSONArray("userPermission");
            if (permissions == null || permissions.length() == 0) {
                return "";
            }
            Set<String> existing = new LinkedHashSet<>();
            ValidationResult current = validate(base);
            if (current.valid) {
                existing.addAll(current.permissionNames);
            }
            StringBuilder tail = new StringBuilder();
            for (int i = 0; i < permissions.length(); i++) {
                String shortName = permissions.optString(i, "");
                if (shortName == null || shortName.trim().isEmpty()) {
                    continue;
                }
                shortName = shortName.trim();
                String fullName = shortName.startsWith("android.permission.")
                        ? shortName : "android.permission." + shortName;
                if (!existing.add(fullName)) {
                    continue;
                }
                if (tail.length() == 0 && !base.endsWith("\n")) {
                    tail.append('\n');
                }
                String label = permissionLabel(context, fullName);
                if (label != null && !label.trim().isEmpty()) {
                    label = label.replace("--", "- -").replace('\r', ' ').replace('\n', ' ').trim();
                    if (!label.isEmpty()) {
                        tail.append("<!-- ").append(label).append(" -->\n");
                    }
                }
                tail.append("<uses-permission android:name=\"")
                        .append(escapeAttribute(fullName)).append("\" />\n");
            }
            return tail.toString();
        } catch (Throwable t) {
            Log.d(TAG, "legacy permissions migration failed: " + t);
            return "";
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

    private static final class PermissionSaxHandler extends DefaultHandler {
        private final LinkedHashSet<String> permissions = new LinkedHashSet<>();
        private Locator locator;
        private int depth;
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
            if (depth == 2) {
                if (!"uses-permission".equals(qName)) {
                    fail("根节点下只能包含 <uses-permission> 元素");
                    return;
                }
                String name = attributes.getValue("android:name");
                if (name == null || name.trim().isEmpty()) {
                    fail("<uses-permission> 缺少 android:name 属性");
                    return;
                }
                permissions.add(name.trim());
            } else if (depth > 2) {
                fail("只支持根级的 <uses-permission> 元素，不支持嵌套标签");
            }
        }

        @Override
        public void endElement(String uri, String localName, String qName) {
            depth--;
        }

        @Override
        public void characters(char[] ch, int start, int length) {
            if (semanticMessage != null) {
                return;
            }
            for (int i = start; i < start + length; i++) {
                if (!Character.isWhitespace(ch[i])) {
                    fail("标签之间只能包含空白字符");
                    return;
                }
            }
        }

        private void fail(String message) {
            if (semanticMessage != null) {
                return;
            }
            semanticMessage = message;
            if (locator != null) {
                semanticLine = Math.max(1, locator.getLineNumber() - 1);
                semanticColumn = Math.max(1, locator.getColumnNumber());
            }
        }
    }
}
