package app.rixu.plan.exp;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.graphics.drawable.Icon;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.VibrationEffect;
import android.os.Vibrator;

/**
 * 闹钟响铃前台服务（3.6.2）：到点由 AlarmReceiver 拉起，
 * 闹钟音量流循环铃声 + 震动 + 全屏提醒通知，90 秒自动停。
 * 通知动作：停止响铃 / 延后 10 分钟 / 完成 / 打卡；点通知打开应用并停铃。
 * 参照 AOSP DeskClock 的做法：渠道本身不带声，铃声由服务播放，
 * 避免渠道单次短音 + 静音模式下听不见。
 */
public class AlarmService extends Service {
    public static final String ACT_RING = "app.rixu.plan.exp.ALARM_RING";
    public static final String ACT_STOP = "app.rixu.plan.exp.ALARM_STOP";
    public static final String ACT_SNOOZE = "app.rixu.plan.exp.ALARM_SNOOZE";
    private static final long AUTO_STOP_MS = 90_000;

    private MediaPlayer player;
    private Ringtone fallbackTone;
    private Vibrator vibrator;
    private PowerManager.WakeLock wakeLock;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private int slot;
    private String open = "";
    private String title = "日序提醒";
    private int notifId;

    public static void ring(Context ctx, int slot, String open, String title) {
        Intent i = new Intent(ctx, AlarmService.class);
        i.setAction(ACT_RING);
        i.putExtra("slot", slot);
        i.putExtra("open", open == null ? "" : open);
        i.putExtra("title", title == null ? "日序提醒" : title);
        try {
            if (Build.VERSION.SDK_INT >= 26) ctx.startForegroundService(i);
            else ctx.startService(i);
        } catch (Exception e) {
            // 前台服务被拦时的兜底：普通高优先级通知（渠道带震动）
            Notifier.showAlarmFallback(ctx, 2000 + slot, title, open);
        }
    }

