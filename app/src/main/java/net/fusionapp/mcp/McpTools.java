package net.fusionapp.mcp;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.SystemClock;
import android.util.Log;

import com.icon.designer.IconEntry;
import com.icon.designer.IconRepository;

import net.fusionapp.core.FusionActivity;
import net.fusionapp.debug.DebugConsole;
import net.fusionapp.editor.ui.activity.EditorActivity;
import net.fusionapp.permission.PermissionDictionary;
import net.fusionapp.permission.PermissionXml;
import net.fusionapp.permission.ProjectManifestSync;
import net.fusionapp.ui.f.e.ProjectListRefresh;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.json.JSONTokener;

import java.io.ByteArrayOutputStream;
import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * MCP 暴露给模型的 IDE 工具。文件操作只操作 IDE 自己的 projects 目录，
 * 不提供任意路径或 shell 能力；icon_search(source=network) 会按用户请求
 * 访问 iconfont.cn，lua_manual_* 读取内置教学手册。
 */
public final class McpTools {

    private static final String TAG = "FusionMcp";
    private static final int MAX_READ_BYTES = 2 * 1024 * 1024;
    private static final int MAX_WRITE_BYTES = 2 * 1024 * 1024;
    private static final int MAX_OUTPUT_CHARS = 200000;
    private static final int MAX_LIST_ENTRIES = 500;
    private static final int MAX_SEARCH_FILES = 2000;
    private static final int MAX_SEARCH_FILE_BYTES = 1024 * 1024;
    private static final int MAX_SEARCH_LINE_CHARS = 300;
    private static final int MAX_LIST_DEPTH = 16;
    private static final int ICON_SIZE = 90;
    private static final AtomicLong RUN_SEQUENCE = new AtomicLong();

    private static final List<ToolSpec> TOOLS = new ArrayList<>();

