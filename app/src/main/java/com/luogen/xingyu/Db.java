package com.luogen.xingyu;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

/** 本地数据库：历史、书签、引擎、快捷网站、下载、登录、站点权限、搜索历史。 */
public final class Db extends SQLiteOpenHelper {

    private static final String NAME = "xingyu.db";
    private static final int VERSION = 1;

    private static Db instance;

    private Db(Context c) {
        super(c.getApplicationContext(), NAME, null, VERSION);
    }

    public static synchronized Db get(Context c) {
        if (instance == null) instance = new Db(c);
        return instance;
    }

    public static synchronized void reset() {
        if (instance != null) {
            try {
                instance.close();
            } catch (Throwable ignore) {
            }
            instance = null;
        }
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE history(id INTEGER PRIMARY KEY AUTOINCREMENT,url TEXT,title TEXT,host TEXT,ts INTEGER)");
        db.execSQL("CREATE INDEX idx_hist_ts ON history(ts)");
        db.execSQL("CREATE TABLE marks(id INTEGER PRIMARY KEY AUTOINCREMENT,parent INTEGER DEFAULT 0,is_folder INTEGER DEFAULT 0,title TEXT,url TEXT,pos INTEGER DEFAULT 0,ts INTEGER)");
        db.execSQL("CREATE TABLE engines(id TEXT PRIMARY KEY,name TEXT,template TEXT,pos INTEGER DEFAULT 0)");
        db.execSQL("CREATE TABLE quicks(id INTEGER PRIMARY KEY AUTOINCREMENT,title TEXT,url TEXT,pos INTEGER DEFAULT 0)");
        db.execSQL("CREATE TABLE downloads(id INTEGER PRIMARY KEY AUTOINCREMENT,url TEXT,name TEXT,mime TEXT,size INTEGER,done INTEGER,status INTEGER,path TEXT,ts INTEGER)");
        db.execSQL("CREATE TABLE logins(id INTEGER PRIMARY KEY AUTOINCREMENT,origin TEXT,username TEXT,password TEXT,note TEXT,ts INTEGER)");
        db.execSQL("CREATE TABLE perms(host TEXT,kind TEXT,value INTEGER,PRIMARY KEY(host,kind))");
        db.execSQL("CREATE TABLE searches(id INTEGER PRIMARY KEY AUTOINCREMENT,text TEXT,ts INTEGER)");

        ContentValues e = new ContentValues();
        addEngine(db, "baidu", "百度", "https://m.baidu.com/s?word=%s", 0);
        addEngine(db, "bing", "必应", "https://www.bing.com/search?q=%s", 1);
        addEngine(db, "ddg", "DuckDuckGo", "https://duckduckgo.com/?q=%s", 2);
        addEngine(db, "google", "Google", "https://www.google.com/search?q=%s", 3);
        addEngine(db, "sogou", "搜狗", "https://m.sogou.com/web/searchList.jsp?keyword=%s", 4);
        addEngine(db, "so360", "360 搜索", "https://m.so.com/s?q=%s", 5);

        addQuick(db, "百度", "https://m.baidu.com", 0);
        addQuick(db, "微博", "https://m.weibo.cn", 1);
        addQuick(db, "知乎", "https://www.zhihu.com", 2);
        addQuick(db, "哔哩哔哩", "https://m.bilibili.com", 3);
        addQuick(db, "淘宝", "https://m.taobao.com", 4);
        addQuick(db, "京东", "https://m.jd.com", 5);
        addQuick(db, "网易新闻", "https://m.163.com", 6);
        addQuick(db, "GitHub", "https://github.com", 7);
    }

    private void addEngine(SQLiteDatabase db, String id, String name, String tpl, int pos) {
        ContentValues v = new ContentValues();
        v.put("id", id);
        v.put("name", name);
        v.put("template", tpl);
        v.put("pos", pos);
        db.insert("engines", null, v);
    }

