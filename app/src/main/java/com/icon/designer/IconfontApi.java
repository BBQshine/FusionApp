package com.icon.designer;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 阿里巴巴矢量图标库（iconfont.cn）搜索客户端。
 *
 * 相比 Iconify 的两段式（先搜 id 列表，再批量拉 body），这里【一次请求就返回完整 SVG】，
 * 少了整整一个网络往返，因此在移动网络下明显更快。
 *
 * 接口要点（已实测）：
 *  - 搜索必须用 POST /api/icon/search.json（GET 会返回 SPA 的 HTML 页面）
 *  - 必须携带服务端下发的 ctoken：先 GET 首页取 Set-Cookie 里的 ctoken，
 *    再把它同时放进 Cookie 头和表单的 ctoken 字段，否则 403
 *  - 表单参数：q / page / pageSize / ctoken
 *  - 响应 data.icons[i].show_svg 就是完整 SVG（含 viewBox），可直接本地解析
 *
 * 速度优化：
 *  - ctoken 静态缓存，整个进程只取一次（warmUp 可在用户敲字前先行预热）
 *  - 搜索结果 LRU 缓存，重复关键词零网络
 *  - 连接超时 6s / 读超时 10s，失败快速返回
 *
 * 不用 lambda / java.util.function —— minSdk 21 未开 desugaring 会在旧机型崩溃。
 */
public class IconfontApi {

    private static final String HOME = "https://www.iconfont.cn/";
    private static final String SEARCH = "https://www.iconfont.cn/api/icon/search.json";
    private static final String UA =
            "Mozilla/5.0 (Linux; Android 10) AppleWebKit/537.36 (KHTML, like Gecko) "
            + "Chrome/120.0.0.0 Mobile Safari/537.36";
    private static final int CONNECT_TIMEOUT = 6000;
    private static final int READ_TIMEOUT = 10000;
    private static final int CACHE_MAX = 64;

    /** 进程级 ctoken 缓存：第二次打开图标面板无需再取 */
    private static volatile String ctoken = null;

    public interface Callback<T> {
        void onSuccess(T result);
        void onError(String message);
    }

    /** 一次搜索（一页）的结果：已解析成可直接渲染的 IconEntry */
    public static class SearchResult {
        public final List<IconEntry> icons;
        public final int total;   // 服务端给出的结果总数
        public final int page;    // 本页页码，从 1 开始
        SearchResult(List<IconEntry> icons, int total, int page) {
            this.icons = icons;
            this.total = total;
            this.page = page;
        }
    }

    private final Handler main = new Handler(Looper.getMainLooper());
    private final LinkedHashMap<String, SearchResult> cache =
            new LinkedHashMap<String, SearchResult>(CACHE_MAX, 0.75f, true) {
                @Override protected boolean removeEldestEntry(Map.Entry<String, SearchResult> e) {
                    return size() > CACHE_MAX;
                }
            };

    public IconfontApi() {}

    /** 预热 ctoken：用户切到「网络」标签时调用，把取 token 的耗时藏在敲字之前 */
    public void warmUp() {
        if (ctoken != null) return;
        Thread t = new Thread(new Runnable() {
            @Override public void run() {
                try { ensureToken(); } catch (Exception ignored) {}
            }
        }, "iconfont-warmup");
        t.setDaemon(true);
        t.start();
    }

    /**
     * 搜索图标（分页）。
     * @param query    关键词（中文 / 英文均可）
     * @param page     页码，从 1 开始
     * @param pageSize 每页条数（1~100）
     */
    public void search(final String query, final int page, final int pageSize,
                       final Callback<SearchResult> cb) {
        final String q = query == null ? "" : query.trim();
        if (q.isEmpty()) {
            deliver(cb, new SearchResult(new ArrayList<IconEntry>(), 0, page), null);
            return;
        }
        final String key = q.toLowerCase(Locale.US) + "#" + page + "#" + pageSize;
        SearchResult hit;
        synchronized (this) { hit = cache.get(key); }
        if (hit != null) { deliver(cb, hit, null); return; }

        Thread t = new Thread(new Runnable() {
            @Override public void run() {
                try {
                    SearchResult r = doSearch(q, page, pageSize);
                    synchronized (IconfontApi.this) { cache.put(key, r); }
                    deliver(cb, r, null);
                } catch (Exception e) {
                    deliver(cb, null, err(e));
                }
            }
        }, "iconfont-search");
        t.setDaemon(true);
        t.start();
    }