    static {
        try {
            JSONObject empty = new JSONObject();
            TOOLS.add(new ToolSpec("project_list", "列出项目", "列出 IDE 项目并统计页面数量",
                    "列出 IDE projects 目录下的项目。返回项目名、pages 目录数量和是否存在 app.json。",
                    schema(empty), true, false));

            JSONObject projectCreateProps = new JSONObject();
            projectCreateProps.put("name", stringProp("新项目名，同时作为默认应用名"));
            projectCreateProps.put("app_name", stringProp("应用名称；省略则与 name 相同"));
            projectCreateProps.put("package_name", stringProp("Android 包名；省略则根据 name 自动生成"));
            projectCreateProps.put("template", stringProp("启动页模板：basic/empty/custom/drawer/bottom/tab，默认 basic"));
            TOOLS.add(new ToolSpec("project_create", "新建项目", "创建新的 FusionApp 项目",
                    "在 projects 目录下新建项目，写入 app.json、默认主题、AndroidManifest.xml 和"
                            + " pages/main 启动页。模板来自内置 templates.zip；项目名不能包含路径分隔符，"
                            + "不能与已有项目重名。省略 package_name 时会从项目名生成合法包名。",
                    schema(projectCreateProps, "name"), false, false));

            JSONObject projectCloneProps = new JSONObject();
            projectCloneProps.put("source", stringProp("要克隆的源项目名"));
            projectCloneProps.put("name", stringProp("新项目名"));
            projectCloneProps.put("app_name", stringProp("可选的新应用名称；省略则保留源应用名称"));
            projectCloneProps.put("package_name", stringProp("可选的新包名；省略则保留源包名"));
            TOOLS.add(new ToolSpec("project_clone", "克隆项目", "复制现有项目到新项目",
                    "把源项目的 pages、images、html、theme、权限、图标、配置等文件递归复制到新项目。"
                            + "可选同时修改新项目中 app.json 的应用名称或包名；目标项目重名时拒绝。",
                    schema(projectCloneProps, "source", "name"), false, false));

            JSONObject projectProps = new JSONObject();
            projectProps.put("project", stringProp("项目名（project_list 的返回值）"));
            TOOLS.add(new ToolSpec("project_get", "读取项目", "读取项目配置和页面列表",
                    "读取指定项目的 app.json 内容和 pages 下的页面列表。",
                    schema(projectProps, "project"), true, false));

            JSONObject fileListProps = new JSONObject();
            fileListProps.put("project", stringProp("项目名"));
            fileListProps.put("path", stringProp("项目内相对路径，默认项目根目录"));
            fileListProps.put("recursive", booleanProp("是否递归列出，默认 false"));
            TOOLS.add(new ToolSpec("file_list", "列出文件", "列出项目内的文件和目录",
                    "列出项目内文件。path 默认项目根目录；recursive=true 时递归列出，最多 500 项。",
                    schema(fileListProps, "project"), true, false));

            JSONObject fileReadProps = new JSONObject();
            fileReadProps.put("project", stringProp("项目名"));
            fileReadProps.put("path", stringProp("项目内相对文件路径"));
            fileReadProps.put("start_line", integerProp("起始行，1-based；不传则从第一行开始"));
            fileReadProps.put("end_line", integerProp("结束行，1-based，包含该行；不传则读到文件末尾"));
            TOOLS.add(new ToolSpec("file_read", "读取文件", "读取 UTF-8 文本文件",
                    "读取项目内 UTF-8 文本文件，可指定 1-based 的 start_line/end_line。"
                            + "二进制文件会报错，大文件请按行读取。默认最多返回 200000 字符。",
                    schema(fileReadProps, "project", "path"), true, false));

            JSONObject fileWriteProps = new JSONObject();
            fileWriteProps.put("project", stringProp("项目名"));
            fileWriteProps.put("path", stringProp("项目内相对文件路径"));
            fileWriteProps.put("content", stringProp("UTF-8 文本内容"));
            fileWriteProps.put("create_dirs", booleanProp("父目录不存在时是否自动创建，默认 true"));
            TOOLS.add(new ToolSpec("file_write", "写入文件", "写入或覆盖文本文件",
                    "写入或覆盖项目内 UTF-8 文本文件。父目录不存在时默认自动创建。"
                            + "若 IDE 当前停在项目编辑页，会先退出项目页再写入，"
                            + "避免旧编辑缓存覆盖 AI 写入内容。",
                    schema(fileWriteProps, "project", "path", "content"), false, true));

            JSONObject fileDeleteProps = new JSONObject();
            fileDeleteProps.put("project", stringProp("项目名"));
            fileDeleteProps.put("path", stringProp("项目内相对文件路径"));
            TOOLS.add(new ToolSpec("file_delete", "删除文件", "删除项目内的单个文件",
                    "删除项目内指定路径的单个文件，不能删除目录或项目根目录。"
                            + "若 IDE 当前停在项目编辑页，会先退出项目页让编辑器完成保存，"
                            + "再删除文件，避免旧缓冲区在保存时把已删除文件写回来。"
                            + "删除后无法恢复，也不提供撤销。",
                    schema(fileDeleteProps, "project", "path"), false, true));

            JSONObject editProps = new JSONObject();
            editProps.put("oldText", stringProp("要被替换的原文，必须与文件内容完全一致"));
            editProps.put("newText", stringProp("替换后的文本；省略表示删除"));
            editProps.put("replaceAll", booleanProp("是否替换全部匹配；默认只替换第一处"));
            JSONObject editSchema = new JSONObject();
            editSchema.put("type", "object");
            editSchema.put("properties", editProps);
            editSchema.put("required", required("oldText"));

            JSONObject editsProp = prop("array", "按顺序执行的替换列表；任意一项失败则整个调用失败");
            editsProp.put("items", editSchema);
            editsProp.put("minItems", 1);

            JSONObject patchProps = new JSONObject();
            patchProps.put("project", stringProp("项目名"));
            patchProps.put("path", stringProp("项目内相对文件路径"));
            patchProps.put("edits", editsProp);
            TOOLS.add(new ToolSpec("file_patch", "补丁修改", "精确文本替换修改文件",
                    "对项目内已有 UTF-8 文本文件按顺序执行精确文本替换。每处 oldText 必须存在；"
                            + "匹配多处时需设置 replaceAll=true。若 IDE 当前停在项目编辑页，"
                            + "会先退出项目页再修改，避免旧编辑缓存覆盖修改结果。",
                    schema(patchProps, "project", "path", "edits"), false, true));

            JSONObject searchProps = new JSONObject();
            searchProps.put("project", stringProp("项目名"));
            searchProps.put("query", stringProp("搜索文本；搜索按行进行，不能包含换行"));
            searchProps.put("path", stringProp("项目内相对路径，默认项目根目录"));
            searchProps.put("regex", booleanProp("是否将 query 当作 Java 正则，默认 false"));
            searchProps.put("case_sensitive", booleanProp("是否区分大小写，默认 true"));
            searchProps.put("max_results", integerProp("最多返回多少条匹配，默认 50，最大 200"));
            TOOLS.add(new ToolSpec("file_search", "搜索内容", "在项目文件中搜索文本",
                    "在项目内搜索文本；逐行匹配，返回文件、行号、列号和行内容。"
                            + "regex=true 时使用 Java 正则。",
                    schema(searchProps, "project", "query"), true, false));

            TOOLS.add(new ToolSpec("project_open", "打开项目", "在 IDE 中打开项目",
                    "在 IDE 编辑器中打开项目（会启动界面）。",
                    schema(projectProps, "project"), false, false));

            JSONObject iconSearchProps = new JSONObject();
            iconSearchProps.put("query", stringProp("图标名称或分类关键词，可留空返回前若干个"));
            iconSearchProps.put("limit", integerProp("最多返回多少个，默认 30，最大 100"));
            iconSearchProps.put("source", stringProp(
                    "图标仓库来源：local（本地 Material，默认）或 network（iconfont 网络图标）"));
            iconSearchProps.put("category", stringProp(
                    "仅 source=local 有效：本地分类，如 action 或中文标签“行动”"));
            iconSearchProps.put("page", integerProp(
                    "仅 source=network 有效：网络搜索结果页码，从 1 开始，默认 1"));
            TOOLS.add(new ToolSpec("icon_search", "搜索图标", "搜索本地/网络图标仓库",
                    "搜索 IDE 图标仓库。source=local（默认）搜索内置 Material 本地图标，"
                            + "可按 category 筛选；source=network 通过 iconfont.cn 搜索网络图标，"
                            + "query 必填，page 分页、limit 为每页数量。返回项的 id/ref 可直接作为 "
                            + "project_icon_set、topbar_menu_add/update、tab_update 的 icon 参数，"
                            + "或先用 icon_import 导入项目 images。网络图标为实时请求，"
                            + "可看 total/has_more 翻页。",
                    schema(iconSearchProps), true, false));

            JSONObject iconImportProps = new JSONObject();
            iconImportProps.put("project", stringProp("项目名"));
            iconImportProps.put("icon", stringProp(
                    "icon_search 返回的图标 id/ref，或项目 images 中已有的文件名"));
            TOOLS.add(new ToolSpec("icon_import", "导入图标", "把图标仓库图标导入项目 images",
                    "把 icon_search 找到的本地 Material 图标或网络 iconfont 图标渲染成项目 "
                            + "images 下的图标文件（PNG 内容），也可传入项目 images 中已有文件名检查复用。"
                            + "仓库图标在项目 images 中统一使用 .png 文件名：本地 <name>.png，"
                            + "网络 iconfont_<name>_<hash>.png。"
                            + "返回 fileName/path 可直接用于顶栏菜单、页面标签或 Lua 布局的图片引用。",
                    schema(iconImportProps, "project", "icon"), false, false));

            JSONObject projectIconProps = new JSONObject();
            projectIconProps.put("project", stringProp("项目名"));
            projectIconProps.put("icon", stringProp(
                    "图标：项目 images 中已有文件名，或 icon_search 返回的本地/网络图标 id"));
            projectIconProps.put("size", integerProp("Material 图标渲染尺寸，默认 512，范围 48-1024"));
            projectIconProps.put("background", stringProp("Material 图标背景色，如 #3F51B5；默认透明"));
            projectIconProps.put("foreground", stringProp("Material 图标前景色；默认透明背景时黑色，背景不透明时白色"));
            TOOLS.add(new ToolSpec("project_icon_set", "设置项目图标", "为项目设置 icon.png 应用图标",
                    "给项目根目录写入 icon.png。icon 可以是项目 images 中已有文件名（原样复制），"
                            + "或 icon_search 返回的本地 Material / 网络 iconfont 图标 id（按 size 渲染）；"
                            + "background/foreground 支持 #RRGGBB "
                            + "或 #AARRGGBB，默认透明背景。",
                    schema(projectIconProps, "project", "icon"), false, false));

            JSONObject viewPageProps = new JSONObject();
            viewPageProps.put("project", stringProp("项目名"));
            viewPageProps.put("page", stringProp("页面名（project_get 返回的 pages 中的 name）"));

            JSONObject menuAddProps = new JSONObject();
            menuAddProps.put("project", stringProp("项目名"));
            menuAddProps.put("page", stringProp("页面名"));
            menuAddProps.put("title", stringProp("菜单标题，不能为空"));
            menuAddProps.put("icon", stringProp("图标：项目 images 中已有文件名，或 icon_search 返回的"
                    + "本地 Material / 网络 iconfont 图标 id（不填则菜单无图标）"));
            menuAddProps.put("position", integerProp("插入位置，0-based；默认追加到末尾"));
            menuAddProps.put("enable_toolbar", booleanProp("顶栏未启用时是否同时启用，默认 true"));
            TOOLS.add(new ToolSpec("topbar_menu_add", "添加顶栏菜单", "添加带图标的顶栏菜单项",
                    "添加一个页面顶栏菜单项。提供 icon 时为带图标菜单（type=0，显示在顶栏）；"
                            + "不提供 icon 时为无图标菜单（type=1，进入溢出菜单）。icon 可以是项目 images "
                            + "中已有文件名，也可以是 icon_search 返回的本地 Material 或网络 iconfont 图标 id；"
                            + "后者会自动生成 90x90 PNG 到 images。",
                    schema(menuAddProps, "project", "page", "title"), false, false));

            JSONObject menuUpdateProps = new JSONObject();
            menuUpdateProps.put("project", stringProp("项目名"));
            menuUpdateProps.put("page", stringProp("页面名"));
            menuUpdateProps.put("index", integerProp(
                    "菜单索引，0-based，先用 file_read 查看 view.json 的 toolbar.menus"));
            menuUpdateProps.put("title", stringProp("新的菜单标题；省略则不变"));
            menuUpdateProps.put("icon", stringProp("新的图标；省略则不变"));
            menuUpdateProps.put("remove_icon", booleanProp("是否移除图标，移除后菜单进入溢出列表"));
            TOOLS.add(new ToolSpec("topbar_menu_update", "修改顶栏菜单", "修改顶栏菜单标题或图标",
                    "修改指定顶栏菜单（0-based index）的标题、图标，或移除图标。"
                            + "icon 的来源与 topbar_menu_add 相同。",
                    schema(menuUpdateProps, "project", "page", "index"), false, false));

            JSONObject menuRemoveProps = new JSONObject();
            menuRemoveProps.put("project", stringProp("项目名"));
            menuRemoveProps.put("page", stringProp("页面名"));
            menuRemoveProps.put("index", integerProp(
                    "菜单索引，0-based，先用 file_read 查看 view.json 的 toolbar.menus"));
            TOOLS.add(new ToolSpec("topbar_menu_remove", "删除顶栏菜单", "删除顶栏菜单项",
                    "删除指定顶栏菜单（0-based index）。不会删除项目 images 中已经生成或引用的图标文件。",
                    schema(menuRemoveProps, "project", "page", "index"), false, true));

            JSONObject tabUpdateProps = new JSONObject();
            tabUpdateProps.put("project", stringProp("项目名"));
            tabUpdateProps.put("page", stringProp("页面名"));
            tabUpdateProps.put("index", integerProp(
                    "页面标签索引，0-based，先用 file_read 查看 view.json 的 viewPager.pages"));
            tabUpdateProps.put("title", stringProp("新的标签标题（indTitle）；省略则不变"));
            tabUpdateProps.put("icon", stringProp("新的标签图标（indIcon）；省略则不变"));
            tabUpdateProps.put("url", stringProp("新的页面地址（url）；省略则不变"));
            tabUpdateProps.put("remove_icon", booleanProp("是否移除标签图标"));
            TOOLS.add(new ToolSpec("tab_update", "修改页面标签", "修改 viewPager 页面标题/图标/URL",
                    "修改指定 viewPager 页面标签（0-based index）的标题、图标或 URL。"
                            + "图标来源与顶栏菜单相同。图标是否显示取决于当前指示器样式。",
                    schema(tabUpdateProps, "project", "page", "index"), false, false));

            JSONObject luaCheckProps = new JSONObject();
            luaCheckProps.put("code", stringProp("要检查的 Lua 代码"));
            TOOLS.add(new ToolSpec("lua_check", "Lua 语法检查", "检查 Lua 代码语法",
                    "在隔离的 Lua 环境中编译代码但不执行，返回是否通过以及包含行号的语法错误。",
                    schema(luaCheckProps, "code"), true, false));

            JSONObject pageCreateProps = new JSONObject();
            pageCreateProps.put("project", stringProp("项目名"));
            pageCreateProps.put("name", stringProp("新页面名，不能包含路径分隔符"));
            pageCreateProps.put("template", stringProp("页面模板：basic/empty/custom/drawer/bottom/tab，默认 basic"));
            TOOLS.add(new ToolSpec("page_create", "新建页面", "按模板创建页面目录",
                    "从内置页面模板新建 pages/<name>。模板可选 basic、empty、custom、drawer、"
                            + "bottom、tab，默认 basic。生成 main.lua、view.json、control.json，"
                            + "并复制模板中的图片和主题到项目。页面名不能与已有页面重名。",
                    schema(pageCreateProps, "project", "name"), false, false));

            JSONObject pageDeleteProps = new JSONObject();
            pageDeleteProps.put("project", stringProp("项目名"));
            pageDeleteProps.put("name", stringProp("要删除的页面名，不能是 main"));
            TOOLS.add(new ToolSpec("page_delete", "删除页面", "删除项目页面目录",
                    "递归删除项目 pages/<name> 目录；启动页 main 不可删除。"
                            + "当前正在该页面编辑时请先切换页面。删除操作不可恢复。",
                    schema(pageDeleteProps, "project", "name"), false, true));

            JSONObject appConfigProps = new JSONObject();
            appConfigProps.put("project", stringProp("项目名"));
            appConfigProps.put("name", stringProp("应用名称；省略则不变"));
            appConfigProps.put("package_name", stringProp("Android 包名；省略则不变"));
            appConfigProps.put("version_name", stringProp("版本名；省略则不变"));
            appConfigProps.put("version_code", integerProp("版本号（正整数）；省略则不变"));
            appConfigProps.put("theme", stringProp("主题文件名，例如 Default_Light.json；省略则不变"));
            TOOLS.add(new ToolSpec("app_config_update", "修改应用配置", "修改 app.json 应用信息",
                    "修改项目 app.json 中的 name、packageName、versionName、versionCode、theme。"
                            + "未传入的字段保持不变。包名需符合 Android 程序包名格式，版本号为正整数。",
                    schema(appConfigProps, "project"), false, false));

            JSONObject permissionProjectProps = new JSONObject();
            permissionProjectProps.put("project", stringProp("项目名"));

            TOOLS.add(new ToolSpec("permission_list", "权限列表", "读取并校验项目 AndroidManifest.xml",
                    "读取项目 AndroidManifest.xml，返回权限列表、原内容和校验结果。"
                            + "若文件不存在会按应用默认权限创建。",
                    schema(permissionProjectProps, "project"), true, false));

            JSONObject permissionChangeProps = new JSONObject();
            permissionChangeProps.put("project", stringProp("项目名"));
            permissionChangeProps.put("permissions",
                    arrayProp("权限名数组，例如 android.permission.CAMERA；也接受 CAMERA 短名", "string"));
            TOOLS.add(new ToolSpec("permission_add", "添加权限", "向 AndroidManifest.xml 添加权限",
                    "向项目 AndroidManifest.xml 的根节点插入 uses-permission 条目，自动跳过已存在项并保留注释。"
                            + "短名（如 CAMERA）会规范化为 android.permission.CAMERA。",
                    schema(permissionChangeProps, "project", "permissions"), false, false));

            TOOLS.add(new ToolSpec("permission_remove", "移除权限", "从 AndroidManifest.xml 移除权限",
                    "从项目 AndroidManifest.xml 移除指定的根级 uses-permission 条目，保留注释和其他元素。"
                            + "不存在的权限会列在 notFound 中。",
                    schema(permissionChangeProps, "project", "permissions"), false, true));

            JSONObject permissionSearchProps = new JSONObject();
            permissionSearchProps.put("query", stringProp("搜索中文名/英文短名/全名，可留空"));
            permissionSearchProps.put("limit", integerProp("最多返回多少条，默认 30，最大 100"));
            TOOLS.add(new ToolSpec("permission_search", "搜索权限", "搜索常用权限字典",
                    "在设备权限元数据生成的常用权限字典中搜索，返回 shortName、fullName、label 和"
                            + " description，可直接把 fullName 传给 permission_add。",
                    schema(permissionSearchProps), true, false));

            TOOLS.add(new ToolSpec("editor_state", "编辑器状态", "读取当前编辑器项目、页面、文件和光标",
                    "读取当前前台编辑器状态：项目路径、当前页面、代码编辑器打开的标签和当前文件，"
                            + "以及已保存的光标位置（行/列）。IDE 在后台或前台不是编辑器时返回"
                            + " editorOpen=false。",
                    schema(new JSONObject()), true, false));

            JSONObject codeEditorStateProps = new JSONObject();
            codeEditorStateProps.put("include_text", booleanProp(
                    "是否返回当前编辑器文本，默认 true"));
            codeEditorStateProps.put("max_chars", integerProp(
                    "返回 text 的最大字符数，默认 100000，最大 200000"));
            TOOLS.add(new ToolSpec("code_editor_state", "代码编辑器状态",
                    "读取独立代码编辑器的文本、光标、草稿和运行状态",
                    "读取 Tools→代码编辑器的当前内容（若在前台）：mode（draft/manual）、"
                            + "draftFile/draftPath、selection、光标行列、text 与 preparing。"
                            + "open=false 时表示当前前台不是代码编辑器；先用 code_editor_open 打开。",
                    schema(codeEditorStateProps), true, false));

            JSONObject codeEditorOpenProps = new JSONObject();
            codeEditorOpenProps.put("mode", stringProp(
                    "draft=普通代码编辑器草稿（默认）；manual=manual_test 手动测试草稿"));
            codeEditorOpenProps.put("text", stringProp("可选的初始 Lua 文本；省略则打开现有草稿"));
            TOOLS.add(new ToolSpec("code_editor_open", "打开代码编辑器",
                    "打开 Tools→独立代码编辑器并可写入初始代码",
                    "启动独立代码编辑器（CodeEditorActivity）并等待到前台。mode=draft 使用普通 "
                            + "Tools→代码编辑器草稿；mode=manual 使用隔离的 manual_test 草稿。"
                            + "传入 text 会替换当前缓冲区并保存到对应草稿文件；不传则保留已有内容。"
                            + "返回代码编辑器状态。",
                    schema(codeEditorOpenProps), false, false));

            JSONObject codeEditorSetProps = new JSONObject();
            codeEditorSetProps.put("text", stringProp("要写入代码编辑器的完整 Lua 文本"));
            codeEditorSetProps.put("selection_start", integerProp(
                    "可选选区起点（0-based）；不传则光标在文本末尾"));
            codeEditorSetProps.put("selection_end", integerProp(
                    "可选选区终点；不传时等于 selection_start"));
            TOOLS.add(new ToolSpec("code_editor_set_text", "设置编辑器文本",
                    "替换独立代码编辑器文本并保存草稿",
                    "要求代码编辑器在前台（先 code_editor_open）。把当前缓冲区文本整体替换为 text，"
                            + "设置可选光标/选区（0-based 字符偏移），立即保存 draft.lua 或 "
                            + "manual_test.lua，并返回最新 state。",
                    schema(codeEditorSetProps, "text"), false, false));

            JSONObject codeEditorRunProps = new JSONObject();
            codeEditorRunProps.put("close_after_ms", integerProp(
                    "预览打开后等待多久自动关闭，单位毫秒；默认 3000，范围 0-30000"));
            TOOLS.add(new ToolSpec("code_editor_run", "运行代码编辑器",
                    "用代码编辑器当前代码执行 FusionActivity 预览",
                    "要求代码编辑器在前台。把当前文本保存到 draft 后写入代码编辑器内部工作区，"
                            + "调用与编辑器的“运行”按钮相同的流程打开 FusionActivity。"
                            + "预览打开后会停留 close_after_ms（默认 3000）毫秒，然后自动关闭"
                            + "预览页面，工具等待关闭后才返回 started/closed；预览输出用"
                            + " runtime_log 查看。代码编辑器保持打开。",
                    schema(codeEditorRunProps), false, false));

            JSONObject manualListProps = new JSONObject();
            manualListProps.put("category", stringProp(
                    "可选：分类 key 或中文标签，例如 基础、布局、FAS、androlua"));
            manualListProps.put("query", stringProp("可选：按标题/正文关键词过滤"));
            manualListProps.put("limit", integerProp("最多返回多少条，默认 200，最大 500"));
            TOOLS.add(new ToolSpec("lua_manual_list", "Lua 教学手册目录",
                    "列出 Lua 教学手册分类和文章目录",
                    "列出内置 assets/manual/code.zip 的 Lua 教学手册文章（离线）。返回分类与数量、"
                            + "文章 id/title/category/categoryLabel/length；省略过滤返回全部目录。"
                            + "用 lua_manual_search 查主题，lua_manual_read 读全文，"
                            + "lua_manual_open_in_code_editor 在代码编辑器中打开示例。",
                    schema(manualListProps), true, false));

            JSONObject manualSearchProps = new JSONObject();
            manualSearchProps.put("query", stringProp("要学习/搜索的关键词，中文或英文均可"));
            manualSearchProps.put("category", stringProp("可选分类过滤：基础、布局、界面、网络、FAS 等"));
            manualSearchProps.put("limit", integerProp("最多返回多少条，默认 10，最大 50"));
            TOOLS.add(new ToolSpec("lua_manual_search", "搜索 Lua 教学手册",
                    "在 Lua 教学手册中全文搜索并返回代码片段",
                    "在离线 Lua 教学手册中搜索标题/分类/正文（不区分大小写）。返回匹配的 id、标题、"
                            + "分类、match_line 和 snippet；id 可直接传给 lua_manual_read 或 "
                            + "lua_manual_open_in_code_editor。",
                    schema(manualSearchProps, "query"), true, false));

            JSONObject manualReadProps = new JSONObject();
            manualReadProps.put("id", integerProp("文章 id（lua_manual_list/search 返回）"));
            manualReadProps.put("title", stringProp("可选：文章完整标题；与 id 二选一"));
            manualReadProps.put("category", stringProp("标题重名时可选分类"));
            manualReadProps.put("start_char", integerProp("从正文第几个字符开始，默认 0"));
            manualReadProps.put("max_chars", integerProp(
                    "最多读取多少字符，默认 30000，最大 200000"));
            TOOLS.add(new ToolSpec("lua_manual_read", "阅读 Lua 教学手册",
                    "读取一篇 Lua 教学手册文章全文",
                    "按 id（推荐）或 title 读取教学文章，返回标题、分类、content、总字符数。"
                            + "长文章可传 start_char/max_chars 分段读；truncated 时把 next_start_char "
                            + "作为下一次 start_char。可用于学习 FusionApp/安卓/Lua 的用法。",
                    schema(manualReadProps), true, false));

            JSONObject manualOpenProps = new JSONObject();
            manualOpenProps.put("id", integerProp("要打开的文章 id（lua_manual_search 返回）"));
            manualOpenProps.put("title", stringProp("可选：文章完整标题；与 id 二选一"));
            manualOpenProps.put("category", stringProp("标题重名时可选分类"));
            TOOLS.add(new ToolSpec("lua_manual_open_in_code_editor", "在教学代码中学习",
                    "把 Lua 教学手册文章打开到代码编辑器，可修改运行",
                    "读取一篇 Lua 教学手册文章，把它作为 manual_test 草稿打开到独立代码编辑器"
                            + "（不影响普通 draft.lua），返回 lessonId/title 和 code_editor_state。"
                            + "之后可用 code_editor_run 运行示例或 code_editor_set_text 修改。",
                    schema(manualOpenProps), false, false));

            JSONObject projectRunProps = new JSONObject();
            projectRunProps.put("project", stringProp("项目名"));
            projectRunProps.put("page", stringProp("要运行的页面名，默认 main"));
            projectRunProps.put("args", prop("array",
                    "按顺序作为 ... 传给页面 main.lua 的参数；支持字符串、数字、布尔、null、数组和对象"));
            projectRunProps.put("close_after_ms",
                    integerProp("预览停留多少毫秒后自动关闭，默认 3000，范围 0-30000"));
            TOOLS.add(new ToolSpec("project_run", "运行项目", "在 IDE 中预览运行项目页面",
                    "启动 FusionActivity 预览指定页面（默认 main），等同于编辑器里的运行按钮；"
                            + "预览打开后会停留 close_after_ms（默认 3000）毫秒，然后自动关闭预览页面，"
                            + "工具会等待页面关闭后再返回。args 数组会按顺序作为 ... 传给页面 main.lua。"
                            + "每次运行生成 runId，runtime_log 可按 run_id 筛选日志。",
                    schema(projectRunProps, "project"), false, false));

            JSONObject runtimeLogProps = new JSONObject();
            runtimeLogProps.put("limit", integerProp("最多返回多少条，默认 50，最大 1000"));
            runtimeLogProps.put("errors_only", booleanProp("只看错误条目，默认 false"));
            runtimeLogProps.put("run_id", stringProp("只查看某次 project_run 的日志；省略则查看所有批次"));
            TOOLS.add(new ToolSpec("runtime_log", "运行日志", "读取预览调试控制台最近输出",
                    "读取预览调试控制台捕获的最近 print/error/assert/系统输出，适合查看"
                            + "project_run 后的运行报错。每条日志带 runId；errors_only=true 时只返回"
                            + "错误条目，run_id 可只筛选某个运行批次。",
                    schema(runtimeLogProps), true, false));

            JSONObject deviceLogcatProps = new JSONObject();
            deviceLogcatProps.put("lines", integerProp("读取最近多少行，默认 200，最大 2000"));
            deviceLogcatProps.put("all", booleanProp("是否尝试读取全机日志，默认 false（仅本 IDE 进程）"));
            deviceLogcatProps.put("tag", stringProp("可选日志标签，例如 FusionMcp"));
            TOOLS.add(new ToolSpec("device_logcat", "设备日志", "读取 Android logcat",
                    "读取当前设备的 logcat。默认只读取本 IDE 进程，适合查看预览/构建日志；"
                            + "all=true 会尝试读取全机日志，普通安装包通常需要 READ_LOGS 或 root 权限；"
                            + "tag 可只过滤某个日志标签。",
                    schema(deviceLogcatProps), true, false));

            JSONObject apiClassProps = new JSONObject();
            apiClassProps.put("class", stringProp(
                    "完整类名（如 android.app.Activity、androidx.core.app.NotificationCompat$Builder）"
                            + "或框架别名（FusionActivity、UiManager、FusionUtil、Loader、R.id）；"
                            + "内部类可用 $ 或 ."));
            apiClassProps.put("project", stringProp(
                    "可选项目名；用于检查该项目的 libs/*.dex。省略时若编辑器打开则使用当前项目"));
            apiClassProps.put("query", stringProp(
                    "按成员名、完整签名或类型关键词过滤，大小写不敏感；省略返回全部成员"));
            apiClassProps.put("include_inherited", booleanProp(
                    "是否包含继承的 public/protected 成员，默认 false（仅本类声明）"));
            apiClassProps.put("limit", integerProp("每种成员最多返回多少条，默认 1000，最大 2000"));
            TOOLS.add(new ToolSpec("api_class", "查询 Java 类",
                    "查 Java/Android 类的方法、字段、构造器和来源",
                    "不启动预览，只读离线查询 Java/Android 类的完整签名（含重载）。"
                            + "返回来源：框架 / 项目 libs/*.dex / AndroidX / SDK / 第三方库；"
                            + "指定 project 可额外检查项目 libs/*.dex。结果按类元数据缓存，"
                            + "查不到时在 reason 中返回原因。",
                    schema(apiClassProps, "class"), true, false));

            JSONObject apiLuaProps = new JSONObject();
            apiLuaProps.put("query", stringProp(
                    "要检索的关键词；省略时只列出内置 Lua 文件"));
            apiLuaProps.put("file", stringProp(
                    "可选文件名/相对路径过滤，例如 loadlayout.lua 或 socket/"));
            apiLuaProps.put("case_sensitive", booleanProp("是否区分大小写，默认 false"));
            apiLuaProps.put("limit", integerProp("最多返回多少行/文件，默认 50，最大 200"));
            apiLuaProps.put("context_lines", integerProp(
                    "每个匹配片段上下文源码行数，默认 1，范围 0-3"));
            TOOLS.add(new ToolSpec("api_lua_source", "查询内置 Lua 源码",
                    "按关键词检索内置 Lua 源码片段",
                    "读取 app_lua 中的内置 Lua 运行时源码（loadlayout.lua、editor.lua、socket/*.lua 等），"
                            + "按关键词返回文件名、行号、匹配行和上下文片段。"
                            + "只读离线，源码索引缓存。",
                    schema(apiLuaProps), true, false));

            JSONObject apiThemeProps = new JSONObject();
            apiThemeProps.put("query", stringProp(
                    "按字段路径、含义或合法取值过滤，大小写不敏感"));
            apiThemeProps.put("field", stringProp(
                    "只查指定字段路径，如 drawerStyle.width 或 statusBarDark"));
            TOOLS.add(new ToolSpec("api_theme_schema", "查询主题字段",
                    "列出 theme/*.json 字段含义与合法取值",
                    "列出 theme/*.json 的所有字段、含义、单位、合法取值和示例，"
                            + "来源为 ThemeConfig 与内置默认主题。只读离线，schema 缓存。",
                    schema(apiThemeProps), true, false));

        } catch (JSONException error) {
            throw new ExceptionInInitializerError(error);
        }
    }