    private void addQuick(SQLiteDatabase db, String title, String url, int pos) {
        ContentValues v = new ContentValues();
        v.put("title", title);
        v.put("url", url);
        v.put("pos", pos);
        db.insert("quicks", null, v);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // 版本升级时保留用户数据，仅补充新表
    }

    // ------------------------------------------------------------ 历史

    public void addHistory(String url, String title) {
        if (url == null || url.startsWith("about:") || url.startsWith("data:")) return;
        String host = Hosts.hostOf(url);
        ContentValues v = new ContentValues();
        v.put("url", url);
        v.put("title", title == null ? "" : title);
        v.put("host", host);
        v.put("ts", System.currentTimeMillis());
        try {
            getWritableDatabase().insert("history", null, v);
        } catch (Throwable ignore) {
        }
        trimHistory(20000);
    }

    private void trimHistory(int keep) {
        try {
            getWritableDatabase().execSQL("DELETE FROM history WHERE id NOT IN (SELECT id FROM history ORDER BY ts DESC LIMIT " + keep + ")");
        } catch (Throwable ignore) {
        }
    }

    public static final class Hist {
        public long id;
        public String url;
        public String title;
        public long ts;
    }

    public List<Hist> history(String query, int limit) {
        List<Hist> out = new ArrayList<>();
        String sql = "SELECT id,url,title,ts FROM history";
        String[] args = null;
        if (query != null && !query.trim().isEmpty()) {
            sql += " WHERE url LIKE ? OR title LIKE ?";
            String like = "%" + query.trim() + "%";
            args = new String[]{like, like};
        }
        sql += " ORDER BY ts DESC LIMIT " + limit;
        Cursor c = null;
        try {
            c = getReadableDatabase().rawQuery(sql, args);
            while (c.moveToNext()) {
                Hist h = new Hist();
                h.id = c.getLong(0);
                h.url = c.getString(1);
                h.title = c.getString(2);
                h.ts = c.getLong(3);
                out.add(h);
            }
        } catch (Throwable ignore) {
        } finally {
            if (c != null) c.close();
        }
        return out;
    }

    public void deleteHistory(long id) {
        try {
            getWritableDatabase().delete("history", "id=?", new String[]{String.valueOf(id)});
        } catch (Throwable ignore) {
        }
    }

    public void deleteHistoryDay(long start, long end) {
        try {
            getWritableDatabase().delete("history", "ts>=? AND ts<?", new String[]{String.valueOf(start), String.valueOf(end)});
        } catch (Throwable ignore) {
        }
    }

    public void clearHistory() {
        try {
            getWritableDatabase().delete("history", null, null);
        } catch (Throwable ignore) {
        }
    }

    // ------------------------------------------------------------ 书签

    public static final class Mark {
        public long id;
        public long parent;
        public boolean folder;
        public String title;
        public String url;
    }

    public long addMark(long parent, boolean folder, String title, String url) {
        ContentValues v = new ContentValues();
        v.put("parent", parent);
        v.put("is_folder", folder ? 1 : 0);
        v.put("title", title == null ? "" : title);
        v.put("url", url == null ? "" : url);
        v.put("ts", System.currentTimeMillis());
        try {
            return getWritableDatabase().insert("marks", null, v);
        } catch (Throwable t) {
            return -1;
        }
    }

    public List<Mark> marks(long parent) {
        List<Mark> out = new ArrayList<>();
        Cursor c = null;
        try {
            c = getReadableDatabase().rawQuery(
                    "SELECT id,parent,is_folder,title,url FROM marks WHERE parent=? ORDER BY is_folder DESC,title ASC",
                    new String[]{String.valueOf(parent)});
            while (c.moveToNext()) {
                Mark m = new Mark();
                m.id = c.getLong(0);
                m.parent = c.getLong(1);
                m.folder = c.getInt(2) == 1;
                m.title = c.getString(3);
                m.url = c.getString(4);
                out.add(m);
            }
        } catch (Throwable ignore) {
        } finally {
            if (c != null) c.close();
        }
        return out;
    }

