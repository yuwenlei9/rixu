package app.rixu.plan.exp;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.Bundle;
import android.app.AlarmManager;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.net.Uri;
import org.json.JSONObject;

/**
 * 通知岛适配：
 * - 番茄钟进行中 = 常驻 ongoing 通知 + 进度 + 倒计时 + 暂停/继续/结束动作；
 *   Android 16 (API 36) 上用 ProgressStyle + setShortCriticalText +
 *   android.requestPromotedOngoing extra 请求 Live Update 提升，
 *   ColorOS 16 流体云 / HyperOS 超级岛按标准 API 自动上岛；
 *   低版本系统呈现为常驻进度通知（状态栏图标 + 通知栏常驻）。
 * - 任务/习惯提醒带「完成/打卡」「延后 10 分钟」动作，动作经
 *   ActionReceiver 写入 pending，页面回到前台时 nativePull 执行。
 * - 渠道分组：番茄钟 / 任务提醒 / 习惯提醒，用户可在系统设置分别控制。
 */
public final class Notifier {
    public static final String CH_FOCUS = "rixu_focus";
    public static final String CH_FOCUS2 = "rixu_focus2";
    public static final String CH_TASKS = "rixu_tasks";
    public static final String CH_HABITS = "rixu_habits";
    public static final String CH_ALARM = "rixu_alarm";
    public static final String CH_ALARM2 = "rixu_alarm2";
    public static final String CH_ALARM_SILENT = "rixu_alarm_silent";
    public static final int FOCUS_ID = 4001;
    private static final String GROUP = "rixu";

    private Notifier() {}

    private static NotificationManager nm(Context ctx) {
        return (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
    }

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences("rixu_native", Context.MODE_PRIVATE);
    }

    public static int smallIcon(Context ctx) {
        int id = ctx.getResources().getIdentifier("ic_stat_rixu", "drawable", ctx.getPackageName());
        if (id != 0) return id;
        id = ctx.getResources().getIdentifier("ic_launcher", "mipmap", ctx.getPackageName());
        return id != 0 ? id : android.R.drawable.ic_dialog_info;
    }

    public static void ensureChannels(Context ctx) {
        NotificationManager nm = nm(ctx);
        if (nm == null) return;
        // 流体云/Live Updates：渠道重要性须高于 MIN，旧渠道 LOW 且不可改，换 rixu_focus2=DEFAULT 无声
        try { nm.deleteNotificationChannel(CH_FOCUS); } catch (Exception ignored) {}
        if (nm.getNotificationChannel(CH_FOCUS2) == null) {
            NotificationChannel ch = new NotificationChannel(
                    CH_FOCUS2, "番茄钟 / 流体云", NotificationManager.IMPORTANCE_DEFAULT);
            ch.setDescription("专注进行中的实时活动（流体云胶囊 / 通知岛）");
            ch.setShowBadge(false);
            ch.setSound(null, null);
            ch.enableVibration(false);
            nm.createNotificationChannel(ch);
        }
        if (nm.getNotificationChannel(CH_TASKS) == null) {
            NotificationChannel ch = new NotificationChannel(
                    CH_TASKS, "任务提醒", NotificationManager.IMPORTANCE_HIGH);
            ch.setDescription("日序任务到点提醒，可直接完成或延后");
            ch.enableVibration(true);
            nm.createNotificationChannel(ch);
        }
        // 3.6.2：旧闹钟渠道可能被系统/用户改过声音且渠道创建后不可改，
        // 换新渠道 rixu_alarm2（高重要性+震动；铃声由 AlarmService 闹钟流循环播放）
        try { nm.deleteNotificationChannel(CH_ALARM); } catch (Exception ignored) {}
        if (nm.getNotificationChannel(CH_ALARM2) == null) {
            NotificationChannel ch = new NotificationChannel(
                    CH_ALARM2, "系统闹钟提醒", NotificationManager.IMPORTANCE_HIGH);
            ch.setDescription("任务/习惯/番茄/倒计时到点：闹钟铃声 + 震动 + 全屏提醒");
            ch.enableVibration(true);
            ch.setVibrationPattern(new long[]{0, 500, 250, 500, 250, 800});
            ch.setSound(null, null);
            ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            try { ch.setBypassDnd(true); } catch (Exception ignored) {}
            nm.createNotificationChannel(ch);
        }
        if (nm.getNotificationChannel(CH_ALARM_SILENT) == null) {
            NotificationChannel ch = new NotificationChannel(
                    CH_ALARM_SILENT, "系统闹钟提醒（无振动）", NotificationManager.IMPORTANCE_HIGH);
            ch.setDescription("振动开关关闭时使用：只弹通知，不振动");
            ch.enableVibration(false);
            ch.setSound(null, null);
            ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            try { ch.setBypassDnd(true); } catch (Exception ignored) {}
            nm.createNotificationChannel(ch);
        }
        if (nm.getNotificationChannel(CH_HABITS) == null) {
            NotificationChannel ch = new NotificationChannel(
                    CH_HABITS, "习惯提醒", NotificationManager.IMPORTANCE_DEFAULT);
            ch.setDescription("日序习惯打卡提醒，可直接打卡");
            nm.createNotificationChannel(ch);
        }
    }

