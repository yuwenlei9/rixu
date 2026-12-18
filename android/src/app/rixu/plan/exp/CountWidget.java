package app.rixu.plan.exp;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.util.SizeF;
import android.view.View;
import android.widget.RemoteViews;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;

/**
 * 桌面小部件（3.6.2 双显）：倒计时大数字 + 今日任务。
 * - 小尺寸只显倒计时；大尺寸加今日任务列表（完成数、勾选直接完成、点行打开任务）。
 * - 数据由页面 rixu.countwidget 桥实时推送 JSON；天数在每次更新时按目标日重算，
 *   跨天不打开应用也准（系统每 30 分钟 + 开机/闹钟/勾选时刷新）。
 * - 勾选经 ActionReceiver 写 pending（应用下次打开/存活时立即生效），
 *   同时乐观更新小部件缓存，桌面立刻变勾。
 */
public class CountWidget extends AppWidgetProvider {
    @Override
    public void onUpdate(Context ctx, AppWidgetManager mgr, int[] ids) {
        for (int id : ids) updateOne(ctx, mgr, id);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context ctx, AppWidgetManager mgr, int id, Bundle options) {
        updateOne(ctx, mgr, id);
    }

    public static void refreshAll(Context ctx) {
        try {
            AppWidgetManager mgr = AppWidgetManager.getInstance(ctx);
            int[] ids = mgr.getAppWidgetIds(new ComponentName(ctx, CountWidget.class));
            for (int id : ids) updateOne(ctx, mgr, id);
        } catch (Exception ignored) {}
    }

    private static int idOf(Context ctx, String name) {
        return ctx.getResources().getIdentifier(name, "id", ctx.getPackageName());
    }

