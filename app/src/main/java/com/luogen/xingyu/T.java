package com.luogen.xingyu;

import android.content.Context;

import java.util.HashMap;
import java.util.Map;

/**
 * 界面文案多语言。以简体中文原文为 key，按设置中的语言输出。
 * 未翻译的条目回退中文，保证任何语言下都不会出现空白。
 */
public final class T {

    private static final Map<String, String> EN = new HashMap<>();
    private static final Map<String, String> TW = new HashMap<>();
    private static final Map<String, String> JA = new HashMap<>();

    private T() {
    }

    public static String t(Context c, String zh) {
        String lang = Prefs.lang(c);
        switch (lang) {
            case "en":
                return EN.containsKey(zh) ? EN.get(zh) : zh;
            case "zh-TW":
                return TW.containsKey(zh) ? TW.get(zh) : zh;
            case "ja":
                return JA.containsKey(zh) ? JA.get(zh) : (EN.containsKey(zh) ? EN.get(zh) : zh);
            default:
                return zh;
        }
    }

    private static void put(String zh, String en, String tw, String ja) {
        EN.put(zh, en);
        if (tw != null) TW.put(zh, tw);
        if (ja != null) JA.put(zh, ja);
    }

    static {
        put("返回", "Back", "返回", "戻る");
        put("前进", "Forward", "前進", "進む");
        put("首页", "Home", "首頁", "ホーム");
        put("标签", "Tabs", "分頁", "タブ");
        put("更多", "More", "更多", "その他");
        put("刷新", "Reload", "重新整理", "再読み込み");
        put("停止", "Stop", "停止", "停止");
        put("关闭", "Close", "關閉", "閉じる");
        put("新建标签", "New tab", "新增分頁", "新しいタブ");
        put("无痕标签", "Private tab", "無痕分頁", "プライベートタブ");
        put("搜索", "Search", "搜尋", "検索");
        put("设置", "Settings", "設定", "設定");
        put("书签", "Bookmarks", "書籤", "ブックマーク");
        put("历史", "History", "歷史", "履歴");
        put("下载", "Downloads", "下載", "ダウンロード");
        put("分享", "Share", "分享", "共有");
        put("保存网页", "Save page", "儲存網頁", "ページを保存");
        put("导出 PDF", "Export PDF", "匯出 PDF", "PDF に保存");
        put("页面内查找", "Find in page", "頁面內尋找", "ページ内検索");
        put("查看源码", "View source", "檢視原始碼", "ソースを表示");
        put("朗读页面", "Read aloud", "朗讀頁面", "読み上げ");
        put("分屏", "Split view", "分割畫面", "分割表示");
        put("悬浮窗", "Float window", "懸浮視窗", "フローティング");
        put("密码管理", "Passwords", "密碼管理", "パスワード");
        put("网站权限", "Site permissions", "網站權限", "サイト権限");
        put("广告拦截", "Ad blocking", "廣告封鎖", "広告ブロック");
        put("清除数据", "Clear data", "清除資料", "データ消去");
        put("搜索引擎", "Search engines", "搜尋引擎", "検索エンジン");
        put("默认", "Default", "預設", "既定");
        put("添加", "Add", "新增", "追加");
        put("编辑", "Edit", "編輯", "編集");
        put("删除", "Delete", "刪除", "削除");
        put("重命名", "Rename", "重新命名", "名前を変更");
        put("取消", "Cancel", "取消", "キャンセル");
        put("确定", "OK", "確定", "OK");
        put("全选", "Select all", "全選", "すべて選択");
        put("保存", "Save", "儲存", "保存");
        put("恢复默认", "Restore defaults", "還原預設", "初期化");
        put("关于", "About", "關於", "このアプリについて");
        put("检查更新", "Check for updates", "檢查更新", "アップデート確認");
        put("反馈与帮助", "Feedback", "意見回饋", "フィードバック");
        put("隐私政策", "Privacy policy", "隱私權政策", "プライバシー");
        put("用户协议", "Terms of service", "使用者條款", "利用規約");
        put("个人资料", "Profile", "個人資料", "プロフィール");
        put("常规", "General", "一般", "一般");
        put("外观", "Appearance", "外觀", "外観");
        put("隐私与安全", "Privacy & security", "隱私與安全", "プライバシー");
        put("数据管理", "Data", "資料管理", "データ");
        put("语言", "Language", "語言", "言語");
        put("主题", "Theme", "主題", "テーマ");
        put("字体", "Font", "字型", "フォント");
        put("字号", "Text size", "字級", "文字サイズ");
        put("地址栏位置", "Address bar position", "網址列位置", "アドレスバー位置");
        put("顶部", "Top", "頂部", "上部");
        put("底部", "Bottom", "底部", "下部");
        put("首页模式", "Home page", "首頁模式", "ホーム画面");
        put("空白页", "Blank page", "空白頁", "空白ページ");
        put("快捷书签", "Shortcut grid", "捷徑書籤", "ショートカット");
        put("退出时", "On exit", "退出時", "終了時");
        put("保留标签", "Keep tabs", "保留分頁", "タブを保持");
        put("关闭标签", "Close tabs", "關閉分頁", "タブを閉じる");
        put("新链接打开方式", "Open links", "新連結開啟方式", "リンクの開き方");
        put("当前标签", "Current tab", "目前分頁", "現在のタブ");
        put("新前台标签", "New foreground tab", "新前景分頁", "新規タブ(前面)");
        put("后台标签", "Background tab", "背景分頁", "バックグラウンド");
        put("恢复上次页面", "Restore last session", "恢復上次頁面", "前回を復元");
        put("下拉刷新", "Pull to refresh", "下拉重新整理", "引っ張って更新");
        put("滚动隐藏工具栏", "Hide toolbar on scroll", "捲動隱藏工具列", "スクロールで非表示");
        put("工具栏按钮", "Toolbar buttons", "工具列按鈕", "ツールバー項目");
        put("第三方 Cookie", "Third-party cookies", "第三方 Cookie", "サードパーティCookie");
        put("网站权限询问", "Ask per site", "網站權限詢問", "サイトごとに確認");
        put("允许", "Allow", "允許", "許可");
        put("拒绝", "Deny", "拒絕", "拒否");
        put("每次询问", "Ask every time", "每次詢問", "毎回確認");
        put("浏览器标识", "User agent", "瀏覽器識別", "ユーザーエージェント");
        put("手机", "Mobile", "手機", "モバイル");
        put("电脑", "Desktop", "電腦", "デスクトップ");
        put("自定义", "Custom", "自訂", "カスタム");
        put("证书警告", "Certificate warnings", "憑證警告", "証明書警告");
        put("退出时清空历史", "Clear history on exit", "退出時清空歷史", "終了時に履歴消去");
        put("导入书签", "Import bookmarks", "匯入書籤", "ブックマーク読込");
        put("导出书签", "Export bookmarks", "匯出書籤", "ブックマーク書出");
        put("备份数据", "Backup data", "備份資料", "バックアップ");
        put("恢复数据", "Restore data", "還原資料", "復元");
        put("全部导入", "Import all", "全部匯入", "すべて読込");
        put("选择性导出", "Export selected", "選擇性匯出", "選択して書出");
        put("正在下载", "Downloading", "下載中", "ダウンロード中");
        put("已完成", "Completed", "已完成", "完了");
        put("下载失败", "Failed", "失敗", "失敗");
        put("暂停", "Pause", "暫停", "一時停止");
        put("继续", "Resume", "繼續", "再開");
        put("打开", "Open", "開啟", "開く");
        put("用其他应用打开", "Open with", "用其他應用開啟", "他のアプリで開く");
        put("仅删记录", "Remove record only", "僅刪記錄", "記録のみ削除");
        put("连文件一起删除", "Delete file too", "連檔案刪除", "ファイルも削除");
        put("立即安装", "Install now", "立即安裝", "今すぐインストール");
        put("选中", "Selected", "已選", "選択中");
        put("搜索历史", "Search history", "搜尋歷史", "検索履歴");
        put("清除搜索历史", "Clear search history", "清除搜尋歷史", "検索履歴を消去");
        put("网页通知", "Web notifications", "網頁通知", "Web通知");
        put("通知已开启", "Notifications on", "通知已開啟", "通知オン");
        put("通知被关闭", "Notifications off", "通知已關閉", "通知オフ");
        put("移动数据提醒", "Mobile data warning", "行動數據提醒", "モバイルデータ警告");
        put("以后不再提示", "Don't show again", "不再提示", "今後表示しない");
        put("欢迎使用", "Welcome", "歡迎使用", "ようこそ");
        put("输入网址或搜索内容", "Search or type URL", "輸入網址或搜尋", "検索またはURL");
        put("新建", "New", "新增", "追加");
        put("文件夹", "Folder", "資料夾", "フォルダー");
        put("移动到", "Move to", "移動到", "移動先");
        put("重名文件自动编号", "Auto rename duplicates", "重名自動編號", "重複名を自動採番");
        put("下载前询问保存位置", "Ask where to save", "下載前詢問位置", "保存先を確認");
        put("保存位置", "Save location", "儲存位置", "保存先");
        put("默认浏览器", "Default browser", "預設瀏覽器", "既定ブラウザ");
        put("设为默认浏览器", "Set as default browser", "設為預設瀏覽器", "既定に設定");
        put("版本", "Version", "版本", "バージョン");
        put("已是最新版本", "Up to date", "已是最新版本", "最新版です");
        put("发现新版本", "New version available", "發現新版本", "新しい版があります");
        put("立即更新", "Update now", "立即更新", "今すぐ更新");
        put("稍后", "Later", "稍後", "後で");
        put("正在检查", "Checking", "檢查中", "確認中");
        put("网络不可用", "No network", "網路不可用", "ネットワークなし");
        put("页面加载失败", "Page failed to load", "頁面載入失敗", "読み込み失敗");
        put("证书错误", "Certificate error", "憑證錯誤", "証明書エラー");
        put("连接超时", "Connection timed out", "連線逾時", "タイムアウト");
        put("重试", "Retry", "重試", "再試行");
        put("返回上一页", "Go back", "返回上一頁", "戻る");
        put("打开外部应用", "Open external app", "開啟外部應用", "外部アプリを開く");
        put("链接", "Link", "連結", "リンク");
        put("复制链接", "Copy link", "複製連結", "リンクをコピー");
        put("复制文字", "Copy text", "複製文字", "テキストをコピー");
        put("新标签打开", "Open in new tab", "新分頁開啟", "新しいタブで開く");
        put("后台打开", "Open in background", "背景開啟", "バックグラウンドで開く");
        put("保存图片", "Save image", "儲存圖片", "画像を保存");
        put("保存密码", "Save password", "儲存密碼", "パスワードを保存");
        put("不保存", "Not now", "不儲存", "保存しない");
        put("用户名", "Username", "使用者名稱", "ユーザー名");
        put("密码", "Password", "密碼", "パスワード");
        put("备注", "Note", "備註", "メモ");
        put("已保存的登录", "Saved logins", "已儲存的登入", "保存済みログイン");
        put("允许", "Allow", "允許", "許可");
        put("拒绝", "Deny", "拒絕", "拒否");
        put("此网站请求使用", "This site requests", "此網站要求使用", "このサイトの要求");
        put("摄像头", "Camera", "攝影機", "カメラ");
        put("麦克风", "Microphone", "麥克風", "マイク");
        put("位置", "Location", "位置", "位置情報");
        put("通知", "Notifications", "通知", "通知");
        put("可以", "Allow", "允許", "許可");
        put("不可以", "Deny", "拒絕", "拒否");
        put("用户脚本", "User scripts", "使用者腳本", "ユーザースクリプト");
        put("广告规则", "Ad rules", "廣告規則", "広告ルール");
        put("已拦截", "Blocked", "已封鎖", "ブロック済み");
        put("天气", "Weather", "天氣", "天気");
        put("设置城市", "Set city", "設定城市", "都市を設定");
        put("反馈内容", "Feedback", "回饋內容", "フィードバック内容");
        put("提交", "Submit", "提交", "送信");
        put("复制诊断信息", "Copy diagnostics", "複製診斷資訊", "診断情報をコピー");
        put("打开议题页面", "Open issue page", "開啟議題頁面", "Issueページを開く");
        put("我的仓库", "My repository", "我的倉庫", "リポジトリ");
        put("联系方式", "Contact", "聯絡方式", "連絡先");
        put("修改头像", "Change avatar", "更換頭像", "アイコン変更");
        put("昵称", "Nickname", "暱稱", "ニックネーム");
        put("未登录", "Not signed in", "未登入", "未ログイン");
        put("编辑资料", "Edit profile", "編輯資料", "プロフィール編集");
        put("字号", "Text size", "字級", "文字サイズ");
        put("强制缩放", "Force zoom", "強制縮放", "強制ズーム");
        put("图片加载", "Load images", "載入圖片", "画像を読み込む");
        put("JavaScript", "JavaScript", "JavaScript", "JavaScript");
        put("自动跳转下载拦截", "Intercept auto downloads", "攔截自動下載", "自動DLを遮断");
        put("外部应用唤起", "App launch prompt", "外部應用喚起", "外部アプリ起動");
        put("网页文本", "Page text", "網頁文字", "ページ本文");
    }
}
