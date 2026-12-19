package app.rixu.plan.exp;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

/**
 * 系统闹钟登记（3.6.2 深修）：
 * - 首选 setAlarmClock：闹钟时钟级登记，不需要精确闹钟权限，
 *   豁免 Doze / App Standby，ColorOS 等国产系统对闹钟类登记基本不杀，
 *   且到点启动前台服务有豁免。锁屏会显示下一个闹钟时间（时钟行为）。
 * - 兜底 setExactAndAllowWhileIdle（有精确权限时）→ setAndAllowWhileIdle。
 * - 登记持久化在 prefs alarm_<slot> = epoch|open|title，
 *   开机 / 应用更新 / 打开应用 / 精确权限变更时 rescheduleAll 恢复。
 */
public final class AlarmScheduler {
    private AlarmScheduler() {}

    public static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences("rixu_native", Context.MODE_PRIVATE);
    }

    public static PendingIntent operationIntent(Context ctx, int slot, String open, String title) {
        Intent i = new Intent(ctx, AlarmReceiver.class);
        i.putExtra("slot", slot);
        i.putExtra("open", open == null ? "" : open);
        i.putExtra("title", title == null ? "" : title);
        return PendingIntent.getBroadcast(ctx, 1000 + slot, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static PendingIntent showIntent(Context ctx, int slot, String open) {
        Intent i = new Intent(ctx, MainActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP
                | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        if (open != null && !open.isEmpty()) i.putExtra("open", open);
        return PendingIntent.getActivity(ctx, 7000 + slot, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** 登记一个闹钟并持久化；epoch<=now 只登记不响由调用方保证。返回用的方式。 */
    public static String schedule(Context ctx, int slot, long epoch, String open, String title) {
        prefs(ctx).edit().putString("alarm_" + slot,
                epoch + "|" + (open == null ? "" : open) + "|" + (title == null ? "" : title)).apply();
        return scheduleRaw(ctx, slot, epoch, open, title);
    }

    public static String scheduleRaw(Context ctx, int slot, long epoch, String open, String title) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return "none";
        PendingIntent pi = operationIntent(ctx, slot, open, title);
        // 3.6.16 双登记：闹钟时钟级 + 精确闹钟备份（不同 PendingIntent，任一被系统清理另一个仍响；
        // AlarmService 按 slot 做 2 分钟去重，不会响两次）
        boolean clock = false, exact = false;
        try {
            am.setAlarmClock(new AlarmManager.AlarmClockInfo(epoch, showIntent(ctx, slot, open)), pi);
            clock = true;
        } catch (Exception ignored) {
        }
        try {
            if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) {
                Intent bi = new Intent(ctx, AlarmReceiver.class);
                bi.putExtra("slot", slot);
                bi.putExtra("open", open == null ? "" : open);
                bi.putExtra("title", title == null ? "" : title);
                PendingIntent backup = PendingIntent.getBroadcast(ctx, 6000 + slot, bi,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, epoch, backup);
                exact = true;
            }
        } catch (Exception ignored) {
        }
        if (clock || exact) return clock && exact ? "alarmclock+exact" : clock ? "alarmclock" : "exact";
        try {
            if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, epoch, pi);
                return "exact";
            }
        } catch (Exception ignored) {
        }
        try {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, epoch, pi);
            return "inexact";
        } catch (Exception ignored) {
            return "none";
        }
    }

    public static void cancel(Context ctx, int slot) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        PendingIntent pi = operationIntent(ctx, slot, "", "");
        if (am != null) am.cancel(pi);
        pi.cancel();
        try {
            Intent bi = new Intent(ctx, AlarmReceiver.class);
            PendingIntent backup = PendingIntent.getBroadcast(ctx, 6000 + slot, bi,
                    PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
            if (backup != null) { if (am != null) am.cancel(backup); backup.cancel(); }
        } catch (Exception ignored) {}
        prefs(ctx).edit().remove("alarm_" + slot).apply();
    }

    /** 恢复全部未到期的登记（开机/更新/打开应用/权限变更/改时间）。返回恢复条数。 */
    public static int rescheduleAll(Context ctx) {
        SharedPreferences p = prefs(ctx);
        long now = System.currentTimeMillis();
        int n = 0;
        for (String key : p.getAll().keySet()) {
            if (!key.startsWith("alarm_")) continue;
            try {
                int slot = Integer.parseInt(key.substring(6));
                String[] parts = String.valueOf(p.getString(key, "")).split("\\|", 3);
                long epoch = Long.parseLong(parts[0]);
                if (epoch <= now) { p.edit().remove(key).apply(); continue; }
                scheduleRaw(ctx, slot, epoch,
                        parts.length > 1 ? parts[1] : "",
                        parts.length > 2 ? parts[2] : "日序提醒");
                n++;
            } catch (Exception ignored) {
            }
        }
        // 番茄进行中：恢复结束闹钟与常驻通知
        String state = p.getString("focusState", "");
        long endAt = p.getLong("focusEndAt", 0);
        if ("running".equals(state) && endAt > now) {
            Notifier.scheduleFocusEnd(ctx, endAt, p.getString("focusTitle", "自由专注"));
            Notifier.showFocus(ctx, state, p.getString("focusTitle", "自由专注"),
                    endAt, (endAt - now) / 1000, p.getLong("focusTotal", 0));
        }
        return n;
    }

    /** 已登记闹钟数 + 最近一个 epoch（诊断用）。 */
    public static long[] registeredInfo(Context ctx) {
        SharedPreferences p = prefs(ctx);
        long now = System.currentTimeMillis();
        long count = 0, next = 0;
        for (String key : p.getAll().keySet()) {
            if (!key.startsWith("alarm_")) continue;
            try {
                long epoch = Long.parseLong(String.valueOf(p.getString(key, "")).split("\\|", 3)[0]);
                if (epoch > now) {
                    count++;
                    if (next == 0 || epoch < next) next = epoch;
                }
            } catch (Exception ignored) {
            }
        }
        return new long[]{count, next};
    }
}