    public List<Mark> searchMarks(String q) {
        List<Mark> out = new ArrayList<>();
        String like = "%" + (q == null ? "" : q.trim()) + "%";
        Cursor c = null;
        try {
            c = getReadableDatabase().rawQuery(
                    "SELECT id,parent,is_folder,title,url FROM marks WHERE title LIKE ? OR url LIKE ? ORDER BY is_folder DESC,title ASC",
                    new String[]{like, like});
            while (c.moveToNext()) {
                Mark m = new Mark();
                m.id = c.getLong(0);
                m.parent = c.getLong(1);
                m.folder = c.getInt(2) == 1;
                m.title = c.getString(3);
                m.url = c.getString(4);
                if (!m.folder) out.add(m);
            }
        } catch (Throwable ignore) {
        } finally {
            if (c != null) c.close();
        }
        return out;
    }

    public List<Mark> allMarks() {
        List<Mark> out = new ArrayList<>();
        Cursor c = null;
        try {
            c = getReadableDatabase().rawQuery("SELECT id,parent,is_folder,title,url FROM marks ORDER BY parent,title", null);
            while (c.moveToNext()) {
                Mark m = new Mark();
                m.id = c.getLong(0);
                m.parent = c.getLong(1);
                m.folder = c.getInt(2) == 1;
                m.title = c.getString(3);
                m.url = c.getString(4);
                out.add(m);
            }
        } catch (Throwable ignore) {
        } finally {
            if (c != null) c.close();
        }
        return out;
    }

    public void updateMark(long id, String title, String url) {
        ContentValues v = new ContentValues();
        v.put("title", title);
        if (url != null) v.put("url", url);
        try {
            getWritableDatabase().update("marks", v, "id=?", new String[]{String.valueOf(id)});
        } catch (Throwable ignore) {
        }
    }

    public void deleteMark(long id) {
        try {
            SQLiteDatabase db = getWritableDatabase();
            db.delete("marks", "parent=?", new String[]{String.valueOf(id)});
            db.delete("marks", "id=?", new String[]{String.valueOf(id)});
        } catch (Throwable ignore) {
        }
    }

    public void moveMark(long id, long parent) {
        ContentValues v = new ContentValues();
        v.put("parent", parent);
        try {
            getWritableDatabase().update("marks", v, "id=?", new String[]{String.valueOf(id)});
        } catch (Throwable ignore) {
        }
    }

    public boolean isBookmarked(String url) {
        if (url == null) return false;
        Cursor c = null;
        try {
            c = getReadableDatabase().rawQuery("SELECT 1 FROM marks WHERE url=? AND is_folder=0 LIMIT 1", new String[]{url});
            return c.moveToFirst();
        } catch (Throwable t) {
            return false;
        } finally {
            if (c != null) c.close();
        }
    }

    public String folderName(long id) {
        if (id == 0) return "书签";
        Cursor c = null;
        try {
            c = getReadableDatabase().rawQuery("SELECT title FROM marks WHERE id=?", new String[]{String.valueOf(id)});
            if (c.moveToFirst()) return c.getString(0);
        } catch (Throwable ignore) {
        } finally {
            if (c != null) c.close();
        }
        return "书签";
    }

    // ------------------------------------------------------------ 搜索引擎

    public static final class Engine {
        public String id;
        public String name;
        public String template;
    }

    public List<Engine> engines() {
        List<Engine> out = new ArrayList<>();
        Cursor c = null;
        try {
            c = getReadableDatabase().rawQuery("SELECT id,name,template FROM engines ORDER BY pos", null);
            while (c.moveToNext()) {
                Engine e = new Engine();
                e.id = c.getString(0);
                e.name = c.getString(1);
                e.template = c.getString(2);
                out.add(e);
            }
        } catch (Throwable ignore) {
        } finally {
            if (c != null) c.close();
        }
        return out;
    }

    public Engine engine(String id) {
        for (Engine e : engines()) {
            if (e.id.equals(id)) return e;
        }
        return null;
    }