    /**
     * Synchronous search for background callers that already have their own worker
     * thread and should not wait for a main-thread callback (for example MCP tools).
     * Shares the same LRU cache and ctoken as the UI search path.
     */
    public SearchResult searchBlocking(String query, int page, int pageSize) throws Exception {
        final String q = query == null ? "" : query.trim();
        final int size = Math.max(1, Math.min(100, pageSize));
        final int pg = Math.max(1, page);
        if (q.isEmpty()) {
            return new SearchResult(new ArrayList<IconEntry>(), 0, pg);
        }
        final String key = q.toLowerCase(Locale.US) + "#" + pg + "#" + size;
        SearchResult hit;
        synchronized (this) { hit = cache.get(key); }
        if (hit != null) return hit;
        SearchResult result = doSearch(q, pg, size);
        synchronized (this) { cache.put(key, result); }
        return result;
    }

    // ==================== 请求流程 ====================

    private SearchResult doSearch(String q, int page, int pageSize) throws Exception {
        String token = ensureToken();
        try {
            return parseSearch(post(SEARCH, body(q, page, pageSize, token), token), q, page);
        } catch (TokenExpired te) {
            // ctoken 过期：重取一次再试，仍失败才报错
            ctoken = null;
            token = ensureToken();
            try {
                return parseSearch(post(SEARCH, body(q, page, pageSize, token), token), q, page);
            } catch (TokenExpired again) {
                throw new Exception("图标库拒绝访问，请稍后重试");
            }
        }
    }

    private static String body(String q, int page, int pageSize, String token) throws Exception {
        int size = Math.max(1, Math.min(100, pageSize));
        int pg = Math.max(1, page);
        return "q=" + URLEncoder.encode(q, "UTF-8")
                + "&page=" + pg + "&pageSize=" + size
                + "&sType=&fromCollection=-1&fills="
                + "&ctoken=" + URLEncoder.encode(token, "UTF-8");
    }

    /** 取 ctoken：GET 首页，从 Set-Cookie 里解析 */
    private static synchronized String ensureToken() throws Exception {
        if (ctoken != null) return ctoken;
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(HOME).openConnection();
            conn.setConnectTimeout(CONNECT_TIMEOUT);
            conn.setReadTimeout(READ_TIMEOUT);
            conn.setRequestMethod("GET");
            conn.setRequestProperty("User-Agent", UA);
            conn.setRequestProperty("Accept", "text/html,*/*");
            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) throw new Exception("首页 HTTP " + code);
            String found = findCtoken(conn);
            drain(conn);
            if (found == null || found.isEmpty()) {
                throw new Exception("未获取到访问令牌，请检查网络");
            }
            ctoken = found;
            return found;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static String findCtoken(HttpURLConnection conn) {
        for (Map.Entry<String, List<String>> e : conn.getHeaderFields().entrySet()) {
            String name = e.getKey();
            if (name == null || !"Set-Cookie".equalsIgnoreCase(name)) continue;
            List<String> values = e.getValue();
            if (values == null) continue;
            for (String v : values) {
                String token = cookieValue(v, "ctoken");
                if (token != null && !token.isEmpty()) return token;
            }
        }
        return null;
    }

    private static String cookieValue(String setCookie, String key) {
        if (setCookie == null) return null;
        String[] parts = setCookie.split(";");
        for (String p : parts) {
            String s = p.trim();
            int eq = s.indexOf('=');
            if (eq <= 0) continue;
            if (key.equalsIgnoreCase(s.substring(0, eq).trim())) {
                return s.substring(eq + 1).trim();
            }
        }
        return null;
    }

