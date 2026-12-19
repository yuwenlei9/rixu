package app.rixu.plan.exp;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** 开机 / 应用更新 / 精确闹钟权限变更 / 改时间后恢复已登记的系统闹钟。 */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        // 解锁触发的恢复限流 1 小时，避免频繁解锁反复登记
        if (intent != null && Intent.ACTION_USER_PRESENT.equals(intent.getAction())) {
            android.content.SharedPreferences p = AlarmScheduler.prefs(context);
            long last = p.getLong("lastUserPresentResched", 0);
            if (System.currentTimeMillis() - last < 3600_000) return;
            p.edit().putLong("lastUserPresentResched", System.currentTimeMillis()).apply();
        }
        Notifier.ensureChannels(context);
        AlarmScheduler.rescheduleAll(context);
        CountWidget.refreshAll(context);
    }
}
