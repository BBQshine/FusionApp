"""Create the IDE's replacement LuaApplication (no /sdcard/AndroLua creation)."""
import io, os

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, 'build', 'jadx', 'sources', 'com', 'androlua', 'LuaApplication.java')
DST_DIR = os.path.join(ROOT, 'app', 'src', 'main', 'java', 'com', 'androlua')
DST = os.path.join(DST_DIR, 'LuaApplication.java')

text = io.open(SRC, encoding='utf-8').read()

old_oncreate = '''    @Override // android.app.Application
    public void onCreate() {
        super.onCreate();
        mApp = this;
        CrashHandler.getInstance().init(getApplicationContext());
        this.mSharedPreferences = getSharedPreferences(this);
        if (Environment.getExternalStorageState().equals("mounted")) {
            this.luaExtDir = Environment.getExternalStorageDirectory().getAbsolutePath() + "/AndroLua";
        } else {
            for (File file : new File("/storage").listFiles()) {
                String[] list = file.list();
                if (list != null && list.length > 5) {
                    this.luaExtDir = file.getAbsolutePath() + "/AndroLua";
                }
            }
            if (this.luaExtDir == null) {
                this.luaExtDir = getDir("AndroLua", 0).getAbsolutePath();
            }
        }
        File file2 = new File(this.luaExtDir);
        if (!file2.exists()) {
            file2.mkdirs();
        }
'''

new_oncreate = '''    @Override // android.app.Application
    public void onCreate() {
        super.onCreate();
        mApp = this;
        CrashHandler.getInstance().init(getApplicationContext());
        this.mSharedPreferences = getSharedPreferences(this);
        // Never create a public "AndroLua" folder in the shared storage root.
        // Keep everything inside the app-private external directory instead.
        File ext = getExternalFilesDir(null);
        if (ext == null) {
            ext = getFilesDir();
        }
        this.luaExtDir = ext.getAbsolutePath();
'''

if old_oncreate not in text:
    raise SystemExit('onCreate block not found')

text = text.replace(old_oncreate, new_oncreate)

# setLuaExtDir: keep user supplied name under the app-private dir, ignore absolute roots.
old_set = '''    @Override // com.androlua.LuaContext
    public void setLuaExtDir(String str) {
        if (Environment.getExternalStorageState().equals("mounted")) {
            this.luaExtDir = new File(Environment.getExternalStorageDirectory().getAbsolutePath(), str).getAbsolutePath();
            return;
        }
        for (File file : new File("/storage").listFiles()) {
            String[] list = file.list();
            if (list != null && list.length > 5) {
                this.luaExtDir = new File(file, str).getAbsolutePath();
            }
        }
        if (this.luaExtDir == null) {
            this.luaExtDir = getDir(str, 0).getAbsolutePath();
        }
    }
'''
new_set = '''    @Override // com.androlua.LuaContext
    public void setLuaExtDir(String str) {
        File base = getExternalFilesDir(null);
        if (base == null) {
            base = getFilesDir();
        }
        this.luaExtDir = new File(base, new File(str).getName()).getAbsolutePath();
    }
'''
if old_set in text:
    text = text.replace(old_set, new_set)
else:
    print('warn: setLuaExtDir block not matched')

os.makedirs(DST_DIR, exist_ok=True)
io.open(DST, 'w', encoding='utf-8').write(text)
print('wrote', DST)