    private static PendingIntent openApp(Context ctx, int req, String open) {
        Intent intent = new Intent(ctx, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP
                | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        if (open != null && !open.isEmpty()) intent.putExtra("open", open);
        return PendingIntent.getActivity(ctx, req, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static JSONObject payload(Context ctx) {
        SharedPreferences p = ctx.getSharedPreferences("rixu_native", Context.MODE_PRIVATE);
        try { return new JSONObject(p.getString("countWidget", "{}")); }
        catch (Exception e) { return new JSONObject(); }
    }

    /** 按目标日重算天数（跨天实时）；无目标日用页面推送的 days。 */
    private static long liveDays(JSONObject o) {
        long epoch = o.optLong("targetEpoch", 0);
        if (epoch > 0) {
            Calendar t = Calendar.getInstance(); t.setTimeInMillis(epoch);
            Calendar n = Calendar.getInstance();
            long td = dayStart(t), nd = dayStart(n);
            return Math.round((td - nd) / 86400000.0);
        }
        return o.optLong("days", 0);
    }

    private static long dayStart(Calendar c) {
        Calendar d = (Calendar) c.clone();
        d.set(Calendar.HOUR_OF_DAY, 0); d.set(Calendar.MINUTE, 0);
        d.set(Calendar.SECOND, 0); d.set(Calendar.MILLISECOND, 0);
        return d.getTimeInMillis();
    }

    private static void fillHero(Context ctx, RemoteViews rv, JSONObject o) {
        String icon = o.optString("icon", "⏳");
        String title = o.optString("title", "日序倒计时");
        String date = o.optString("date", "");
        boolean up = "up".equals(o.optString("mode", "down"));
        long days = liveDays(o);
        String suffix = up ? (days < 0 ? "已经" : days == 0 ? "今天开始" : "还有")
                : (days > 0 ? "还有" : days == 0 ? "就是今天" : "已过");
        if (!title.endsWith("还有") && !title.endsWith("已经") && !title.endsWith("已过")
                && !title.endsWith("就是今天") && !title.endsWith("今天开始")) title = title + suffix;
        rv.setTextViewText(idOf(ctx, "wTitle"), icon + " " + title);
        rv.setTextViewText(idOf(ctx, "wDays"), String.valueOf(Math.abs(days)));
        String sub = date.isEmpty() ? "日序 · 点开看全部" : "目标日 " + date;
        rv.setTextViewText(idOf(ctx, "wSub"), sub);
    }

    private static RemoteViews buildSmall(Context ctx, JSONObject o) {
        int layout = ctx.getResources().getIdentifier("widget_count", "layout", ctx.getPackageName());
        RemoteViews rv = new RemoteViews(ctx.getPackageName(), layout);
        fillHero(ctx, rv, o);
        rv.setOnClickPendingIntent(idOf(ctx, "wRoot"), openApp(ctx, 4200, "open:c:widget"));
        return rv;
    }

    private static RemoteViews buildBig(Context ctx, JSONObject o) {
        int layout = ctx.getResources().getIdentifier("widget_count_big", "layout", ctx.getPackageName());
        RemoteViews rv = new RemoteViews(ctx.getPackageName(), layout);
        fillHero(ctx, rv, o);
        rv.setOnClickPendingIntent(idOf(ctx, "wHero"), openApp(ctx, 4200, "open:c:widget"));
        int todayCount = o.optInt("todayCount", 0);
        int todayDone = o.optInt("todayDone", 0);
        rv.setTextViewText(idOf(ctx, "wTaskHead"),
                "今日任务 · 待办 " + todayCount + " · 已完成 " + todayDone);
        JSONArray tasks = o.optJSONArray("tasks");
        int n = tasks == null ? 0 : Math.min(5, tasks.length());
        for (int i = 0; i < 5; i++) {
            int rowId = idOf(ctx, "wRow" + i);
            if (i >= n) { rv.setViewVisibility(rowId, View.GONE); continue; }
            rv.setViewVisibility(rowId, View.VISIBLE);
            JSONObject t = tasks.optJSONObject(i);
            if (t == null) continue;
            String tid = t.optString("id", "");
            boolean done = t.optBoolean("done", false);
            rv.setTextViewText(idOf(ctx, "wCheck" + i), done ? "✓" : "○");
            rv.setTextViewText(idOf(ctx, "wTask" + i), t.optString("title", ""));
            rv.setTextViewText(idOf(ctx, "wTime" + i), t.optString("time", ""));
            rv.setOnClickPendingIntent(idOf(ctx, "wTask" + i), openApp(ctx, 4300 + i, "open:t:" + tid));
            if (!done && !tid.isEmpty()) {
                Intent act = new Intent(ctx, ActionReceiver.class);
                act.setAction("app.rixu.plan.exp.NOTIF_ACTION");
                act.putExtra("cmd", "taskdone:" + tid);
                act.putExtra("nid", 0);
                act.putExtra("widget", true);
                PendingIntent pi = PendingIntent.getBroadcast(ctx, 4400 + i, act,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                rv.setOnClickPendingIntent(idOf(ctx, "wCheck" + i), pi);
            } else {
                rv.setOnClickPendingIntent(idOf(ctx, "wCheck" + i), openApp(ctx, 4300 + i, "open:t:" + tid));
            }
        }
        rv.setViewVisibility(idOf(ctx, "wEmpty"), n == 0 ? View.VISIBLE : View.GONE);
        return rv;
    }

    private static void updateOne(Context ctx, AppWidgetManager mgr, int id) {
        JSONObject o = payload(ctx);
        if (Build.VERSION.SDK_INT >= 31) {
            Map<SizeF, RemoteViews> map = new HashMap<>();
            map.put(new SizeF(110, 40), buildSmall(ctx, o));
            map.put(new SizeF(250, 110), buildBig(ctx, o));
            mgr.updateAppWidget(id, new RemoteViews(map));
        } else {
            Bundle opt = mgr.getAppWidgetOptions(id);
            int h = opt == null ? 0 : opt.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0);
            mgr.updateAppWidget(id, h >= 110 ? buildBig(ctx, o) : buildSmall(ctx, o));
        }
    }

    /** 小部件勾选后乐观更新缓存（桌面立刻变勾），应用内数据由 pending 对齐。 */
    public static void optimisticDone(Context ctx, String taskId) {
        try {
            SharedPreferences p = ctx.getSharedPreferences("rixu_native", Context.MODE_PRIVATE);
            JSONObject o = new JSONObject(p.getString("countWidget", "{}"));
            JSONArray tasks = o.optJSONArray("tasks");
            if (tasks != null) {
                for (int i = 0; i < tasks.length(); i++) {
                    JSONObject t = tasks.optJSONObject(i);
                    if (t != null && taskId.equals(t.optString("id")) && !t.optBoolean("done", false)) {
                        t.put("done", true);
                        o.put("todayCount", Math.max(0, o.optInt("todayCount", 0) - 1));
                        o.put("todayDone", o.optInt("todayDone", 0) + 1);
                    }
                }
            }
            p.edit().putString("countWidget", o.toString()).apply();
        } catch (Exception ignored) {}
        refreshAll(ctx);
    }
}