    public Engine defaultEngine(Context ctx) {
        Engine e = engine(Prefs.defaultEngine(ctx));
        if (e == null) {
            List<Engine> all = engines();
            if (!all.isEmpty()) e = all.get(0);
        }
        return e;
    }

    public long addEngine(String id, String name, String template) {
        ContentValues v = new ContentValues();
        v.put("id", id);
        v.put("name", name);
        v.put("template", template);
        v.put("pos", engines().size());
        try {
            return getWritableDatabase().insert("engines", null, v);
        } catch (Throwable t) {
            return -1;
        }
    }

    public void updateEngine(String id, String name, String template) {
        ContentValues v = new ContentValues();
        v.put("name", name);
        v.put("template", template);
        try {
            getWritableDatabase().update("engines", v, "id=?", new String[]{id});
        } catch (Throwable ignore) {
        }
    }

    public void deleteEngine(String id) {
        try {
            getWritableDatabase().delete("engines", "id=?", new String[]{id});
        } catch (Throwable ignore) {
        }
    }

    // ------------------------------------------------------------ 快捷网站

    public static final class Quick {
        public long id;
        public String title;
        public String url;
    }

    public List<Quick> quicks() {
        List<Quick> out = new ArrayList<>();
        Cursor c = null;
        try {
            c = getReadableDatabase().rawQuery("SELECT id,title,url FROM quicks ORDER BY pos", null);
            while (c.moveToNext()) {
                Quick q = new Quick();
                q.id = c.getLong(0);
                q.title = c.getString(1);
                q.url = c.getString(2);
                out.add(q);
            }
        } catch (Throwable ignore) {
        } finally {
            if (c != null) c.close();
        }
        return out;
    }

    public void addQuick(String title, String url) {
        ContentValues v = new ContentValues();
        v.put("title", title);
        v.put("url", url);
        v.put("pos", 1000);
        try {
            getWritableDatabase().insert("quicks", null, v);
        } catch (Throwable ignore) {
        }
    }

    public void updateQuick(long id, String title, String url) {
        ContentValues v = new ContentValues();
        v.put("title", title);
        v.put("url", url);
        try {
            getWritableDatabase().update("quicks", v, "id=?", new String[]{String.valueOf(id)});
        } catch (Throwable ignore) {
        }
    }

    public void deleteQuick(long id) {
        try {
            getWritableDatabase().delete("quicks", "id=?", new String[]{String.valueOf(id)});
        } catch (Throwable ignore) {
        }
    }

    public void reorderQuick(long id, int delta) {
        List<Quick> list = quicks();
        int idx = -1;
        for (int i = 0; i < list.size(); i++) if (list.get(i).id == id) idx = i;
        if (idx < 0) return;
        int target = idx + delta;
        if (target < 0 || target >= list.size()) return;
        try {
            SQLiteDatabase db = getWritableDatabase();
            ContentValues v = new ContentValues();
            long otherId = list.get(target).id;
            v.put("pos", target);
            db.update("quicks", v, "id=?", new String[]{String.valueOf(id)});
            ContentValues v2 = new ContentValues();
            v2.put("pos", idx);
            db.update("quicks", v2, "id=?", new String[]{String.valueOf(otherId)});
        } catch (Throwable ignore) {
        }
    }

    // ------------------------------------------------------------ 下载

    public static final int DL_RUNNING = 1;
    public static final int DL_DONE = 2;
    public static final int DL_FAILED = 3;
    public static final int DL_PAUSED = 4;
    public static final int DL_CANCELED = 5;

    public static final class Download {
        public long id;
        public String url;
        public String name;
        public String mime;
        public long size;
        public long done;
        public int status;
        public String path;
        public long ts;
    }

    public long addDownload(String url, String name, String mime, long size, String path) {
        ContentValues v = new ContentValues();
        v.put("url", url);
        v.put("name", name);
        v.put("mime", mime);
        v.put("size", size);
        v.put("done", 0);
        v.put("status", DL_RUNNING);
        v.put("path", path == null ? "" : path);
        v.put("ts", System.currentTimeMillis());
        try {
            return getWritableDatabase().insert("downloads", null, v);
        } catch (Throwable t) {
            return -1;
        }
    }

