package app.rixu.plan.exp;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** 开机 / 应用更新 / 精确闹钟权限变更 / 改时间后恢复已登记的系统闹钟。 */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        Notifier.ensureChannels(context);
        AlarmScheduler.rescheduleAll(context);
        CountWidget.refreshAll(context);
    }
}