    private McpTools() {
    }

    public static int count() {
        return TOOLS.size();
    }

    public static boolean hasTool(String name) {
        for (ToolSpec tool : TOOLS) {
            if (tool.name.equals(name)) {
                return true;
            }
        }
        return false;
    }

    public static JSONArray listTools() throws JSONException {
        JSONArray tools = new JSONArray();
        for (ToolSpec tool : TOOLS) {
            JSONObject json = new JSONObject();
            json.put("name", tool.name);
            json.put("title", tool.title);
            json.put("description", tool.description);
            json.put("inputSchema", tool.schema);
            JSONObject annotations = new JSONObject();
            annotations.put("readOnlyHint", tool.readOnly);
            annotations.put("destructiveHint", tool.destructive);
            annotations.put("openWorldHint", false);
            json.put("annotations", annotations);
            tools.put(json);
        }
        return tools;
    }

    public static String uiSummary() {
        StringBuilder builder = new StringBuilder();
        for (ToolSpec tool : TOOLS) {
            if (builder.length() > 0) {
                builder.append('\n');
            }
            builder.append(tool.name).append("  ").append(tool.summary);
        }
        return builder.toString();
    }

    public static Object execute(Context context, String name, JSONObject args) throws Exception {
        switch (name) {
            case "project_list":
                return projectList(context);
            case "project_create":
                return projectCreate(context, args);
            case "project_clone":
                return projectClone(context, args);
            case "project_icon_set":
                return projectIconSet(context, args);
            case "project_get":
                return projectGet(context, args);
            case "file_list":
                return fileList(context, args);
            case "file_read":
                return fileRead(context, args);
            case "file_write":
                return fileWrite(context, args);
            case "file_delete":
                return fileDelete(context, args);
            case "file_patch":
                return filePatch(context, args);
            case "file_search":
                return fileSearch(context, args);
            case "project_open":
                return projectOpen(context, args);
            case "icon_search":
                return McpIconTools.search(context, args);
            case "icon_import":
                return iconImport(context, args);
            case "topbar_menu_add":
                return topbarMenuAdd(context, args);
            case "topbar_menu_update":
                return topbarMenuUpdate(context, args);
            case "topbar_menu_remove":
                return topbarMenuRemove(context, args);
            case "tab_update":
                return tabUpdate(context, args);
            case "lua_check":
                return McpLua.check(args);
            case "page_create":
                return pageCreate(context, args);
            case "page_delete":
                return pageDelete(context, args);
            case "app_config_update":
                return appConfigUpdate(context, args);
            case "permission_list":
                return permissionList(context, args);
            case "permission_add":
                return permissionAdd(context, args);
            case "permission_remove":
                return permissionRemove(context, args);
            case "permission_search":
                return permissionSearch(context, args);
            case "editor_state":
                return McpEditorTools.state(context);
            case "code_editor_state":
                return McpCodeEditorTools.state(context, args);
            case "code_editor_open":
                return McpCodeEditorTools.open(context, args);
            case "code_editor_set_text":
                return McpCodeEditorTools.setText(context, args);
            case "code_editor_run":
                return McpCodeEditorTools.run(context, args);
            case "lua_manual_list":
                return McpLuaManualTools.list(context, args);
            case "lua_manual_search":
                return McpLuaManualTools.search(context, args);
            case "lua_manual_read":
                return McpLuaManualTools.read(context, args);
            case "lua_manual_open_in_code_editor":
                return McpLuaManualTools.openInCodeEditor(context, args);
            case "project_run":
                return projectRun(context, args);
            case "runtime_log":
                return McpDeviceTools.runtimeLog(args);
            case "device_logcat":
                return McpDeviceTools.logcat(args);
            case "api_class":
                return McpApiBrowser.apiClass(context, args);
            case "api_lua_source":
                return McpApiBrowser.apiLuaSource(context, args);
            case "api_theme_schema":
                return McpApiBrowser.apiThemeSchema(context, args);
            default:
                throw new IllegalArgumentException("Unknown tool: " + name);
        }
    }

    private static JSONObject projectList(Context context) throws Exception {
        File root = projectsRoot(context);
        JSONArray projects = new JSONArray();
        File[] children = root.listFiles();
        if (children != null) {
            List<File> directories = new ArrayList<>();
            for (File child : children) {
                if (child.isDirectory() && !child.getName().startsWith(".")) {
                    directories.add(child);
                }
            }
            Collections.sort(directories, byName());
            for (File directory : directories) {
                JSONObject item = new JSONObject();
                item.put("name", directory.getName());
                item.put("pages", countDirectories(new File(directory, "pages")));
                item.put("has_app_json", new File(directory, "app.json").isFile());
                projects.put(item);
            }
        }
        JSONObject result = new JSONObject();
        result.put("projects", projects);
        return result;
    }

    private static JSONObject projectGet(Context context, JSONObject args) throws Exception {
        String projectName = requireString(args, "project").trim();
        File project = resolveProject(context, projectName);
        JSONObject result = new JSONObject();
        result.put("name", project.getName());

        File appFile = new File(project, "app.json");
        if (appFile.isFile()) {
            try {
                Object parsed = parseJson(readTextFile(appFile, MAX_READ_BYTES));
                if (parsed instanceof JSONObject) {
                    result.put("appConfig", parsed);
                } else {
                    result.put("appConfigError", "app.json 不是 JSON 对象");
                }
            } catch (Exception error) {
                result.put("appConfigError", message(error));
            }
        }

        JSONArray pages = new JSONArray();
        File pagesDir = new File(project, "pages");
        File[] pageDirs = pagesDir.listFiles();
        if (pageDirs != null) {
            List<File> sortedPages = new ArrayList<>();
            for (File pageDirsItem : pageDirs) {
                if (pageDirsItem.isDirectory()) {
                    sortedPages.add(pageDirsItem);
                }
            }
            Collections.sort(sortedPages, byName());
            for (File pageDir : sortedPages) {
                JSONObject page = new JSONObject();
                page.put("name", pageDir.getName());
                page.put("main_lua", new File(pageDir, "main.lua").isFile());
                page.put("view_json", new File(pageDir, "view.json").isFile());
                pages.put(page);
            }
        }
        result.put("pages", pages);
        return result;
    }

    private static JSONObject fileList(Context context, JSONObject args) throws Exception {
        String projectName = requireString(args, "project").trim();
        File project = resolveProject(context, projectName);
        String requestedPath = optionalString(args, "path", "");
        boolean recursive = optionalBoolean(args, "recursive", false);
        File target = resolveFile(project, requestedPath);
        if (!target.exists()) {
            throw new IllegalArgumentException("路径不存在: " + requestedPath);
        }

        JSONArray entries = new JSONArray();
        boolean[] truncated = new boolean[]{false};
        if (target.isFile()) {
            entries.put(entry(project, target));
        } else if (recursive) {
            collectEntries(project, target, entries, 0, truncated);
        } else {
            for (File child : sortedChildren(target)) {
                if (entries.length() >= MAX_LIST_ENTRIES) {
                    truncated[0] = true;
                    break;
                }
                if (!isInside(project, child)) {
                    continue;
                }
                entries.put(entry(project, child));
            }
        }

        JSONObject result = new JSONObject();
        result.put("project", projectName);
        result.put("path", relativePath(project, target));
        result.put("recursive", recursive);
        result.put("entries", entries);
        result.put("truncated", truncated[0]);
        return result;
    }

    private static JSONObject fileRead(Context context, JSONObject args) throws Exception {
        String projectName = requireString(args, "project").trim();
        File project = resolveProject(context, projectName);
        String requestedPath = requireString(args, "path");
        File file = resolveFile(project, requestedPath);
        if (!file.isFile()) {
            throw new IllegalArgumentException("不是文件: " + requestedPath);
        }

        String content = readTextFile(file, MAX_READ_BYTES);
        String[] lines = content.split("\n", -1);
        int totalLines = content.isEmpty() ? 0 : lines.length;
        boolean hasStart = args.has("start_line") && !args.isNull("start_line");
        boolean hasEnd = args.has("end_line") && !args.isNull("end_line");
        int start = hasStart ? args.optInt("start_line", 1) : 1;
        int end = hasEnd ? args.optInt("end_line", totalLines) : totalLines;

        String outputContent;
        int outputStart;
        int outputEnd;
        if (totalLines == 0) {
            outputContent = "";
            outputStart = 0;
            outputEnd = 0;
        } else {
            if (start < 1 || end < 1) {
                throw new IllegalArgumentException("start_line/end_line 必须大于等于 1");
            }
            if (start > totalLines) {
                throw new IllegalArgumentException("start_line 超过文件总行数 " + totalLines);
            }
            end = Math.min(end, totalLines);
            if (end < start) {
                throw new IllegalArgumentException("end_line 不能小于 start_line");
            }
            if (!hasStart && !hasEnd) {
                outputContent = content;
            } else {
                StringBuilder builder = new StringBuilder();
                for (int i = start - 1; i < end; i++) {
                    if (i > start - 1) {
                        builder.append('\n');
                    }
                    builder.append(lines[i]);
                }
                outputContent = builder.toString();
            }
            outputStart = start;
            outputEnd = end;
        }

        boolean truncated = false;
        if (outputContent.length() > MAX_OUTPUT_CHARS) {
            int cut = MAX_OUTPUT_CHARS;
            if (cut > 0 && Character.isHighSurrogate(outputContent.charAt(cut - 1))) {
                cut--;
            }
            outputContent = outputContent.substring(0, cut);
            truncated = true;
        }

        JSONObject result = new JSONObject();
        result.put("project", projectName);
        result.put("path", requestedPath.replace('\\', '/'));
        result.put("start_line", outputStart);
        result.put("end_line", outputEnd);
        result.put("total_lines", totalLines);
        result.put("truncated", truncated);
        result.put("content", outputContent);
        return result;
    }