    public void updateDownload(long id, int status, long done, long size, String path) {
        ContentValues v = new ContentValues();
        if (status >= 0) v.put("status", status);
        if (done >= 0) v.put("done", done);
        if (size > 0) v.put("size", size);
        if (path != null) v.put("path", path);
        try {
            getWritableDatabase().update("downloads", v, "id=?", new String[]{String.valueOf(id)});
        } catch (Throwable ignore) {
        }
    }

    public List<Download> downloads(int statusFilter) {
        List<Download> out = new ArrayList<>();
        Cursor c = null;
        try {
            String sql = "SELECT id,url,name,mime,size,done,status,path,ts FROM downloads";
            if (statusFilter > 0) sql += " WHERE status=" + statusFilter;
            sql += " ORDER BY ts DESC";
            c = getReadableDatabase().rawQuery(sql, null);
            while (c.moveToNext()) {
                Download d = new Download();
                d.id = c.getLong(0);
                d.url = c.getString(1);
                d.name = c.getString(2);
                d.mime = c.getString(3);
                d.size = c.getLong(4);
                d.done = c.getLong(5);
                d.status = c.getInt(6);
                d.path = c.getString(7);
                d.ts = c.getLong(8);
                out.add(d);
            }
        } catch (Throwable ignore) {
        } finally {
            if (c != null) c.close();
        }
        return out;
    }

    public Download download(long id) {
        for (Download d : downloads(0)) if (d.id == id) return d;
        return null;
    }

    public void deleteDownload(long id) {
        try {
            getWritableDatabase().delete("downloads", "id=?", new String[]{String.valueOf(id)});
        } catch (Throwable ignore) {
        }
    }

    public void clearDownloads() {
        try {
            getWritableDatabase().delete("downloads", null, null);
        } catch (Throwable ignore) {
        }
    }

    public String uniqueName(String name) {
        List<Download> list = downloads(0);
        String base = name;
        String ext = "";
        int dot = name.lastIndexOf('.');
        if (dot > 0) {
            base = name.substring(0, dot);
            ext = name.substring(dot);
        }
        String candidate = name;
        int i = 1;
        boolean clash = true;
        while (clash) {
            clash = false;
            for (Download d : list) {
                if (candidate.equals(d.name) && d.status != DL_CANCELED) {
                    clash = true;
                    break;
                }
            }
            if (clash) {
                candidate = base + " (" + i + ")" + ext;
                i++;
            }
        }
        return candidate;
    }

    // ------------------------------------------------------------ 登录信息

    public static final class Login {
        public long id;
        public String origin;
        public String username;
        public String password;
        public String note;
        public long ts;
    }

    public void saveLogin(String origin, String username, String password, String note) {
        if (origin == null || username == null) return;
        String enc = Crypto.encrypt(password == null ? "" : password);
        Cursor c = null;
        try {
            c = getReadableDatabase().rawQuery("SELECT id FROM logins WHERE origin=? AND username=?",
                    new String[]{origin, username});
            ContentValues v = new ContentValues();
            v.put("origin", origin);
            v.put("username", username);
            v.put("password", enc);
            v.put("note", note);
            v.put("ts", System.currentTimeMillis());
            if (c.moveToFirst()) {
                getWritableDatabase().update("logins", v, "id=?", new String[]{String.valueOf(c.getLong(0))});
            } else {
                getWritableDatabase().insert("logins", null, v);
            }
        } catch (Throwable ignore) {
        } finally {
            if (c != null) c.close();
        }
    }