    public static void ensureChannel(Context ctx) { ensureChannels(ctx); }

    private static PendingIntent openIntent(Context ctx, int req, String open) {
        Intent intent = new Intent(ctx, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP
                | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        if (open != null && !open.isEmpty()) intent.putExtra("open", open);
        return PendingIntent.getActivity(ctx, req, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    public static Notification.Action action(Context ctx, int req, String label, String cmd, int nid) {
        Intent intent = new Intent(ctx, ActionReceiver.class);
        intent.setAction("app.rixu.plan.exp.NOTIF_ACTION");
        intent.putExtra("cmd", cmd);
        intent.putExtra("nid", nid);
        PendingIntent pi = PendingIntent.getBroadcast(ctx, req, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Icon icon = Icon.createWithResource(ctx, smallIcon(ctx));
        return new Notification.Action.Builder(icon, label, pi).build();
    }

    /** 通用即时通知（页面 rixu.notify） */
    public static void show(Context ctx, int id, String title, String body, String open) {
        ensureChannels(ctx);
        Notification n = new Notification.Builder(ctx, CH_TASKS)
                .setSmallIcon(smallIcon(ctx))
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new Notification.BigTextStyle().bigText(body))
                .setContentIntent(openIntent(ctx, id, open))
                .setGroup(GROUP)
                .setAutoCancel(true)
                .build();
        NotificationManager nm = nm(ctx);
        if (nm != null) nm.notify(id, n);
    }

    /** 任务/习惯到点提醒：带完成/延后动作。open 形如 open:t:<id> / open:h:<id> */
    public static void showReminder(Context ctx, int id, String title, String body, String open) {
        ensureChannels(ctx);
        boolean habit = open != null && open.startsWith("open:h:");
        boolean count = open != null && open.startsWith("open:c:");
        String itemId = "";
        if (open != null && open.length() > 7) itemId = open.substring(7);
        Notification.Builder b = new Notification.Builder(ctx, habit ? CH_HABITS : CH_TASKS)
                .setSmallIcon(smallIcon(ctx))
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new Notification.BigTextStyle().bigText(body))
                .setContentIntent(openIntent(ctx, id, open))
                .setGroup(GROUP)
                .setCategory(Notification.CATEGORY_REMINDER)
                .setAutoCancel(true);
        if (!itemId.isEmpty() && !count) {
            if (habit) {
                b.addAction(action(ctx, id * 10 + 1, "打卡", "habitdone:" + itemId, id));
            } else {
                b.addAction(action(ctx, id * 10 + 1, "完成", "taskdone:" + itemId, id));
                b.addAction(action(ctx, id * 10 + 2, "延后 10 分钟", "tasksnooze:" + itemId, id));
            }
        }
        NotificationManager nm = nm(ctx);
        if (nm != null) nm.notify(id, b.build());
    }

    /** 页面 rixu.focus 桥：JSON {state,title,endAt,remainSec,totalSec} */
    public static void focusFromJson(Context ctx, String payload) {
        try {
            JSONObject o = new JSONObject(payload);
            String state = o.optString("state", "off");
            if ("off".equals(state)) { cancelFocus(ctx); return; }
            showFocus(ctx, state, o.optString("title", "自由专注"),
                    o.optLong("endAt", 0), o.optLong("remainSec", 0), o.optLong("totalSec", 0));
        } catch (Exception ignored) {
        }
    }

    public static void showFocus(Context ctx, String state, String title,
                                 long endAt, long remainSec, long totalSec) {
        ensureChannels(ctx);
        boolean running = "running".equals(state);
        if (running && endAt > 0) remainSec = Math.max(0, (endAt - System.currentTimeMillis()) / 1000);
        prefs(ctx).edit()
                .putString("focusState", state)
                .putString("focusTitle", title)
                .putLong("focusEndAt", endAt)
                .putLong("focusRemain", remainSec)
                .putLong("focusTotal", totalSec)
                .apply();

        scheduleFocusEnd(ctx, running ? endAt : 0, title);
        String mmss = String.format("%02d:%02d", remainSec / 60, remainSec % 60);
        Notification.Builder b = new Notification.Builder(ctx, CH_FOCUS2)
                .setSmallIcon(smallIcon(ctx))
                .setContentTitle((running ? "专注中 · " : "已暂停 · ") + title)
                .setContentText(running ? "还剩 " + mmss : "已暂停，还剩 " + mmss)
                .setContentIntent(openIntent(ctx, FOCUS_ID, null))
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(running)
                .setCategory(Notification.CATEGORY_STOPWATCH)
                .setVisibility(Notification.VISIBILITY_PUBLIC);
        if (running && endAt > System.currentTimeMillis()) {
            b.setWhen(endAt).setUsesChronometer(true).setChronometerCountDown(true);
        }
        long done = totalSec > 0 ? Math.max(0, totalSec - remainSec) : 0;
        if (Build.VERSION.SDK_INT >= 36) {
            Notification.ProgressStyle style = new Notification.ProgressStyle()
                    .setStyledByProgress(true)
                    .setProgress(totalSec > 0 ? (int) Math.min(100, done * 100 / totalSec) : 0);
            if (totalSec > 0) {
                style.addProgressSegment(new Notification.ProgressStyle.Segment(100));
            }
            try { style.setProgressTrackerIcon(Icon.createWithResource(ctx, smallIcon(ctx))); }
            catch (Exception ignored) {}
            b.setStyle(style);
            b.setShortCriticalText(mmss);
            Bundle extras = new Bundle();
            extras.putBoolean("android.requestPromotedOngoing", true);
            b.addExtras(extras);
            // API 36.1+ 正式 setter（反射，36.0 用上面的 extra 等效）
            try {
                Notification.Builder.class.getMethod("setRequestPromotedOngoing", boolean.class)
                        .invoke(b, true);
            } catch (Exception ignored) {}
        } else if (totalSec > 0) {
            b.setProgress((int) totalSec, (int) done, false);
        }
        b.addAction(action(ctx, 9101, running ? "暂停" : "继续",
                running ? "focus:pause" : "focus:resume", FOCUS_ID));
        b.addAction(action(ctx, 9102, "结束", "focus:stop", FOCUS_ID));
        NotificationManager nm = nm(ctx);
        if (nm != null) nm.notify(FOCUS_ID, b.build());
    }

    public static void cancelFocus(Context ctx) {
        scheduleFocusEnd(ctx, 0, "");
        prefs(ctx).edit().remove("focusState").remove("focusTitle")
                .remove("focusEndAt").remove("focusRemain").remove("focusTotal").apply();
        NotificationManager nm = nm(ctx);
        if (nm != null) nm.cancel(FOCUS_ID);
    }

    /** 通知按钮在页面不在前台时，先乐观刷新通知本身，页面回前台再对齐计时 */
    public static void focusActionOptimistic(Context ctx, String cmd) {
        SharedPreferences p = prefs(ctx);
        String state = p.getString("focusState", "");
        String title = p.getString("focusTitle", "自由专注");
        long endAt = p.getLong("focusEndAt", 0);
        long remain = p.getLong("focusRemain", 0);
        long total = p.getLong("focusTotal", 0);
        if ("focus:stop".equals(cmd)) { cancelFocus(ctx); return; }
        if ("focus:pause".equals(cmd) && "running".equals(state)) {
            long left = endAt > 0 ? Math.max(0, (endAt - System.currentTimeMillis()) / 1000) : remain;
            showFocus(ctx, "paused", title, 0, left, total);
        } else if ("focus:resume".equals(cmd) && "paused".equals(state)) {
            showFocus(ctx, "running", title, System.currentTimeMillis() + remain * 1000, remain, total);
        }
    }

    /** 系统闹钟到点：闹钟铃声+震动，可选全屏提醒，带完成/延后/打卡动作 */
    public static void showAlarmFallback(Context ctx, int id, String body, String open) {
        ensureChannels(ctx);
        boolean habit = open != null && open.startsWith("open:h:");
        boolean count = open != null && open.startsWith("open:c:");
        String itemId = (open != null && open.length() > 7) ? open.substring(7) : "";
        Notification.Builder b = new Notification.Builder(ctx, CH_ALARM2)
                .setSmallIcon(smallIcon(ctx))
                .setContentTitle(count ? "日序倒计时" : "日序提醒")
                .setContentText(body)
                .setStyle(new Notification.BigTextStyle().bigText(body))
                .setContentIntent(openIntent(ctx, id, open))
                .setCategory(Notification.CATEGORY_ALARM)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setAutoCancel(true);
        if (prefs(ctx).getBoolean("alarmFull", true)) {
            b.setFullScreenIntent(openIntent(ctx, id + 50000, open), true);
        }
        if (!itemId.isEmpty() && !count) {
            if (habit) b.addAction(action(ctx, id * 10 + 1, "打卡", "habitdone:" + itemId, id));
            else {
                b.addAction(action(ctx, id * 10 + 1, "完成", "taskdone:" + itemId, id));
                b.addAction(action(ctx, id * 10 + 2, "延后 10 分钟", "tasksnooze:" + itemId, id));
            }
        }
        NotificationManager nm = nm(ctx);
        if (nm != null) nm.notify(id, b.build());
    }
    /** 番茄结束系统闹钟（slot 900） */
    public static void scheduleFocusEnd(Context ctx, long endAt, String title) {
        if (endAt > System.currentTimeMillis()) {
            AlarmScheduler.schedule(ctx, 900, endAt, "", "专注结束：" + title);
        } else {
            AlarmScheduler.cancel(ctx, 900);
        }
    }
}
