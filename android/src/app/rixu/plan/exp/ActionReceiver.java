package app.rixu.plan.exp;

import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** 通知按钮动作：写入 pending；进程存活时立即让页面执行（暂停/停止当场生效），
 *  进程已死则下次打开 nativePull 执行。番茄按钮先乐观刷新通知。 */
public class ActionReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        String cmd = intent.getStringExtra("cmd");
        if (cmd == null || cmd.isEmpty()) return;
        int nid = intent.getIntExtra("nid", 0);
        android.content.SharedPreferences p =
                context.getSharedPreferences("rixu_native", Context.MODE_PRIVATE);
        String old = p.getString("pending", "");
        p.edit().putString("pending", old == null || old.isEmpty() ? cmd : old + "\n" + cmd).apply();
        // 完成/打卡/延后同时停掉正在响的闹钟
        if (cmd.startsWith("taskdone:") || cmd.startsWith("habitdone:") || cmd.startsWith("tasksnooze:")) {
            AlarmService.stopRinging(context);
        }
        if (intent.getBooleanExtra("widget", false) && cmd.startsWith("taskdone:")) {
            CountWidget.optimisticDone(context, cmd.substring(9));
        }
        if (cmd.startsWith("focus:")) {
            Notifier.focusActionOptimistic(context, cmd);
        } else if (nid != 0) {
            NotificationManager nm = (NotificationManager)
                    context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.cancel(nid);
        }
        if (MainActivity.instance != null) MainActivity.instance.applyPendingNow();
    }
}