    private static JSONObject fileWrite(Context context, JSONObject args) throws Exception {
        String projectName = requireString(args, "project").trim();
        File project = resolveProject(context, projectName);
        String requestedPath = requireString(args, "path");
        String content = requireString(args, "content");
        boolean createDirs = optionalBoolean(args, "create_dirs", true);
        File file = resolveFile(project, requestedPath);
        if (file.equals(project) || file.isDirectory()) {
            throw new IllegalArgumentException("目标路径是目录，无法写入: " + requestedPath);
        }
        if (content.indexOf('\0') >= 0) {
            throw new IllegalArgumentException("content 不能包含 NUL 字符");
        }
        byte[] data = content.getBytes(StandardCharsets.UTF_8);
        if (data.length > MAX_WRITE_BYTES) {
            throw new IllegalArgumentException("写入内容超过 2MB 限制");
        }

        File parent = file.getParentFile();
        if (parent == null) {
            throw new IllegalArgumentException("目标路径没有父目录");
        }
        if (!parent.isDirectory()) {
            if (!createDirs) {
                throw new IllegalArgumentException("父目录不存在，且 create_dirs=false");
            }
            if (!parent.mkdirs() && !parent.isDirectory()) {
                throw new IOException("无法创建目录: " + parent.getAbsolutePath());
            }
        }

        boolean existed = file.exists();
        // Close the project editor first: its onPause/onStop saves the old
        // in-memory buffer, which must finish before the AI content is written.
        boolean returnedToHome = McpActivityTracker.leaveEditorForAiEdit();
        try (FileOutputStream output = new FileOutputStream(file)) {
            output.write(data);
        }

        JSONObject result = new JSONObject();
        result.put("project", projectName);
        result.put("path", relativePath(project, file));
        result.put("bytes", data.length);
        result.put("created", !existed);
        result.put("returnedToHome", returnedToHome);
        refreshProjectList();
        return result;
    }

    private static JSONObject fileDelete(Context context, JSONObject args) throws Exception {
        String projectName = requireString(args, "project").trim();
        File project = resolveProject(context, projectName);
        String requestedPath = requireString(args, "path");
        File file = resolveFile(project, requestedPath);
        if (!file.exists()) {
            throw new IllegalArgumentException("文件不存在: " + requestedPath);
        }
        if (!file.isFile()) {
            throw new IllegalArgumentException("只能删除文件，不能删除目录: " + requestedPath);
        }

        // Close the project editor first and wait for its onStop/onDestroy save.
        // Otherwise that pending save could recreate the file after we delete it.
        boolean returnedToHome = McpActivityTracker.leaveEditorForAiEdit();
        if (!file.exists()) {
            throw new IllegalArgumentException("文件不存在: " + requestedPath);
        }
        if (!file.isFile()) {
            throw new IllegalArgumentException("只能删除文件，不能删除目录: " + requestedPath);
        }
        if (!file.delete() || file.exists()) {
            throw new IOException("无法删除文件: " + relativePath(project, file));
        }

        JSONObject result = new JSONObject();
        result.put("project", projectName);
        result.put("path", relativePath(project, file));
        result.put("deleted", true);
        result.put("returnedToHome", returnedToHome);
        refreshProjectList();
        return result;
    }

    private static JSONObject filePatch(Context context, JSONObject args) throws Exception {
        String projectName = requireString(args, "project").trim();
        File project = resolveProject(context, projectName);
        String requestedPath = requireString(args, "path");
        File file = resolveFile(project, requestedPath);
        if (!file.isFile()) {
            throw new IllegalArgumentException("不是文件: " + requestedPath);
        }
        JSONArray edits = args.optJSONArray("edits");
        if (edits == null || edits.length() == 0) {
            throw new IllegalArgumentException("edits 必须是非空数组");
        }

        // Let the open editor flush/finish before reading: the patch must apply
        // to the final disk text, not to a stale copy that gets saved later.
        boolean returnedToHome = McpActivityTracker.leaveEditorForAiEdit();
        String text = readTextFile(file, MAX_READ_BYTES);
        int applied = 0;
        for (int i = 0; i < edits.length(); i++) {
            JSONObject edit = edits.optJSONObject(i);
            if (edit == null) {
                throw new IllegalArgumentException("第 " + (i + 1) + " 处 edits 不是对象");
            }
            String oldText = requireString(edit, "oldText");
            if (oldText.isEmpty()) {
                throw new IllegalArgumentException("第 " + (i + 1) + " 处 oldText 不能为空");
            }
            String newText = optionalString(edit, "newText", "");
            boolean replaceAll = optionalBoolean(edit, "replaceAll", false);
            int first = text.indexOf(oldText);
            if (first < 0) {
                throw new IllegalArgumentException("第 " + (i + 1) + " 处未找到 oldText: "
                        + preview(oldText));
            }
            int second = text.indexOf(oldText, first + oldText.length());
            if (second >= 0 && !replaceAll) {
                throw new IllegalArgumentException("第 " + (i + 1) + " 处 oldText 匹配到多处，"
                        + "请补充上下文或设置 replaceAll=true: " + preview(oldText));
            }
            if (replaceAll) {
                text = text.replace(oldText, newText);
            } else {
                text = text.substring(0, first) + newText
                        + text.substring(first + oldText.length());
            }
            applied++;
        }

        if (text.indexOf('\0') >= 0) {
            throw new IllegalArgumentException("修改结果包含 NUL 字符");
        }
        byte[] data = text.getBytes(StandardCharsets.UTF_8);
        if (data.length > MAX_WRITE_BYTES) {
            throw new IllegalArgumentException("修改结果超过 2MB 限制");
        }
        try (FileOutputStream output = new FileOutputStream(file)) {
            output.write(data);
        }

        JSONObject result = new JSONObject();
        result.put("project", projectName);
        result.put("path", relativePath(project, file));
        result.put("applied", applied);
        result.put("bytes", data.length);
        result.put("returnedToHome", returnedToHome);
        refreshProjectList();
        return result;
    }

    private static JSONObject fileSearch(Context context, JSONObject args) throws Exception {
        String projectName = requireString(args, "project").trim();
        File project = resolveProject(context, projectName);
        String query = requireString(args, "query");
        if (query.isEmpty()) {
            throw new IllegalArgumentException("query 不能为空");
        }
        if (query.indexOf('\n') >= 0 || query.indexOf('\r') >= 0) {
            throw new IllegalArgumentException("搜索按行进行，query 不能包含换行");
        }
        String requestedPath = optionalString(args, "path", "");
        boolean regex = optionalBoolean(args, "regex", false);
        boolean caseSensitive = optionalBoolean(args, "case_sensitive", true);
        int maxResults = optionalInt(args, "max_results", 50);
        maxResults = Math.max(1, Math.min(maxResults, 200));

        File target = resolveFile(project, requestedPath);
        if (!target.exists()) {
            throw new IllegalArgumentException("路径不存在: " + requestedPath);
        }

        Pattern pattern;
        try {
            int flags = caseSensitive ? 0 : Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;
            pattern = Pattern.compile(regex ? query : Pattern.quote(query), flags);
        } catch (PatternSyntaxException error) {
            throw new IllegalArgumentException("无效正则表达式: " + message(error));
        }

        List<File> files = new ArrayList<>();
        boolean[] truncated = new boolean[]{false};
        if (target.isFile()) {
            files.add(target);
        } else {
            collectFiles(project, target, files, 0, truncated);
        }
        Collections.sort(files, new Comparator<File>() {
            @Override
            public int compare(File left, File right) {
                return left.getPath().compareTo(right.getPath());
            }
        });

        JSONArray matches = new JSONArray();
        outer:
        for (File file : files) {
            String text;
            try {
                text = readTextFile(file, MAX_SEARCH_FILE_BYTES);
            } catch (Exception ignored) {
                continue;
            }
            String[] lines = text.split("\n", -1);
            for (int lineIndex = 0; lineIndex < lines.length; lineIndex++) {
                String line = lines[lineIndex];
                Matcher matcher = pattern.matcher(line);
                while (matcher.find()) {
                    JSONObject match = new JSONObject();
                    match.put("path", relativePath(project, file));
                    match.put("line", lineIndex + 1);
                    match.put("column", matcher.start() + 1);
                    match.put("text", abbreviateLine(line));
                    matches.put(match);
                    if (matches.length() >= maxResults) {
                        truncated[0] = true;
                        break outer;
                    }
                }
            }
        }

        JSONObject result = new JSONObject();
        result.put("project", projectName);
        result.put("query", query);
        result.put("path", relativePath(project, target));
        result.put("matches", matches);
        result.put("truncated", truncated[0]);
        return result;
    }

    private static JSONObject projectValidate(Context context, JSONObject args) throws Exception {
        String projectName = requireString(args, "project").trim();
        File project = resolveProject(context, projectName);
        JSONArray issues = new JSONArray();

        File appFile = new File(project, "app.json");
        if (!appFile.isFile()) {
            issues.put("缺少 app.json");
        } else {
            try {
                Object parsed = parseJson(readTextFile(appFile, MAX_READ_BYTES));
                if (!(parsed instanceof JSONObject)) {
                    issues.put("app.json 不是 JSON 对象");
                }
            } catch (Exception error) {
                issues.put("app.json 解析失败: " + message(error));
            }
        }

        File pagesDir = new File(project, "pages");
        if (!pagesDir.isDirectory()) {
            issues.put("缺少 pages 目录");
        } else {
            File[] pageDirs = pagesDir.listFiles();
            List<File> sortedPages = new ArrayList<>();
            if (pageDirs != null) {
                for (File pageDir : pageDirs) {
                    if (pageDir.isDirectory()) {
                        sortedPages.add(pageDir);
                    }
                }
            }
            Collections.sort(sortedPages, byName());
            if (sortedPages.isEmpty()) {
                issues.put("pages 目录下没有页面");
            }
            for (File pageDir : sortedPages) {
                String page = pageDir.getName();
                if (!new File(pageDir, "main.lua").isFile()) {
                    issues.put("页面 " + page + " 缺少 main.lua");
                }
                File viewFile = new File(pageDir, "view.json");
                if (!viewFile.isFile()) {
                    issues.put("页面 " + page + " 缺少 view.json");
                } else {
                    try {
                        Object parsed = parseJson(readTextFile(viewFile, MAX_READ_BYTES));
                        if (!(parsed instanceof JSONObject) && !(parsed instanceof JSONArray)) {
                            issues.put("页面 " + page + " 的 view.json 内容无效");
                        }
                    } catch (Exception error) {
                        issues.put("页面 " + page + " 的 view.json 解析失败: " + message(error));
                    }
                }
            }
        }

        JSONObject result = new JSONObject();
        result.put("project", projectName);
        result.put("ok", issues.length() == 0);
        result.put("issues", issues);
        return result;
    }

    private static JSONObject projectOpen(Context context, JSONObject args) throws Exception {
        String projectName = requireString(args, "project").trim();
        File project = resolveProject(context, projectName);
        try {
            Intent intent = EditorActivity.p.a(context, project.getAbsolutePath());
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } catch (Exception error) {
            Log.w(TAG, "Unable to open project in IDE", error);
            throw new IllegalStateException("无法在 IDE 中打开项目（应用可能处于后台限制）: "
                    + message(error));
        }
        JSONObject result = new JSONObject();
        result.put("project", projectName);
        result.put("opened", true);
        return result;
    }

    private static JSONObject projectRun(Context context, JSONObject args) throws Exception {
        String projectName = requireString(args, "project").trim();
        File project = resolveProject(context, projectName);
        String pageName = optionalString(args, "page", "main");
        pageName = pageName == null ? "main" : pageName.trim();
        if (pageName.isEmpty()) {
            pageName = "main";
        }
        File pageDir = resolvePageDir(project, pageName);
        if (!new File(pageDir, "main.lua").isFile()) {
            throw new IllegalArgumentException("页面缺少 main.lua: " + pageName);
        }
        JSONArray argsArray = null;
        if (args.has("args") && !args.isNull("args")) {
            Object rawArgs = args.opt("args");
            if (!(rawArgs instanceof JSONArray)) {
                throw new IllegalArgumentException("args 必须是数组");
            }
            argsArray = (JSONArray) rawArgs;
        }
        Object[] pageArgs = argsArray == null ? null : toSerializableArgs(argsArray);
        int closeAfterMs = optionalInt(args, "close_after_ms", 3000);
        closeAfterMs = Math.max(0, Math.min(closeAfterMs, 30000));
        String runId = "run-" + Long.toString(System.currentTimeMillis(), 36) + "-"
                + RUN_SEQUENCE.incrementAndGet();
        DebugConsole.setCurrentRunId(runId);
        DebugConsole.addSystemMarker("MCP project_run " + runId + " " + projectName + "/"
                + pageName + (pageArgs == null ? "" : " args=" + pageArgs.length));
        Activity previousActivity = McpActivityTracker.getResumedActivity();
        if (previousActivity != null
                && (previousActivity.isFinishing() || previousActivity.isDestroyed())) {
            previousActivity = null;
        }
        try {
            if (previousActivity != null) {
                Intent intent = FusionActivity.getIntent(
                        previousActivity, project.getAbsolutePath(), pageName);
                if (pageArgs != null) {
                    intent.putExtra("args", (Serializable) pageArgs);
                }
                previousActivity.startActivity(intent);
            } else {
                Intent intent = FusionActivity.getIntent(
                        context, project.getAbsolutePath(), pageName);
                if (pageArgs != null) {
                    intent.putExtra("args", (Serializable) pageArgs);
                }
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(intent);
            }
        } catch (Exception error) {
            Log.w(TAG, "Unable to run preview", error);
            throw new IllegalStateException("无法启动项目预览: " + message(error), error);
        }
        try {
            autoClosePreview(previousActivity, closeAfterMs, runId);
        } catch (Exception error) {
            throw new IllegalStateException("无法自动关闭预览页面: " + message(error), error);
        }
        JSONObject result = new JSONObject();
        result.put("project", projectName);
        result.put("page", pageName);
        result.put("started", true);
        result.put("runId", runId);
        result.put("argsCount", pageArgs == null ? 0 : pageArgs.length);
        result.put("closed", true);
        result.put("closeAfterMs", closeAfterMs);
        return result;
    }

    private static void autoClosePreview(Activity previous, int closeAfterMs, String runId)
            throws Exception {
        autoClosePreview(previous, closeAfterMs, runId, "project_run");
    }