    private static String post(String urlStr, String form, String token) throws Exception {
        HttpURLConnection conn = null;
        try {
            byte[] data = form.getBytes("UTF-8");
            conn = (HttpURLConnection) new URL(urlStr).openConnection();
            conn.setConnectTimeout(CONNECT_TIMEOUT);
            conn.setReadTimeout(READ_TIMEOUT);
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setDoInput(true);
            conn.setUseCaches(false);
            conn.setRequestProperty("User-Agent", UA);
            conn.setRequestProperty("Accept", "application/json, text/plain, */*");
            conn.setRequestProperty("Content-Type",
                    "application/x-www-form-urlencoded; charset=UTF-8");
            conn.setRequestProperty("X-Requested-With", "XMLHttpRequest");
            conn.setRequestProperty("Origin", "https://www.iconfont.cn");
            conn.setRequestProperty("Referer", "https://www.iconfont.cn/search/index");
            conn.setRequestProperty("Cookie", "ctoken=" + token);
            conn.setFixedLengthStreamingMode(data.length);
            OutputStream os = conn.getOutputStream();
            os.write(data);
            os.flush();
            os.close();

            int code = conn.getResponseCode();
            if (code == 403) { drain(conn); throw new TokenExpired(); }
            if (code < 200 || code >= 300) throw new Exception("HTTP " + code);
            return readAll(conn);
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static String readAll(HttpURLConnection conn) throws Exception {
        InputStream is = conn.getInputStream();
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = is.read(buf)) != -1) bos.write(buf, 0, n);
        is.close();
        return bos.toString("UTF-8");
    }

    private static void drain(HttpURLConnection conn) {
        try {
            InputStream is = conn.getErrorStream();
            if (is == null) return;
            byte[] buf = new byte[1024];
            while (is.read(buf) != -1) { /* 读完即可，释放连接 */ }
            is.close();
        } catch (Exception ignored) {}
    }

    // ==================== 解析 ====================

    private static SearchResult parseSearch(String json, String fallbackName, int page)
            throws Exception {
        JSONObject root = new JSONObject(json);
        int code = root.optInt("code", 0);
        if (code != 200) {
            String msg = root.optString("message", "");
            if (msg.isEmpty()) msg = "code " + code;
            throw new Exception(msg);
        }
        JSONObject data = root.optJSONObject("data");
        List<IconEntry> icons = new ArrayList<IconEntry>();
        int total = 0;
        if (data != null) {
            total = data.optInt("count", 0);
            JSONArray arr = data.optJSONArray("icons");
            if (arr != null) {
                Set<Integer> seen = new LinkedHashSet<Integer>();
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject item = arr.optJSONObject(i);
                    if (item == null) continue;
                    int id = item.optInt("id", -1);
                    if (id >= 0 && !seen.add(id)) continue; // 同一条目去重
                    String name = item.optString("name", "");
                    if (name.isEmpty()) name = fallbackName;
                    String svg = item.optString("show_svg", "");
                    if (svg.isEmpty()) continue;
                    // show_svg 是完整 SVG（带 viewBox），直接走本地那套解析
                    IconEntry entry = IconRepository.parseSvg("iconfont", name, svg);
                    if (entry != null) icons.add(entry);
                }
            }
        }
        return new SearchResult(icons, total, page);
    }

    // ==================== 线程 / 缓存 ====================

    private <T> void deliver(final Callback<T> cb, final T result, final String error) {
        main.post(new Runnable() {
            @Override public void run() {
                if (cb == null) return;
                if (error == null) cb.onSuccess(result);
                else cb.onError(error);
            }
        });
    }

    /** 令牌失效（403），用于触发一次重试 */
    private static class TokenExpired extends Exception {
        TokenExpired() { super("token expired"); }
    }

    private static String err(Exception e) {
        if (e instanceof java.net.UnknownHostException) return "网络不可用，请检查网络连接";
        if (e instanceof java.net.SocketTimeoutException) return "网络超时，请重试";
        if (e instanceof javax.net.ssl.SSLException) return "安全连接失败，请检查网络";
        if (e instanceof java.io.IOException) {
            String m = e.getMessage();
            return m == null || m.isEmpty() ? "网络请求失败" : "网络请求失败：" + m;
        }
        String m = e.getMessage();
        if (m == null || m.isEmpty()) return e.getClass().getSimpleName();
        return m;
    }
}
