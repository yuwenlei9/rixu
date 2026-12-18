package app.rixu.plan.exp;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** 系统闹钟到点：拉起前台响铃服务（闹钟流铃声+震动+全屏通知）。 */
public class AlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        int slot = intent.getIntExtra("slot", 0);
        String open = intent.getStringExtra("open");
        String title = intent.getStringExtra("title");
        if (title == null || title.isEmpty()) title = "日序提醒";
        AlarmService.ring(context, slot, open, title);
    }
}