    public List<Login> logins(String query) {
        List<Login> out = new ArrayList<>();
        String sql = "SELECT id,origin,username,password,note,ts FROM logins";
        String[] args = null;
        if (query != null && !query.trim().isEmpty()) {
            sql += " WHERE origin LIKE ? OR username LIKE ?";
            String like = "%" + query.trim() + "%";
            args = new String[]{like, like};
        }
        sql += " ORDER BY ts DESC";
        Cursor c = null;
        try {
            c = getReadableDatabase().rawQuery(sql, args);
            while (c.moveToNext()) {
                Login l = new Login();
                l.id = c.getLong(0);
                l.origin = c.getString(1);
                l.username = c.getString(2);
                l.password = Crypto.decrypt(c.getString(3));
                l.note = c.getString(4);
                l.ts = c.getLong(5);
                out.add(l);
            }
        } catch (Throwable ignore) {
        } finally {
            if (c != null) c.close();
        }
        return out;
    }

    /** 供内核自动填充使用的明文（仅在内存中出现）。 */
    public List<Login> loginsForOrigin(String origin) {
        List<Login> out = new ArrayList<>();
        if (origin == null) return out;
        String key = origin.replaceAll("/$", "");
        for (Login l : logins(null)) {
            String o = l.origin == null ? "" : l.origin.replaceAll("/$", "");
            if (o.equalsIgnoreCase(key) || o.contains(Hosts.hostOf(key))) out.add(l);
        }
        return out;
    }

    public void deleteLogin(long id) {
        try {
            getWritableDatabase().delete("logins", "id=?", new String[]{String.valueOf(id)});
        } catch (Throwable ignore) {
        }
    }

    public void clearLogins() {
        try {
            getWritableDatabase().delete("logins", null, null);
        } catch (Throwable ignore) {
        }
    }

    // ------------------------------------------------------------ 站点权限

    public int perm(String host, String kind, int def) {
        Cursor c = null;
        try {
            c = getReadableDatabase().rawQuery("SELECT value FROM perms WHERE host=? AND kind=?",
                    new String[]{host, kind});
            if (c.moveToFirst()) return c.getInt(0);
        } catch (Throwable ignore) {
        } finally {
            if (c != null) c.close();
        }
        return def;
    }

    public void setPerm(String host, String kind, int value) {
        ContentValues v = new ContentValues();
        v.put("host", host);
        v.put("kind", kind);
        v.put("value", value);
        try {
            getWritableDatabase().insertWithOnConflict("perms", null, v, SQLiteDatabase.CONFLICT_REPLACE);
        } catch (Throwable ignore) {
        }
    }

    public void deletePermHost(String host) {
        try {
            getWritableDatabase().delete("perms", "host=?", new String[]{host});
        } catch (Throwable ignore) {
        }
    }

    public List<String> permHosts() {
        List<String> out = new ArrayList<>();
        Cursor c = null;
        try {
            c = getReadableDatabase().rawQuery("SELECT DISTINCT host FROM perms ORDER BY host", null);
            while (c.moveToNext()) out.add(c.getString(0));
        } catch (Throwable ignore) {
        } finally {
            if (c != null) c.close();
        }
        return out;
    }

    // ------------------------------------------------------------ 搜索历史

    public void addSearch(String text) {
        if (text == null || text.trim().isEmpty()) return;
        try {
            SQLiteDatabase db = getWritableDatabase();
            db.delete("searches", "text=?", new String[]{text});
            ContentValues v = new ContentValues();
            v.put("text", text);
            v.put("ts", System.currentTimeMillis());
            db.insert("searches", null, v);
            db.execSQL("DELETE FROM searches WHERE id NOT IN (SELECT id FROM searches ORDER BY ts DESC LIMIT 200)");
        } catch (Throwable ignore) {
        }
    }

    public List<String> searches(int limit) {
        List<String> out = new ArrayList<>();
        Cursor c = null;
        try {
            c = getReadableDatabase().rawQuery("SELECT text FROM searches ORDER BY ts DESC LIMIT " + limit, null);
            while (c.moveToNext()) out.add(c.getString(0));
        } catch (Throwable ignore) {
        } finally {
            if (c != null) c.close();
        }
        return out;
    }

    public void clearSearches() {
        try {
            getWritableDatabase().delete("searches", null, null);
        } catch (Throwable ignore) {
        }
    }
}