    public static void stopRinging(Context ctx) {
        try {
            Intent i = new Intent(ctx, AlarmService.class);
            i.setAction(ACT_STOP);
            ctx.startService(i);
        } catch (Exception ignored) {
        }
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? ACT_RING : intent.getAction();
        if (ACT_STOP.equals(action)) {
            stopEverything();
            stopSelf();
            return START_NOT_STICKY;
        }
        if (ACT_SNOOZE.equals(action)) {
            long at = System.currentTimeMillis() + 10 * 60_000L;
            AlarmScheduler.schedule(this, slot, at, open, title);
            stopEverything();
            stopSelf();
            return START_NOT_STICKY;
        }
        if (intent != null) {
            slot = intent.getIntExtra("slot", 0);
            open = intent.getStringExtra("open");
            if (open == null) open = "";
            title = intent.getStringExtra("title");
            if (title == null || title.isEmpty()) title = "日序提醒";
        }
        notifId = 2000 + slot;
        // 已响过的登记清掉（延后/重复登记由页面 nativeSync 重新排）
        if (slot != 999) {
            SharedPreferences p = AlarmScheduler.prefs(this);
            String cur = p.getString("alarm_" + slot, "");
            try {
                long epoch = Long.parseLong(cur.split("\\|", 3)[0]);
                if (epoch <= System.currentTimeMillis() + 1000) p.edit().remove("alarm_" + slot).apply();
            } catch (Exception ignored) {
            }
        }
        // 3.6.16 双登记去重：同一 slot 2 分钟内只响一次（测试 slot 999 除外）
        if (slot != 999) {
            SharedPreferences p0 = AlarmScheduler.prefs(this);
            long last = p0.getLong("lastRing_" + slot, 0);
            if (System.currentTimeMillis() - last < 120_000) { stopSelf(); return START_NOT_STICKY; }
            p0.edit().putLong("lastRing_" + slot, System.currentTimeMillis()).apply();
        }
        Notifier.ensureChannels(this);
        Notification n = buildNotification();
        // 先把通知发出去：前台服务若被系统拦（国产 ROM/类型限制），用户至少收到通知
        try {
            NotificationManager nm0 = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm0 != null) nm0.notify(notifId, n);
        } catch (Exception ignored) {}
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(notifId, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
            } else {
                startForeground(notifId, n);
            }
        } catch (Exception e) {
            try { startForeground(notifId, n); } catch (Exception ignored) {}
        }
        acquireWakeLock();
        startSound();
        startVibrate();
        handler.removeCallbacksAndMessages(null);
        handler.postDelayed(() -> { stopEverything(); stopSelf(); }, AUTO_STOP_MS);
        return START_NOT_STICKY;
    }

    private Notification buildNotification() {
        boolean habit = open.startsWith("open:h:");
        boolean count = open.startsWith("open:c:");
        String itemId = open.length() > 7 ? open.substring(7) : "";
        Intent openApp = new Intent(this, MainActivity.class);
        openApp.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP
                | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        if (!open.isEmpty()) openApp.putExtra("open", open);
        openApp.putExtra("alarmstop", true);
        PendingIntent contentPi = PendingIntent.getActivity(this, notifId, openApp,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        boolean vibPref = AlarmScheduler.prefs(this).getBoolean("alarmVibrate", true);
        Notification.Builder b = new Notification.Builder(this, vibPref ? Notifier.CH_ALARM2 : Notifier.CH_ALARM_SILENT)
                .setSmallIcon(Notifier.smallIcon(this))
                .setContentTitle(count ? "日序倒计时" : "日序闹钟提醒")
                .setContentText(title)
                .setStyle(new Notification.BigTextStyle().bigText(title))
                .setContentIntent(contentPi)
                .setCategory(Notification.CATEGORY_ALARM)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setOngoing(true)
                .setAutoCancel(false)
                .setDeleteIntent(servicePi(ACT_STOP, notifId * 10 + 9));
        // 全屏提醒默认开（设置里可关）；系统未授权时自动退化为横幅
        boolean fullPref = AlarmScheduler.prefs(this).getBoolean("alarmFull", true);
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        boolean canFull = Build.VERSION.SDK_INT < 34 || (nm != null && nm.canUseFullScreenIntent());
        if (fullPref && canFull) b.setFullScreenIntent(contentPi, true);

        b.addAction(actionPi("停止响铃", ACT_STOP, notifId * 10 + 1));
        if (slot != 900) b.addAction(actionPi("延后 10 分钟", ACT_SNOOZE, notifId * 10 + 2));
        if (!itemId.isEmpty() && !count) {
            if (habit) b.addAction(Notifier.action(this, notifId * 10 + 3, "打卡", "habitdone:" + itemId, notifId));
            else b.addAction(Notifier.action(this, notifId * 10 + 3, "完成", "taskdone:" + itemId, notifId));
        }
        return b.build();
    }

    private PendingIntent servicePi(String action, int req) {
        Intent i = new Intent(this, AlarmService.class);
        i.setAction(action);
        return PendingIntent.getService(this, req, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private Notification.Action actionPi(String label, String action, int req) {
        Icon icon = Icon.createWithResource(this, Notifier.smallIcon(this));
        return new Notification.Action.Builder(icon, label, servicePi(action, req)).build();
    }

    private void startSound() {
        stopSound();
        if (!AlarmScheduler.prefs(this).getBoolean("alarmSound", true)) return; // 响铃开关关：只弹通知
        Uri found = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
        if (found == null) found = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE);
        if (found == null) found = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
        if (found == null) return;
        final Uri uri = found;
        try {
            player = new MediaPlayer();
            player.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build());
            player.setDataSource(this, uri);
            player.setLooping(true);
            player.setOnErrorListener((mp, what, extra) -> { playFallback(uri); return true; });
            player.prepare();
            player.start();
        } catch (Exception e) {
            playFallback(uri);
        }
    }

    private void playFallback(Uri uri) {
        try {
            stopSound();
            fallbackTone = RingtoneManager.getRingtone(this, uri);
            if (fallbackTone != null) {
                fallbackTone.setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build());
                if (Build.VERSION.SDK_INT >= 28) fallbackTone.setLooping(true);
                fallbackTone.play();
            }
        } catch (Exception ignored) {
        }
    }

    private void stopSound() {
        try { if (player != null) { player.stop(); player.release(); } } catch (Exception ignored) {}
        player = null;
        try { if (fallbackTone != null) fallbackTone.stop(); } catch (Exception ignored) {}
        fallbackTone = null;
    }

    private void startVibrate() {
        if (!AlarmScheduler.prefs(this).getBoolean("alarmVibrate", true)) return; // 振动开关关
        try {
            vibrator = (Vibrator) getSystemService(VIBRATOR_SERVICE);
            if (vibrator == null || !vibrator.hasVibrator()) return;
            long[] pattern = {0, 500, 250, 500, 250, 800, 400};
            if (Build.VERSION.SDK_INT >= 26) {
                vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0),
                        new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build());
            } else {
                vibrator.vibrate(pattern, 0);
            }
        } catch (Exception ignored) {
        }
    }

    private void acquireWakeLock() {
        try {
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            if (pm == null) return;
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "rixu:alarm");
            wakeLock.setReferenceCounted(false);
            wakeLock.acquire(2 * 60_000L);
        } catch (Exception ignored) {
        }
    }

    private void stopEverything() {
        handler.removeCallbacksAndMessages(null);
        stopSound();
        try { if (vibrator != null) vibrator.cancel(); } catch (Exception ignored) {}
        try { if (wakeLock != null && wakeLock.isHeld()) wakeLock.release(); } catch (Exception ignored) {}
        try { stopForeground(true); } catch (Exception ignored) {}
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm != null && notifId != 0) nm.cancel(notifId);
    }

    @Override
    public void onDestroy() {
        stopEverything();
        super.onDestroy();
    }
}