    static void autoClosePreview(Activity previous, int closeAfterMs, String runId, String label)
            throws Exception {
        long openDeadline = SystemClock.uptimeMillis() + 8000;
        Activity detected = null;
        while (SystemClock.uptimeMillis() < openDeadline) {
            Activity current = McpActivityTracker.getResumedActivity();
            if (current instanceof FusionActivity && current != previous) {
                detected = current;
                break;
            }
            SystemClock.sleep(50);
        }
        if (detected == null) {
            throw new IllegalStateException("未检测到新打开的预览页面");
        }
        final Activity preview = detected;
        long closeAt = SystemClock.uptimeMillis() + closeAfterMs;
        while (SystemClock.uptimeMillis() < closeAt) {
            if (preview.isFinishing() || preview.isDestroyed()) {
                break;
            }
            SystemClock.sleep(50);
        }
        if (!preview.isFinishing() && !preview.isDestroyed()) {
            preview.runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    if (!preview.isFinishing() && !preview.isDestroyed()) {
                        preview.finish();
                    }
                }
            });
            long finishDeadline = SystemClock.uptimeMillis() + 3000;
            while (!preview.isFinishing() && !preview.isDestroyed()
                    && SystemClock.uptimeMillis() < finishDeadline) {
                SystemClock.sleep(50);
            }
        }
        if (!preview.isFinishing() && !preview.isDestroyed()) {
            throw new IllegalStateException("预览页面关闭超时");
        }
        DebugConsole.addSystemMarker("MCP " + label + " " + runId + " preview closed");
    }

    private static JSONObject projectCreate(Context context, JSONObject args) throws Exception {
        String name = requireString(args, "name").trim();
        validateNewProjectName(name);
        File root = projectsRoot(context).getCanonicalFile();
        File projectDir = new File(root, name).getCanonicalFile();
        if (!isInside(root, projectDir) || projectDir.equals(root)) {
            throw new IllegalArgumentException("非法项目路径: " + name);
        }
        if (projectDir.exists()) {
            throw new IllegalArgumentException("项目已存在: " + name);
        }
        String appName = optionalString(args, "app_name", null);
        appName = appName == null ? name : appName.trim();
        if (appName.isEmpty() || appName.indexOf('\0') >= 0) {
            throw new IllegalArgumentException("app_name 不能为空");
        }
        String packageName = optionalString(args, "package_name", null);
        packageName = packageName == null ? null : packageName.trim();
        if (packageName == null || packageName.isEmpty()) {
            packageName = defaultPackageName(name);
        } else if (!isValidPackageName(packageName)) {
            throw new IllegalArgumentException("package_name 不是合法 Android 包名: " + packageName);
        }
        String templateName = optionalString(args, "template", "basic");
        templateName = templateName == null ? "basic" : templateName.trim();
        if (templateName.isEmpty()) {
            templateName = "basic";
        }
        if (!isKnownPageTemplate(templateName)) {
            throw new IllegalArgumentException("未知页面模板: " + templateName
                    + "；可选 basic/empty/custom/drawer/bottom/tab");
        }
        File templateDir = ensurePageTemplate(context, templateName);
        boolean created;
        try {
            created = new net.fusionapp.project.b(projectDir)
                    .c(context, appName, packageName, templateDir);
        } catch (Throwable error) {
            cleanupCreatedProject(root, projectDir);
            throw new IllegalStateException("创建项目失败: " + message(error), error);
        }
        if (!created || !new File(projectDir, "app.json").isFile()
                || !new File(projectDir, "pages/main/main.lua").isFile()) {
            cleanupCreatedProject(root, projectDir);
            throw new IllegalStateException("创建项目失败：未生成必需文件");
        }
        try {
            PermissionXml.ensureDefault(context, projectDir);
        } catch (Throwable ignored) {
        }
        refreshProjectList();
        JSONObject result = new JSONObject();
        result.put("project", name);
        result.put("path", projectDir.getAbsolutePath());
        result.put("appName", appName);
        result.put("packageName", packageName);
        result.put("template", templateName);
        result.put("created", true);
        return result;
    }

    private static JSONObject projectClone(Context context, JSONObject args) throws Exception {
        String sourceName = requireString(args, "source").trim();
        File source = resolveProject(context, sourceName);
        String targetName = requireString(args, "name").trim();
        validateNewProjectName(targetName);
        File root = projectsRoot(context).getCanonicalFile();
        File target = new File(root, targetName).getCanonicalFile();
        if (!isInside(root, target) || target.equals(root)) {
            throw new IllegalArgumentException("非法目标项目路径: " + targetName);
        }
        if (target.exists()) {
            throw new IllegalArgumentException("项目已存在: " + targetName);
        }
        if (!new File(source, "app.json").isFile()) {
            throw new IllegalArgumentException("源项目缺少 app.json: " + sourceName);
        }
        String appName = optionalString(args, "app_name", null);
        appName = appName == null ? null : appName.trim();
        if (appName != null && appName.isEmpty()) {
            throw new IllegalArgumentException("app_name 不能为空");
        }
        String packageName = optionalString(args, "package_name", null);
        packageName = packageName == null ? null : packageName.trim();
        if (packageName != null && packageName.isEmpty()) {
            packageName = null;
        }
        if (packageName != null && !isValidPackageName(packageName)) {
            throw new IllegalArgumentException("package_name 不是合法 Android 包名: " + packageName);
        }
        long[] stats;
        try {
            stats = copyProjectTree(source, target);
        } catch (Throwable error) {
            cleanupCreatedProject(root, target);
            throw new IllegalStateException("克隆项目失败: " + message(error), error);
        }
        if (appName != null || packageName != null) {
            try {
                JSONObject update = new JSONObject();
                update.put("project", targetName);
                if (appName != null) {
                    update.put("name", appName);
                }
                if (packageName != null) {
                    update.put("package_name", packageName);
                }
                appConfigUpdate(context, update);
            } catch (Throwable error) {
                cleanupCreatedProject(root, target);
                throw new IllegalStateException("克隆项目后修改应用配置失败: "
                        + message(error), error);
            }
        }
        refreshProjectList();
        JSONObject result = new JSONObject();
        result.put("source", sourceName);
        result.put("project", targetName);
        result.put("path", target.getAbsolutePath());
        result.put("files", stats[0]);
        result.put("bytes", stats[1]);
        result.put("appName", appName == null ? readAppConfigString(target, "name") : appName);
        result.put("packageName", packageName == null
                ? readAppConfigString(target, "packageName") : packageName);
        result.put("cloned", true);
        return result;
    }

    private static void refreshProjectList() {
        try {
            ProjectListRefresh.refreshHome();
        } catch (Throwable ignored) {
        }
    }

    private static JSONObject projectIconSet(Context context, JSONObject args) throws Exception {
        String projectName = requireString(args, "project").trim();
        File project = resolveProject(context, projectName);
        String iconSpec = requireString(args, "icon").trim();
        if (iconSpec.isEmpty()) {
            throw new IllegalArgumentException("icon 不能为空");
        }
        int size = optionalInt(args, "size", 512);
        size = Math.max(48, Math.min(size, 1024));
        File iconFile = resolveFile(project, "icon.png");
        if (iconFile.isDirectory()) {
            throw new IllegalArgumentException("项目根目录的 icon.png 是目录，无法写入");
        }
        if (iconSpec.indexOf('/') < 0 && iconSpec.indexOf('\\') < 0) {
            File image = resolveFile(project, "images/" + iconSpec);
            if (image.isFile()) {
                copyFile(image, iconFile);
                JSONObject result = new JSONObject();
                result.put("project", projectName);
                result.put("icon", iconSpec);
                result.put("iconSource", "project_image");
                result.put("iconPath", "icon.png");
                result.put("bytes", iconFile.length());
                return result;
            }
        }
        boolean networkSource = McpIconTools.isNetworkRef(iconSpec);
        IconEntry entry = networkSource
                ? McpIconTools.resolveNetworkRef(iconSpec)
                : findMaterialIcon(context, iconSpec);
        if (entry == null) {
            throw new IllegalArgumentException("找不到图标: " + iconSpec
                    + "。请用 icon_search(source=local 或 network) 查询图标仓库，"
                    + "或传入项目 images 中已有的文件名。");
        }
        String backgroundText = optionalString(args, "background", null);
        String foregroundText = optionalString(args, "foreground", null);
        int background = parseIconColor(backgroundText, "background");
        int foreground;
        if (foregroundText != null && !foregroundText.trim().isEmpty()) {
            foreground = parseIconColor(foregroundText, "foreground");
        } else {
            foreground = background == Color.TRANSPARENT ? Color.BLACK : Color.WHITE;
        }
        renderMaterialIcon(entry, iconFile, size, background, foreground);
        JSONObject result = new JSONObject();
        result.put("project", projectName);
        result.put("icon", iconSpec);
        result.put("iconSource", networkSource ? "network" : "material");
        result.put("iconPath", "icon.png");
        result.put("size", size);
        result.put("background", colorText(background));
        result.put("foreground", colorText(foreground));
        result.put("bytes", iconFile.length());
        return result;
    }

    private static JSONObject iconSearch(Context context, JSONObject args) throws Exception {
        String query = optionalString(args, "query", "").trim();
        int limit = optionalInt(args, "limit", 30);
        limit = Math.max(1, Math.min(limit, 100));
        IconRepository repository;
        try {
            repository = IconRepository.get(context);
        } catch (Throwable error) {
            throw new IllegalStateException("无法加载内置图标库: " + message(error));
        }
        List<IconEntry> matches = query.isEmpty() ? repository.getAll() : repository.search(query);
        JSONArray icons = new JSONArray();
        for (int i = 0; i < matches.size() && i < limit; i++) {
            IconEntry entry = matches.get(i);
            JSONObject item = new JSONObject();
            item.put("name", entry.name);
            item.put("category", entry.category);
            item.put("id", entry.category + "/" + entry.name);
            icons.put(item);
        }
        JSONObject result = new JSONObject();
        result.put("query", query);
        result.put("icons", icons);
        result.put("total", matches.size());
        result.put("truncated", matches.size() > limit);
        return result;
    }

    private static JSONObject iconImport(Context context, JSONObject args) throws Exception {
        String projectName = requireString(args, "project").trim();
        File project = resolveProject(context, projectName);
        String iconSpec = requireString(args, "icon").trim();
        IconRef resolved = resolveIcon(context, project, iconSpec);
        JSONObject result = new JSONObject();
        result.put("project", projectName);
        result.put("icon", iconSpec);
        result.put("file", resolved.fileName);
        result.put("fileName", resolved.fileName);
        result.put("path", "images/" + resolved.fileName);
        result.put("generated", resolved.generated);
        result.put("iconSource", resolved.source);
        return result;
    }

    private static JSONObject projectImageList(Context context, JSONObject args) throws Exception {
        String projectName = requireString(args, "project").trim();
        File project = resolveProject(context, projectName);
        File imagesDir = new File(project, "images");
        JSONArray images = new JSONArray();
        boolean truncated = false;
        if (imagesDir.isDirectory()) {
            for (File file : sortedChildren(imagesDir)) {
                if (file.isDirectory() || !isInside(project, file)) {
                    continue;
                }
                if (images.length() >= MAX_LIST_ENTRIES) {
                    truncated = true;
                    break;
                }
                JSONObject item = new JSONObject();
                item.put("name", file.getName());
                item.put("size", file.length());
                item.put("modified", file.lastModified());
                images.put(item);
            }
        }
        JSONObject result = new JSONObject();
        result.put("project", projectName);
        result.put("images", images);
        result.put("truncated", truncated);
        return result;
    }

    private static JSONObject topbarMenuList(Context context, JSONObject args) throws Exception {
        String projectName = requireString(args, "project").trim();
        File project = resolveProject(context, projectName);
        String pageName = requireString(args, "page").trim();
        ViewDoc doc = readViewDoc(project, pageName);
        JSONObject toolbar = doc.root.optJSONObject("toolbar");
        JSONArray menus = toolbar == null ? null : toolbar.optJSONArray("menus");
        JSONObject result = new JSONObject();
        result.put("project", projectName);
        result.put("page", pageName);
        result.put("toolbarEnabled", toolbar != null && toolbar.optBoolean("enabled", false));
        result.put("menus", menus == null ? new JSONArray() : menus);
        return result;
    }

    private static JSONObject topbarMenuAdd(Context context, JSONObject args) throws Exception {
        String projectName = requireString(args, "project").trim();
        File project = resolveProject(context, projectName);
        String pageName = requireString(args, "page").trim();
        String title = requireString(args, "title").trim();
        if (title.isEmpty()) {
            throw new IllegalArgumentException("title 不能为空");
        }
        String iconSpec = optionalString(args, "icon", null);
        if (iconSpec != null) {
            iconSpec = iconSpec.trim();
            if (iconSpec.isEmpty()) {
                iconSpec = null;
            }
        }
        boolean enableToolbar = optionalBoolean(args, "enable_toolbar", true);
        ViewDoc doc = readViewDoc(project, pageName);
        JSONObject toolbar = doc.root.optJSONObject("toolbar");
        JSONArray menus = null;
        if (toolbar != null) {
            menus = toolbar.optJSONArray("menus");
            if (menus == null && toolbar.has("menus")) {
                throw new IllegalArgumentException("toolbar.menus 不是数组");
            }
        }
        if (menus == null) {
            menus = new JSONArray();
        }
        int position;
        if (args.has("position") && !args.isNull("position")) {
            position = args.optInt("position", -1);
            if (position < 0 || position > menus.length()) {
                throw new IllegalArgumentException("position 必须在 0 到 " + menus.length() + " 之间");
            }
        } else {
            position = menus.length();
        }
        IconRef resolved = iconSpec == null ? null : resolveIcon(context, project, iconSpec);
        JSONObject menu = new JSONObject();
        menu.put("title", title);
        menu.put("type", resolved == null ? 1 : 0);
        if (resolved != null) {
            menu.put("icon", resolved.fileName);
        }
        menus = insertAt(menus, position, menu);
        if (toolbar == null) {
            toolbar = new JSONObject();
            toolbar.put("enabled", enableToolbar);
            doc.root.put("toolbar", toolbar);
        } else if (enableToolbar) {
            toolbar.put("enabled", true);
        }
        toolbar.put("menus", menus);
        writeViewDoc(doc);
        JSONObject result = new JSONObject();
        result.put("project", projectName);
        result.put("page", pageName);
        result.put("index", position);
        result.put("menu", menu);
        result.put("toolbarEnabled", toolbar.optBoolean("enabled", false));
        if (resolved != null) {
            result.put("iconGenerated", resolved.generated);
            result.put("iconSource", resolved.source);
        }
        return result;
    }

    private static JSONObject topbarMenuUpdate(Context context, JSONObject args) throws Exception {
        String projectName = requireString(args, "project").trim();
        File project = resolveProject(context, projectName);
        String pageName = requireString(args, "page").trim();
        ViewDoc doc = readViewDoc(project, pageName);
        JSONObject toolbar = doc.root.optJSONObject("toolbar");
        JSONArray menus = toolbar == null ? null : toolbar.optJSONArray("menus");
        if (menus == null) {
            throw new IllegalArgumentException("view.json 没有顶栏菜单列表");
        }
        int index = requireIndex(args, menus.length());
        JSONObject menu = menus.optJSONObject(index);
        if (menu == null) {
            throw new IllegalArgumentException("第 " + index + " 个菜单不是对象");
        }
        boolean hasTitle = args.has("title") && !args.isNull("title");
        boolean hasIcon = args.has("icon") && !args.isNull("icon");
        boolean removeIcon = optionalBoolean(args, "remove_icon", false);
        if (!hasTitle && !hasIcon && !removeIcon) {
            throw new IllegalArgumentException("没有要修改的字段");
        }
        if (hasIcon && removeIcon) {
            throw new IllegalArgumentException("icon 和 remove_icon 不能同时使用");
        }
        String title = null;
        if (hasTitle) {
            title = requireString(args, "title").trim();
            if (title.isEmpty()) {
                throw new IllegalArgumentException("title 不能为空");
            }
        }
        IconRef resolved = null;
        if (hasIcon) {
            String iconSpec = requireString(args, "icon").trim();
            if (iconSpec.isEmpty()) {
                throw new IllegalArgumentException("icon 不能为空；如需移除图标请用 remove_icon=true");
            }
            resolved = resolveIcon(context, project, iconSpec);
        }
        if (hasTitle) {
            menu.put("title", title);
        }
        if (removeIcon) {
            menu.remove("icon");
            menu.put("type", 1);
        } else if (resolved != null) {
            menu.put("icon", resolved.fileName);
            menu.put("type", 0);
        }
        writeViewDoc(doc);
        JSONObject result = new JSONObject();
        result.put("project", projectName);
        result.put("page", pageName);
        result.put("index", index);
        result.put("menu", menu);
        if (resolved != null) {
            result.put("iconGenerated", resolved.generated);
            result.put("iconSource", resolved.source);
        }
        return result;
    }

    private static JSONObject topbarMenuRemove(Context context, JSONObject args) throws Exception {
        String projectName = requireString(args, "project").trim();
        File project = resolveProject(context, projectName);
        String pageName = requireString(args, "page").trim();
        ViewDoc doc = readViewDoc(project, pageName);
        JSONObject toolbar = doc.root.optJSONObject("toolbar");
        JSONArray menus = toolbar == null ? null : toolbar.optJSONArray("menus");
        if (menus == null) {
            throw new IllegalArgumentException("view.json 没有顶栏菜单列表");
        }
        int index = requireIndex(args, menus.length());
        JSONObject removed = menus.optJSONObject(index);
        JSONArray remaining = new JSONArray();
        for (int i = 0; i < menus.length(); i++) {
            if (i != index) {
                remaining.put(menus.opt(i));
            }
        }
        toolbar.put("menus", remaining);
        writeViewDoc(doc);
        JSONObject result = new JSONObject();
        result.put("project", projectName);
        result.put("page", pageName);
        result.put("index", index);
        result.put("removed", removed == null ? JSONObject.NULL : removed);
        result.put("remaining", remaining.length());
        return result;
    }

    private static JSONObject tabList(Context context, JSONObject args) throws Exception {
        String projectName = requireString(args, "project").trim();
        File project = resolveProject(context, projectName);
        String pageName = requireString(args, "page").trim();
        ViewDoc doc = readViewDoc(project, pageName);
        JSONObject viewPager = doc.root.optJSONObject("viewPager");
        if (viewPager == null) {
            throw new IllegalArgumentException("view.json 缺少 viewPager");
        }
        JSONArray pages = viewPager.optJSONArray("pages");
        JSONObject result = new JSONObject();
        result.put("project", projectName);
        result.put("page", pageName);
        result.put("indStyle", viewPager.optInt("indStyle", 0));
        result.put("pages", pages == null ? new JSONArray() : pages);
        return result;
    }

    private static JSONObject tabUpdate(Context context, JSONObject args) throws Exception {
        String projectName = requireString(args, "project").trim();
        File project = resolveProject(context, projectName);
        String pageName = requireString(args, "page").trim();
        ViewDoc doc = readViewDoc(project, pageName);
        JSONObject viewPager = doc.root.optJSONObject("viewPager");
        if (viewPager == null) {
            throw new IllegalArgumentException("view.json 缺少 viewPager");
        }
        JSONArray pages = viewPager.optJSONArray("pages");
        if (pages == null) {
            throw new IllegalArgumentException("view.json 没有 viewPager.pages");
        }
        int index = requireIndex(args, pages.length());
        JSONObject page = pages.optJSONObject(index);
        if (page == null) {
            throw new IllegalArgumentException("第 " + index + " 个页面不是对象");
        }
        boolean hasTitle = args.has("title") && !args.isNull("title");
        boolean hasIcon = args.has("icon") && !args.isNull("icon");
        boolean hasUrl = args.has("url") && !args.isNull("url");
        boolean removeIcon = optionalBoolean(args, "remove_icon", false);
        if (!hasTitle && !hasIcon && !hasUrl && !removeIcon) {
            throw new IllegalArgumentException("没有要修改的字段");
        }
        if (hasIcon && removeIcon) {
            throw new IllegalArgumentException("icon 和 remove_icon 不能同时使用");
        }
        String title = null;
        if (hasTitle) {
            title = requireString(args, "title");
        }
        String url = null;
        if (hasUrl) {
            url = requireString(args, "url").trim();
            if (!isValidPageUrl(url)) {
                throw new IllegalArgumentException("url 不合法: " + url);
            }
        }
        IconRef resolved = null;
        if (hasIcon) {
            String iconSpec = requireString(args, "icon").trim();
            if (iconSpec.isEmpty()) {
                throw new IllegalArgumentException("icon 不能为空；如需移除图标请用 remove_icon=true");
            }
            resolved = resolveIcon(context, project, iconSpec);
        }
        if (hasTitle) {
            page.put("indTitle", title);
        }
        if (hasUrl) {
            page.put("url", url);
        }
        if (removeIcon) {
            page.remove("indIcon");
        } else if (resolved != null) {
            page.put("indIcon", resolved.fileName);
        }
        writeViewDoc(doc);
        JSONObject result = new JSONObject();
        result.put("project", projectName);
        result.put("page", pageName);
        result.put("index", index);
        result.put("tab", page);
        if (resolved != null) {
            result.put("iconGenerated", resolved.generated);
            result.put("iconSource", resolved.source);
        }
        return result;
    }

    private static JSONObject htmlWrite(Context context, JSONObject args) throws Exception {
        String requestedPath = requireString(args, "path").replace('\\', '/').trim();
        String lower = requestedPath.toLowerCase(Locale.ROOT);
        if (!lower.endsWith(".html") && !lower.endsWith(".htm")) {
            throw new IllegalArgumentException("HTML 文件路径必须以 .html 或 .htm 结尾");
        }
        JSONObject result = fileWrite(context, args);
        result.put("html", true);
        return result;
    }

    private static JSONObject pageCreate(Context context, JSONObject args) throws Exception {
        String projectName = requireString(args, "project").trim();
        File project = resolveProject(context, projectName);
        String pageName = requireString(args, "name").trim();
        validateNewPageName(pageName);
        String templateName = optionalString(args, "template", "basic");
        templateName = templateName == null ? "basic" : templateName.trim();
        if (templateName.isEmpty()) {
            templateName = "basic";
        }
        if (!isKnownPageTemplate(templateName)) {
            throw new IllegalArgumentException("未知页面模板: " + templateName
                    + "；可选 basic/empty/custom/drawer/bottom/tab");
        }
        File pageDir = new File(new File(project, "pages"), pageName).getCanonicalFile();
        if (!isInside(project, pageDir)) {
            throw new IllegalArgumentException("页面路径越界: " + pageName);
        }
        if (pageDir.exists()) {
            throw new IllegalArgumentException("页面已存在: " + pageName);
        }
        File templateDir = ensurePageTemplate(context, templateName);
        if (!new File(templateDir, "main.lua").isFile()
                || !new File(templateDir, "view.json").isFile()) {
            throw new IllegalStateException("页面模板不完整: " + templateName);
        }
        try {
            new net.fusionapp.project.b(project).b(pageName, templateDir);
        } catch (Throwable error) {
            try {
                if (pageDir.exists()) {
                    deleteTree(project, pageDir);
                }
            } catch (Throwable ignored) {
            }
            throw new IllegalStateException("创建页面失败: " + message(error), error);
        }
        if (!pageDir.isDirectory()) {
            throw new IllegalStateException("页面目录创建后仍不存在: " + pageName);
        }
        JSONArray files = new JSONArray();
        for (File child : sortedChildren(pageDir)) {
            files.put(entry(project, child));
        }
        JSONObject result = new JSONObject();
        result.put("project", projectName);
        result.put("page", pageName);
        result.put("template", templateName);
        result.put("path", relativePath(project, pageDir));
        result.put("files", files);
        return result;
    }

    private static JSONObject pageDelete(Context context, JSONObject args) throws Exception {
        String projectName = requireString(args, "project").trim();
        File project = resolveProject(context, projectName);
        String pageName = requireString(args, "name").trim();
        if ("main".equals(pageName)) {
            throw new IllegalArgumentException("启动页 main 不可删除");
        }
        File pageDir = resolvePageDir(project, pageName);
        if (McpEditorTools.isCurrentEditorPage(project, pageName)) {
            throw new IllegalStateException("该页面正在编辑器中打开，请先切换到其他页面再删除");
        }
        int removed = deleteTree(project, pageDir);
        JSONObject result = new JSONObject();
        result.put("project", projectName);
        result.put("page", pageName);
        result.put("removedEntries", removed);
        result.put("path", "pages/" + pageName);
        return result;
    }

    private static JSONObject appConfigUpdate(Context context, JSONObject args) throws Exception {
        String projectName = requireString(args, "project").trim();
        File project = resolveProject(context, projectName);
        File appFile = new File(project, "app.json");
        if (!appFile.isFile()) {
            throw new IllegalArgumentException("项目缺少 app.json");
        }
        Object parsed = parseJson(readTextFile(appFile, MAX_READ_BYTES));
        if (!(parsed instanceof JSONObject)) {
            throw new IllegalArgumentException("app.json 不是 JSON 对象");
        }
        JSONObject appConfig = (JSONObject) parsed;
        List<String> changed = new ArrayList<>();
        boolean themeChanged = false;
        if (hasValue(args, "name")) {
            String name = requireString(args, "name").trim();
            if (name.isEmpty() || name.indexOf('\0') >= 0) {
                throw new IllegalArgumentException("name 不能为空");
            }
            appConfig.put("name", name);
            changed.add("name");
        }
        if (hasValue(args, "package_name")) {
            String packageName = requireString(args, "package_name").trim();
            if (!isValidPackageName(packageName)) {
                throw new IllegalArgumentException("package_name 不是合法 Android 包名: " + packageName);
            }
            appConfig.put("packageName", packageName);
            changed.add("packageName");
        }
        if (hasValue(args, "version_name")) {
            String versionName = requireString(args, "version_name").trim();
            if (versionName.isEmpty()) {
                throw new IllegalArgumentException("version_name 不能为空");
            }
            appConfig.put("versionName", versionName);
            changed.add("versionName");
        }
        if (hasValue(args, "version_code")) {
            int versionCode = args.optInt("version_code", -1);
            if (versionCode <= 0) {
                throw new IllegalArgumentException("version_code 必须是正整数");
            }
            appConfig.put("versionCode", versionCode);
            changed.add("versionCode");
        }
        if (hasValue(args, "theme")) {
            String theme = requireString(args, "theme").trim();
            if (theme.isEmpty()) {
                throw new IllegalArgumentException("theme 不能为空");
            }
            appConfig.put("theme", theme);
            themeChanged = true;
            changed.add("theme");
        }
        if (changed.isEmpty()) {
            throw new IllegalArgumentException("没有要修改的应用配置字段");
        }
        byte[] data = appConfig.toString().getBytes(StandardCharsets.UTF_8);
        if (data.length > MAX_WRITE_BYTES) {
            throw new IllegalArgumentException("app.json 超过大小限制");
        }
        try (FileOutputStream output = new FileOutputStream(appFile)) {
            output.write(data);
        }
        ProjectManifestSync.sync(project,
                appConfig.optString("name", ""),
                appConfig.optString("packageName", ""),
                appConfig.optInt("versionCode", 1),
                appConfig.optString("versionName", ""));
        ProjectListRefresh.refreshHome();
        JSONObject result = new JSONObject();
        result.put("project", projectName);
        result.put("path", "app.json");
        result.put("appConfig", appConfig);
        result.put("changed", stringArray(changed));
        if (themeChanged) {
            String theme = appConfig.optString("theme", "");
            File themeFile = new File(new File(project, "theme"), theme);
            if (!themeFile.isFile()) {
                result.put("warning", "theme 文件不存在: theme/" + theme);
            }
        }
        return result;
    }

    private static JSONObject permissionList(Context context, JSONObject args) throws Exception {
        String projectName = requireString(args, "project").trim();
        File project = resolveProject(context, projectName);
        PermissionXml.ensure(project);
        File file = PermissionXml.fileFor(project);
        if (!file.isFile()) {
            throw new IllegalStateException("无法创建 AndroidManifest.xml");
        }
        String text = readTextFile(file, MAX_READ_BYTES);
        PermissionXml.ValidationResult validation = PermissionXml.validate(text);
        JSONObject result = new JSONObject();
        result.put("project", projectName);
        result.put("path", "AndroidManifest.xml");
        result.put("valid", validation.valid);
        result.put("message", validation.message == null ? "" : validation.message);
        result.put("line", validation.line);
        result.put("column", validation.column);
        result.put("permissions", stringArray(validation.permissionNames));
        result.put("content", text);
        return result;
    }

    private static JSONObject permissionAdd(Context context, JSONObject args) throws Exception {
        String projectName = requireString(args, "project").trim();
        File project = resolveProject(context, projectName);
        PermissionXml.ensure(project);
        File file = PermissionXml.fileFor(project);
        if (!file.isFile()) {
            throw new IllegalStateException("无法创建 AndroidManifest.xml");
        }
        String text = readTextFile(file, MAX_READ_BYTES);
        PermissionXml.ValidationResult validation = PermissionXml.validate(text);
        if (!validation.valid) {
            throw new IllegalArgumentException("AndroidManifest.xml 校验失败（第 " + validation.line
                    + " 行）: " + validation.message);
        }
        List<String> requested = normalizePermissionList(readStringList(args, "permissions"));
        Set<String> existing = new LinkedHashSet<>(validation.permissionNames);
        List<String> added = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        String finalText = text;
        for (String name : requested) {
            if (!existing.add(name)) {
                skipped.add(name);
                continue;
            }
            finalText = PermissionXml.insertPermission(finalText, name, "");
            added.add(name);
        }
        boolean changed = !added.isEmpty();
        if (changed) {
            PermissionXml.ValidationResult check = PermissionXml.validate(finalText);
            if (!check.valid) {
                throw new IllegalStateException("添加后 AndroidManifest.xml 校验失败: " + check.message);
            }
            PermissionXml.write(file, finalText);
        }
        PermissionXml.ValidationResult now = PermissionXml.validate(finalText);
        JSONObject result = new JSONObject();
        result.put("project", projectName);
        result.put("path", "AndroidManifest.xml");
        result.put("added", stringArray(added));
        result.put("skipped", stringArray(skipped));
        result.put("permissions", stringArray(now.permissionNames));
        return result;
    }

    private static JSONObject permissionRemove(Context context, JSONObject args) throws Exception {
        String projectName = requireString(args, "project").trim();
        File project = resolveProject(context, projectName);
        PermissionXml.ensure(project);
        File file = PermissionXml.fileFor(project);
        if (!file.isFile()) {
            throw new IllegalStateException("无法创建 AndroidManifest.xml");
        }
        String text = readTextFile(file, MAX_READ_BYTES);
        PermissionXml.ValidationResult validation = PermissionXml.validate(text);
        if (!validation.valid) {
            throw new IllegalArgumentException("AndroidManifest.xml 校验失败（第 " + validation.line
                    + " 行）: " + validation.message);
        }
        List<String> requested = normalizePermissionList(readStringList(args, "permissions"));
        Set<String> existing = new LinkedHashSet<>(validation.permissionNames);
        List<String> removed = new ArrayList<>();
        List<String> notFound = new ArrayList<>();
        for (String name : requested) {
            if (existing.contains(name)) {
                removed.add(name);
            } else {
                notFound.add(name);
            }
        }
        String finalText = PermissionXml.removePermissions(text, requested);
        if (!removed.isEmpty()) {
            PermissionXml.ValidationResult check = PermissionXml.validate(finalText);
            if (!check.valid) {
                throw new IllegalStateException("移除后 AndroidManifest.xml 校验失败: " + check.message);
            }
            PermissionXml.write(file, finalText);
        }
        PermissionXml.ValidationResult now = PermissionXml.validate(finalText);
        JSONObject result = new JSONObject();
        result.put("project", projectName);
        result.put("path", "AndroidManifest.xml");
        result.put("removed", stringArray(removed));
        result.put("notFound", stringArray(notFound));
        result.put("permissions", stringArray(now.permissionNames));
        return result;
    }

    private static JSONObject permissionSearch(Context context, JSONObject args) throws Exception {
        String query = optionalString(args, "query", "").trim().toLowerCase(Locale.ROOT);
        int limit = optionalInt(args, "limit", 30);
        limit = Math.max(1, Math.min(limit, 100));
        List<PermissionDictionary.Entry> entries = PermissionDictionary.load(
                context, Collections.<String>emptyList());
        JSONArray resultEntries = new JSONArray();
        int total = 0;
        for (PermissionDictionary.Entry entry : entries) {
            String haystack = (String.valueOf(entry.shortName) + " "
                    + String.valueOf(entry.fullName) + " "
                    + String.valueOf(entry.label) + " "
                    + String.valueOf(entry.description)).toLowerCase(Locale.ROOT);
            if (!query.isEmpty() && !haystack.contains(query)) {
                continue;
            }
            total++;
            if (resultEntries.length() >= limit) {
                continue;
            }
            JSONObject item = new JSONObject();
            item.put("shortName", entry.shortName);
            item.put("fullName", entry.fullName);
            item.put("label", entry.label == null ? "" : entry.label);
            item.put("description", entry.description == null ? "" : entry.description);
            resultEntries.put(item);
        }
        JSONObject result = new JSONObject();
        result.put("query", query);
        result.put("permissions", resultEntries);
        result.put("total", total);
        result.put("truncated", total > resultEntries.length());
        return result;
    }

    private static int requireIndex(JSONObject args, int size) {
        if (!args.has("index") || args.isNull("index")) {
            throw new IllegalArgumentException("缺少参数: index");
        }
        int index = args.optInt("index", -1);
        if (index < 0 || index >= size) {
            throw new IllegalArgumentException("index 必须在 0 到 " + (size - 1) + " 之间");
        }
        return index;
    }

    private static JSONArray insertAt(JSONArray source, int index, Object value) throws JSONException {
        JSONArray result = new JSONArray();
        for (int i = 0; i < source.length(); i++) {
            if (i == index) {
                result.put(value);
            }
            result.put(source.opt(i));
        }
        if (index == source.length()) {
            result.put(value);
        }
        return result;
    }

    private static void validateNewPageName(String pageName) {
        if (pageName == null || pageName.isEmpty() || ".".equals(pageName) || "..".equals(pageName)
                || pageName.indexOf('/') >= 0 || pageName.indexOf('\\') >= 0
                || pageName.indexOf('\0') >= 0) {
            throw new IllegalArgumentException("非法页面名: " + pageName);
        }
    }

    private static void validateNewProjectName(String projectName) {
        if (projectName == null || projectName.isEmpty() || ".".equals(projectName)
                || "..".equals(projectName) || projectName.indexOf('/') >= 0
                || projectName.indexOf('\\') >= 0 || projectName.indexOf('\0') >= 0) {
            throw new IllegalArgumentException("非法项目名: " + projectName);
        }
    }

    private static String defaultPackageName(String projectName) {
        String ascii = projectName.replaceAll("[^A-Za-z0-9]", "").toLowerCase(Locale.ROOT);
        if (ascii.isEmpty()) {
            ascii = "app";
        }
        if (!Character.isLetter(ascii.charAt(0))) {
            ascii = "app" + ascii;
        }
        if (ascii.length() > 40) {
            ascii = ascii.substring(0, 40);
        }
        return "myapp." + ascii;
    }

    private static void cleanupCreatedProject(File root, File projectDir) {
        try {
            if (projectDir != null && projectDir.exists()) {
                deleteTree(root, projectDir);
            }
        } catch (Throwable ignored) {
        }
    }

    private static long[] copyProjectTree(File source, File target) throws IOException {
        long[] stats = new long[2];
        copyTreeContents(source, target, stats);
        return stats;
    }

    private static void copyTreeContents(File source, File target, long[] stats) throws IOException {
        if (!target.isDirectory() && !target.mkdirs()) {
            throw new IOException("无法创建目录: " + target.getAbsolutePath());
        }
        File[] children = source.listFiles();
        if (children == null) {
            throw new IOException("无法读取目录: " + source.getAbsolutePath());
        }
        for (File child : children) {
            if (isSymlink(child)) {
                throw new IOException("项目包含符号链接，无法安全克隆: " + child.getAbsolutePath());
            }
            File destination = new File(target, child.getName());
            if (child.isDirectory()) {
                copyTreeContents(child, destination, stats);
            } else if (child.isFile()) {
                copyFile(child, destination);
                stats[0]++;
                stats[1] += child.length();
            }
        }
    }

    private static boolean isSymlink(File file) throws IOException {
        return !file.getCanonicalFile().equals(file.getAbsoluteFile());
    }

    private static void copyFile(File source, File target) throws IOException {
        File parent = target.getParentFile();
        if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
            throw new IOException("无法创建目录: " + parent.getAbsolutePath());
        }
        byte[] buffer = new byte[65536];
        try (FileInputStream input = new FileInputStream(source);
             FileOutputStream output = new FileOutputStream(target)) {
            int read;
            while ((read = input.read(buffer)) != -1) {
                output.write(buffer, 0, read);
            }
        }
        try {
            target.setLastModified(source.lastModified());
        } catch (Throwable ignored) {
        }
    }

    private static String readAppConfigString(File project, String key) {
        try {
            File file = new File(project, "app.json");
            if (!file.isFile()) {
                return "";
            }
            Object parsed = parseJson(readTextFile(file, MAX_READ_BYTES));
            if (parsed instanceof JSONObject) {
                return ((JSONObject) parsed).optString(key, "");
            }
        } catch (Throwable ignored) {
        }
        return "";
    }

    private static int parseIconColor(String value, String name) {
        if (value == null) {
            return Color.TRANSPARENT;
        }
        String text = value.trim();
        if (text.isEmpty() || "transparent".equalsIgnoreCase(text)) {
            return Color.TRANSPARENT;
        }
        if (!text.startsWith("#")) {
            text = "#" + text;
        }
        if (!Pattern.matches("#(?:[0-9a-fA-F]{6}|[0-9a-fA-F]{8})", text)) {
            throw new IllegalArgumentException(name + " 颜色格式应为 #RRGGBB 或 #AARRGGBB: " + value);
        }
        try {
            return Color.parseColor(text);
        } catch (Throwable error) {
            throw new IllegalArgumentException(name + " 颜色无效: " + value);
        }
    }

    private static String colorText(int color) {
        return String.format(Locale.ROOT, "#%08X", color);
    }

    private static Object[] toSerializableArgs(JSONArray array) throws JSONException {
        Object[] result = new Object[array.length()];
        for (int i = 0; i < array.length(); i++) {
            result[i] = toSerializableValue(array.get(i));
        }
        return result;
    }

    private static Object toSerializableValue(Object value) throws JSONException {
        if (value == null || value == JSONObject.NULL) {
            return null;
        }
        if (value instanceof JSONObject) {
            JSONObject object = (JSONObject) value;
            HashMap<String, Object> map = new HashMap<>();
            Iterator<String> keys = object.keys();
            while (keys.hasNext()) {
                String key = keys.next();
                map.put(key, toSerializableValue(object.opt(key)));
            }
            return map;
        }
        if (value instanceof JSONArray) {
            JSONArray array = (JSONArray) value;
            ArrayList<Object> list = new ArrayList<>();
            for (int i = 0; i < array.length(); i++) {
                list.add(toSerializableValue(array.opt(i)));
            }
            return list;
        }
        return value;
    }

    private static boolean isKnownPageTemplate(String name) {
        return "basic".equals(name) || "empty".equals(name) || "custom".equals(name)
                || "drawer".equals(name) || "bottom".equals(name) || "tab".equals(name);
    }

    private static File ensurePageTemplate(Context context, String templateName) throws Exception {
        File templatesRoot = context.getExternalFilesDir("templates");
        if (templatesRoot == null) {
            throw new IllegalStateException("无法访问 templates 目录");
        }
        templatesRoot = templatesRoot.getCanonicalFile();
        File templateDir = new File(templatesRoot, templateName).getCanonicalFile();
        if (!isInside(templatesRoot, templateDir)) {
            throw new IllegalArgumentException("模板路径越界: " + templateName);
        }
        if (!new File(templateDir, "main.lua").isFile()
                || !new File(templateDir, "view.json").isFile()) {
            extractPageTemplate(context, templatesRoot, templateName);
        }
        if (!templateDir.isDirectory()) {
            throw new IllegalStateException("页面模板不存在: " + templateName);
        }
        return templateDir;
    }

    private static void extractPageTemplate(Context context, File templatesRoot,
                                            String templateName) throws IOException {
        if (!templatesRoot.isDirectory() && !templatesRoot.mkdirs()) {
            throw new IOException("无法创建 templates 目录");
        }
        String prefix = templateName + "/";
        try (InputStream raw = context.getAssets().open("templates.zip");
             ZipInputStream zip = new ZipInputStream(new BufferedInputStream(raw))) {
            ZipEntry entry;
            byte[] buffer = new byte[8192];
            while ((entry = zip.getNextEntry()) != null) {
                String name = entry.getName().replace('\\', '/');
                if (!name.startsWith(prefix)) {
                    continue;
                }
                File target = new File(templatesRoot, name).getCanonicalFile();
                if (!isInside(templatesRoot, target)) {
                    throw new IOException("模板条目路径越界: " + name);
                }
                if (entry.isDirectory()) {
                    if (!target.isDirectory() && !target.mkdirs()) {
                        throw new IOException("无法创建模板目录: " + target.getAbsolutePath());
                    }
                    continue;
                }
                File parent = target.getParentFile();
                if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
                    throw new IOException("无法创建模板目录: " + parent.getAbsolutePath());
                }
                try (FileOutputStream output = new FileOutputStream(target)) {
                    int read;
                    while ((read = zip.read(buffer)) != -1) {
                        output.write(buffer, 0, read);
                    }
                }
            }
        }
    }

    private static int deleteTree(File project, File target) throws IOException {
        if (!isInside(project, target)) {
            throw new IllegalArgumentException("删除路径越界: " + target.getName());
        }
        int count = 0;
        if (target.isDirectory()) {
            File[] children = target.listFiles();
            if (children == null) {
                throw new IOException("无法读取目录: " + target.getAbsolutePath());
            }
            for (File child : children) {
                count += deleteTree(project, child);
            }
        }
        if (!target.delete()) {
            throw new IOException("无法删除: " + target.getAbsolutePath());
        }
        return count + 1;
    }

    private static boolean hasValue(JSONObject args, String key) {
        return args.has(key) && !args.isNull(key);
    }

    private static boolean isValidPackageName(String packageName) {
        return packageName != null && Pattern.matches(
                "^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+$", packageName);
    }

    private static List<String> readStringList(JSONObject args, String key) throws Exception {
        if (!hasValue(args, key)) {
            throw new IllegalArgumentException("缺少参数: " + key);
        }
        Object raw = args.opt(key);
        List<String> values = new ArrayList<>();
        if (raw instanceof JSONArray) {
            JSONArray array = (JSONArray) raw;
            for (int i = 0; i < array.length(); i++) {
                Object value = array.opt(i);
                if (!(value instanceof String)) {
                    throw new IllegalArgumentException(key + " 数组元素必须是字符串");
                }
                String text = ((String) value).trim();
                if (!text.isEmpty()) {
                    values.add(text);
                }
            }
        } else if (raw instanceof String) {
            for (String part : ((String) raw).split("[,\\s]+")) {
                if (!part.trim().isEmpty()) {
                    values.add(part.trim());
                }
            }
        } else {
            throw new IllegalArgumentException(key + " 必须是字符串数组或逗号分隔字符串");
        }
        if (values.isEmpty()) {
            throw new IllegalArgumentException(key + " 不能为空");
        }
        return values;
    }

    private static List<String> normalizePermissionList(List<String> raw) {
        if (raw == null || raw.isEmpty()) {
            throw new IllegalArgumentException("permissions 不能为空");
        }
        Set<String> normalized = new LinkedHashSet<>();
        for (String value : raw) {
            normalized.add(normalizePermissionName(value));
        }
        return new ArrayList<>(normalized);
    }

    private static String normalizePermissionName(String value) {
        String name = value == null ? "" : value.trim();
        if (name.isEmpty()) {
            throw new IllegalArgumentException("权限名不能为空");
        }
        if (name.indexOf('.') < 0) {
            name = "android.permission." + name;
        }
        if ("android.permission".equals(name)
                || !Pattern.matches("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+$", name)) {
            throw new IllegalArgumentException("非法权限名: " + value);
        }
        return name;
    }

    private static JSONArray stringArray(Collection<String> values) throws JSONException {
        JSONArray array = new JSONArray();
        for (String value : values) {
            array.put(value);
        }
        return array;
    }

    private static File resolvePageDir(File project, String pageName) throws IOException {
        String name = pageName == null ? "" : pageName.trim();
        if (name.isEmpty() || ".".equals(name) || "..".equals(name)
                || name.indexOf('/') >= 0 || name.indexOf('\\') >= 0) {
            throw new IllegalArgumentException("非法页面名: " + pageName);
        }
        File pageDir = new File(new File(project, "pages"), name).getCanonicalFile();
        if (!isInside(project, pageDir) || !pageDir.isDirectory()) {
            throw new IllegalArgumentException("页面不存在: " + pageName);
        }
        return pageDir;
    }

    private static ViewDoc readViewDoc(File project, String pageName) throws Exception {
        File pageDir = resolvePageDir(project, pageName);
        File viewFile = new File(pageDir, "view.json");
        if (!viewFile.isFile()) {
            throw new IllegalArgumentException("页面缺少 view.json: " + pageName);
        }
        Object parsed = parseJson(readTextFile(viewFile, MAX_READ_BYTES));
        if (!(parsed instanceof JSONObject)) {
            throw new IllegalArgumentException("view.json 不是 JSON 对象");
        }
        ViewDoc doc = new ViewDoc();
        doc.file = viewFile;
        doc.root = (JSONObject) parsed;
        return doc;
    }

    private static void writeViewDoc(ViewDoc doc) throws IOException {
        byte[] data = doc.root.toString().getBytes(StandardCharsets.UTF_8);
        if (data.length > MAX_WRITE_BYTES) {
            throw new IllegalArgumentException("view.json 超过大小限制");
        }
        try (FileOutputStream output = new FileOutputStream(doc.file)) {
            output.write(data);
        }
    }

    private static IconRef resolveIcon(Context context, File project, String iconSpec) throws Exception {
        String spec = iconSpec == null ? "" : iconSpec.trim();
        if (spec.isEmpty()) {
            throw new IllegalArgumentException("icon 不能为空");
        }
        if (spec.indexOf('/') < 0 && spec.indexOf('\\') < 0) {
            if (isSafeFileName(spec)) {
                File existing = resolveFile(project, "images/" + spec);
                if (existing.isFile()) {
                    return new IconRef(existing.getName(), false, "project");
                }
            }
        }
        boolean networkSource = McpIconTools.isNetworkRef(spec);
        IconEntry entry = networkSource
                ? McpIconTools.resolveNetworkRef(spec)
                : findMaterialIcon(context, spec);
        if (entry == null) {
            throw new IllegalArgumentException("找不到图标: " + spec
                    + "。请用 icon_search(source=local 或 network) 查询图标仓库，"
                    + "或传入项目 images 中已有的文件名。");
        }
        String fileName = networkSource
                ? McpIconTools.networkIconFileName(entry) : entry.name + ".png";
        if (!isSafeFileName(fileName)) {
            throw new IllegalArgumentException("图标文件名不安全: " + fileName);
        }
        File imagesDir = new File(project, "images");
        if (!imagesDir.isDirectory() && !imagesDir.mkdirs()) {
            throw new IOException("无法创建 images 目录");
        }
        File target = new File(imagesDir, fileName).getCanonicalFile();
        if (!isInside(project, target)) {
            throw new IllegalArgumentException("图标路径越界: " + fileName);
        }
        boolean generated = false;
        if (!target.isFile()) {
            renderMaterialIcon(entry, target);
            generated = true;
        }
        return new IconRef(fileName, generated,
                generated ? (networkSource ? "network" : "material") : "project");
    }

    private static IconEntry findMaterialIcon(Context context, String spec) {
        IconRepository repository;
        try {
            repository = IconRepository.get(context);
        } catch (Throwable error) {
            throw new IllegalStateException("无法加载内置 Material 图标库: " + message(error));
        }
        String nameSpec = spec;
        String lowerSpec = nameSpec.toLowerCase(Locale.US);
        if (lowerSpec.endsWith(".svg")) {
            nameSpec = nameSpec.substring(0, nameSpec.length() - 4);
        } else if (lowerSpec.endsWith(".png")) {
            nameSpec = nameSpec.substring(0, nameSpec.length() - 4);
        }
        for (IconEntry entry : repository.getAll()) {
            if (nameSpec.equalsIgnoreCase(entry.name)
                    || (entry.category + "/" + entry.name).equalsIgnoreCase(nameSpec)) {
                return entry;
            }
        }
        return null;
    }

    private static void renderMaterialIcon(IconEntry entry, File target) throws IOException {
        renderMaterialIcon(entry, target, ICON_SIZE, Color.TRANSPARENT, Color.BLACK);
    }

    private static void renderMaterialIcon(IconEntry entry, File target, int size,
                                           int backgroundColor, int foregroundColor)
            throws IOException {
        float viewWidth = entry.viewWidth();
        float viewHeight = entry.viewHeight();
        if (viewWidth <= 0 || viewHeight <= 0) {
            throw new IllegalArgumentException("图标尺寸无效");
        }
        if (size <= 0) {
            throw new IllegalArgumentException("图标尺寸无效");
        }
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        try {
            Canvas canvas = new Canvas(bitmap);
            canvas.drawColor(backgroundColor);
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(foregroundColor);
            float iconSize = size;
            float inset = iconSize * 0.12f;
            float drawSize = iconSize - inset * 2f;
            float scale = Math.min(drawSize / viewWidth, drawSize / viewHeight);
            float offsetX = (iconSize - viewWidth * scale) / 2f;
            float offsetY = (iconSize - viewHeight * scale) / 2f;
            canvas.save();
            canvas.translate(offsetX, offsetY);
            canvas.scale(scale, scale);
            for (Path path : entry.getPaths()) {
                canvas.drawPath(path, paint);
            }
            canvas.restore();
            try (FileOutputStream output = new FileOutputStream(target)) {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, output);
            }
        } finally {
            bitmap.recycle();
        }
    }

    private static boolean isSafeFileName(String name) {
        return name != null && !name.isEmpty() && !".".equals(name) && !"..".equals(name)
                && name.indexOf('/') < 0 && name.indexOf('\\') < 0 && name.indexOf('\0') < 0;
    }

    private static boolean isValidPageUrl(String url) {
        if (url == null || url.isEmpty()) {
            return false;
        }
        if ("about:blank".equals(url) || "about:none".equals(url) || "about:empty".equals(url)
                || url.startsWith("file://")) {
            return true;
        }
        try {
            return net.fusionapp.b.a.e.b().e(url);
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static void collectEntries(File project, File directory, JSONArray entries,
                                       int depth, boolean[] truncated) throws Exception {
        for (File child : sortedChildren(directory)) {
            if (entries.length() >= MAX_LIST_ENTRIES) {
                truncated[0] = true;
                return;
            }
            if (!isInside(project, child)) {
                continue;
            }
            entries.put(entry(project, child));
            if (child.isDirectory() && depth < MAX_LIST_DEPTH) {
                collectEntries(project, child, entries, depth + 1, truncated);
            }
        }
    }

    private static void collectFiles(File project, File directory, List<File> files,
                                     int depth, boolean[] truncated) throws IOException {
        if (files.size() >= MAX_SEARCH_FILES) {
            truncated[0] = true;
            return;
        }
        for (File child : sortedChildren(directory)) {
            if (files.size() >= MAX_SEARCH_FILES) {
                truncated[0] = true;
                return;
            }
            if (!isInside(project, child)) {
                continue;
            }
            if (child.isFile()) {
                files.add(child);
            } else if (child.isDirectory() && depth < MAX_LIST_DEPTH) {
                collectFiles(project, child, files, depth + 1, truncated);
            }
        }
    }

    private static JSONObject entry(File project, File file) throws Exception {
        JSONObject entry = new JSONObject();
        entry.put("name", file.getName());
        entry.put("path", relativePath(project, file));
        entry.put("type", file.isDirectory() ? "dir" : "file");
        entry.put("size", file.isFile() ? file.length() : 0);
        entry.put("modified", file.lastModified());
        return entry;
    }

    private static List<File> sortedChildren(File directory) {
        File[] files = directory.listFiles();
        List<File> result = new ArrayList<>();
        if (files == null) {
            return result;
        }
        Collections.addAll(result, files);
        Collections.sort(result, byName());
        return result;
    }

    private static Comparator<File> byName() {
        return new Comparator<File>() {
            @Override
            public int compare(File left, File right) {
                return left.getName().compareToIgnoreCase(right.getName());
            }
        };
    }

    private static int countDirectories(File directory) {
        File[] files = directory.listFiles();
        if (files == null) {
            return 0;
        }
        int count = 0;
        for (File file : files) {
            if (file.isDirectory()) {
                count++;
            }
        }
        return count;
    }

    private static File projectsRoot(Context context) {
        File root = context.getExternalFilesDir("projects");
        if (root == null) {
            throw new IllegalStateException("无法访问 projects 目录");
        }
        return root;
    }

    private static File resolveProject(Context context, String name) throws IOException {
        if (name.isEmpty() || ".".equals(name) || "..".equals(name)
                || name.indexOf('/') >= 0 || name.indexOf('\\') >= 0) {
            throw new IllegalArgumentException("非法项目名: " + name);
        }
        File root = projectsRoot(context).getCanonicalFile();
        File project = new File(root, name).getCanonicalFile();
        if (!isInside(root, project) || project.equals(root)) {
            throw new IllegalArgumentException("非法项目路径: " + name);
        }
        if (!project.isDirectory()) {
            throw new IllegalArgumentException("项目不存在: " + name);
        }
        return project;
    }

    private static File resolveFile(File project, String requestedPath) throws IOException {
        String path = requestedPath == null ? "" : requestedPath.trim().replace('\\', '/');
        if (path.startsWith("/")) {
            throw new IllegalArgumentException("path 必须是项目内相对路径");
        }
        if (".".equals(path)) {
            path = "";
        }
        File projectCanonical = project.getCanonicalFile();
        File file = path.isEmpty() ? projectCanonical
                : new File(projectCanonical, path).getCanonicalFile();
        if (!isInside(projectCanonical, file)) {
            throw new IllegalArgumentException("path 超出项目目录: " + requestedPath);
        }
        return file;
    }

    private static boolean isInside(File root, File target) throws IOException {
        String rootPath = root.getCanonicalPath();
        String targetPath = target.getCanonicalPath();
        return targetPath.equals(rootPath) || targetPath.startsWith(rootPath + File.separator);
    }

    private static String relativePath(File project, File file) throws IOException {
        String root = project.getCanonicalPath();
        String target = file.getCanonicalPath();
        if (target.equals(root)) {
            return ".";
        }
        if (target.startsWith(root + File.separator)) {
            return target.substring(root.length() + 1).replace(File.separatorChar, '/');
        }
        return file.getName();
    }

    private static String readTextFile(File file, int maxBytes) throws IOException {
        long length = file.length();
        if (length > maxBytes) {
            throw new IllegalArgumentException("文件超过读取限制 " + maxBytes + " 字节");
        }
        byte[] data;
        try (FileInputStream input = new FileInputStream(file)) {
            ByteArrayOutputStream output = new ByteArrayOutputStream(
                    (int) Math.min(length, maxBytes));
            byte[] buffer = new byte[8192];
            int read;
            while ((read = input.read(buffer)) != -1) {
                output.write(buffer, 0, read);
            }
            data = output.toByteArray();
        }
        int probe = Math.min(data.length, 8192);
        for (int i = 0; i < probe; i++) {
            if (data[i] == 0) {
                throw new IllegalArgumentException("文件不是文本文件（包含 NUL 字节）");
            }
        }
        return new String(data, StandardCharsets.UTF_8);
    }

    private static Object parseJson(String text) throws JSONException {
        return new JSONTokener(text).nextValue();
    }

    private static String requireString(JSONObject args, String key) {
        if (!args.has(key) || args.isNull(key)) {
            throw new IllegalArgumentException("缺少参数: " + key);
        }
        Object value = args.opt(key);
        if (!(value instanceof String)) {
            throw new IllegalArgumentException("参数 " + key + " 必须是字符串");
        }
        return (String) value;
    }

    private static String optionalString(JSONObject args, String key, String defaultValue) {
        if (!args.has(key) || args.isNull(key)) {
            return defaultValue;
        }
        Object value = args.opt(key);
        return value instanceof String ? (String) value : String.valueOf(value);
    }

    private static boolean optionalBoolean(JSONObject args, String key, boolean defaultValue) {
        if (!args.has(key) || args.isNull(key)) {
            return defaultValue;
        }
        return args.optBoolean(key, defaultValue);
    }

    private static int optionalInt(JSONObject args, String key, int defaultValue) {
        if (!args.has(key) || args.isNull(key)) {
            return defaultValue;
        }
        return args.optInt(key, defaultValue);
    }

    private static String preview(String value) {
        String oneLine = value.replace("\n", "\\n").replace("\r", "\\r");
        return oneLine.length() > 80 ? oneLine.substring(0, 80) + "…" : oneLine;
    }

    private static String abbreviateLine(String line) {
        return line.length() > MAX_SEARCH_LINE_CHARS
                ? line.substring(0, MAX_SEARCH_LINE_CHARS) + "…" : line;
    }

    private static String message(Throwable error) {
        String message = error.getMessage();
        return message == null || message.isEmpty()
                ? error.getClass().getSimpleName() : message;
    }

    private static JSONObject stringProp(String description) throws JSONException {
        return prop("string", description);
    }

    private static JSONObject booleanProp(String description) throws JSONException {
        return prop("boolean", description);
    }

    private static JSONObject integerProp(String description) throws JSONException {
        return prop("integer", description);
    }

    private static JSONObject prop(String type, String description) throws JSONException {
        JSONObject property = new JSONObject();
        property.put("type", type);
        property.put("description", description);
        return property;
    }

    private static JSONObject arrayProp(String description, String itemType) throws JSONException {
        JSONObject property = prop("array", description);
        property.put("items", prop(itemType, "数组元素"));
        return property;
    }

    private static JSONObject schema(JSONObject properties, String... required) throws JSONException {
        JSONObject schema = new JSONObject();
        schema.put("type", "object");
        schema.put("properties", properties);
        schema.put("required", required(required));
        return schema;
    }

    private static JSONArray required(String... names) {
        JSONArray required = new JSONArray();
        for (String name : names) {
            required.put(name);
        }
        return required;
    }

    private static final class ViewDoc {
        File file;
        JSONObject root;
    }

    private static final class IconRef {
        final String fileName;
        final boolean generated;
        final String source;

        IconRef(String fileName, boolean generated, String source) {
            this.fileName = fileName;
            this.generated = generated;
            this.source = source;
        }
    }

    private static final class ToolSpec {
        final String name;
        final String title;
        final String summary;
        final String description;
        final JSONObject schema;
        final boolean readOnly;
        final boolean destructive;

        ToolSpec(String name, String title, String summary, String description,
                 JSONObject schema, boolean readOnly, boolean destructive) {
            this.name = name;
            this.title = title;
            this.summary = summary;
            this.description = description;
            this.schema = schema;
            this.readOnly = readOnly;
            this.destructive = destructive;
        }
    }
}
