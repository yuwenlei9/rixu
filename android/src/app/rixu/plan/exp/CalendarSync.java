package app.rixu.plan.exp;

import android.Manifest;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.net.Uri;
import android.provider.CalendarContract;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.TimeZone;

/**
 * 系统日历同步（3.6.2，可选权限）：
 * - 在系统日历里建专用本地日历「日序」，任务/倒计时全量同步进去，
 *   带系统提醒（与应用闹钟双保险，系统日历通知也会响）。
 * - 全量替换：每次同步先删带 rixu-sync: 标记的旧事件再写入，幂等不重复。
 * - 读取：未来 60 天其他日历事件（排除日序专用日历），供应用内查看/转任务。
 * - 权限可选：没授权时所有方法返回状态，不崩、不强求。
 */
public final class CalendarSync {
    private static final String CAL_NAME = "日序";
    private static final String MARK = "rixu-sync:";

    private CalendarSync() {}

    public static boolean hasPerm(Context ctx) {
        return ctx.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED
                && ctx.checkSelfPermission(Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_GRANTED;
    }

    private static Uri asSyncAdapter(Uri uri) {
        return uri.buildUpon()
                .appendQueryParameter(CalendarContract.CALLER_IS_SYNCADAPTER, "true")
                .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_NAME, CAL_NAME)
                .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_TYPE, CalendarContract.ACCOUNT_TYPE_LOCAL)
                .build();
    }

    private static long findCalendar(Context ctx) {
        try (Cursor c = ctx.getContentResolver().query(CalendarContract.Calendars.CONTENT_URI,
                new String[]{CalendarContract.Calendars._ID},
                CalendarContract.Calendars.NAME + "=? AND " + CalendarContract.Calendars.ACCOUNT_TYPE + "=?",
                new String[]{CAL_NAME, CalendarContract.ACCOUNT_TYPE_LOCAL}, null)) {
            if (c != null && c.moveToFirst()) return c.getLong(0);
        } catch (Exception ignored) {}
        return -1;
    }

    private static long ensureCalendar(Context ctx) {
        long id = findCalendar(ctx);
        if (id > 0) return id;
        try {
            ContentValues v = new ContentValues();
            v.put(CalendarContract.Calendars.ACCOUNT_NAME, CAL_NAME);
            v.put(CalendarContract.Calendars.ACCOUNT_TYPE, CalendarContract.ACCOUNT_TYPE_LOCAL);
            v.put(CalendarContract.Calendars.NAME, CAL_NAME);
            v.put(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME, CAL_NAME);
            v.put(CalendarContract.Calendars.CALENDAR_COLOR, Color.parseColor("#0E7C7B"));
            v.put(CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL, CalendarContract.Calendars.CAL_ACCESS_OWNER);
            v.put(CalendarContract.Calendars.OWNER_ACCOUNT, CAL_NAME);
            v.put(CalendarContract.Calendars.VISIBLE, 1);
            v.put(CalendarContract.Calendars.SYNC_EVENTS, 1);
            v.put(CalendarContract.Calendars.CALENDAR_TIME_ZONE, TimeZone.getDefault().getID());
            Uri uri = ctx.getContentResolver().insert(asSyncAdapter(CalendarContract.Calendars.CONTENT_URI), v);
            if (uri != null) return ContentUris.parseId(uri);
        } catch (Exception ignored) {}
        return -1;
    }

    public static String status(Context ctx) {
        try {
            JSONObject o = new JSONObject();
            o.put("perm", hasPerm(ctx));
            o.put("calendar", hasPerm(ctx) && findCalendar(ctx) > 0);
            return o.toString();
        } catch (Exception e) { return "{}"; }
    }

    /** payload: JSON 数组 [{uid,title,start,end,allDay,remindMin}]，返回写入条数或 -1 */
    public static int sync(Context ctx, String payload) {
        if (!hasPerm(ctx)) return -1;
        long calId = ensureCalendar(ctx);
        if (calId <= 0) return -1;
        try {
            // 全量替换：删旧标记事件
            ctx.getContentResolver().delete(CalendarContract.Events.CONTENT_URI,
                    CalendarContract.Events.CALENDAR_ID + "=? AND " + CalendarContract.Events.DESCRIPTION + " LIKE ?",
                    new String[]{String.valueOf(calId), MARK + "%"});
            JSONArray arr = new JSONArray(payload);
            int n = 0;
            String tz = TimeZone.getDefault().getID();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject e = arr.optJSONObject(i);
                if (e == null) continue;
                long start = e.optLong("start", 0);
                long end = e.optLong("end", start + 3600000);
                if (start <= 0) continue;
                boolean allDay = e.optBoolean("allDay", false);
                ContentValues v = new ContentValues();
                v.put(CalendarContract.Events.CALENDAR_ID, calId);
                v.put(CalendarContract.Events.TITLE, e.optString("title", "日序提醒"));
                v.put(CalendarContract.Events.DESCRIPTION, MARK + e.optString("uid", String.valueOf(i)));
                v.put(CalendarContract.Events.DTSTART, start);
                v.put(CalendarContract.Events.DTEND, Math.max(end, start + 60000));
                v.put(CalendarContract.Events.EVENT_TIMEZONE, allDay ? "UTC" : tz);
                v.put(CalendarContract.Events.ALL_DAY, allDay ? 1 : 0);
                v.put(CalendarContract.Events.HAS_ALARM, 1);
                Uri uri = ctx.getContentResolver().insert(CalendarContract.Events.CONTENT_URI, v);
                if (uri == null) continue;
                long eventId = ContentUris.parseId(uri);
                int remind = e.optInt("remindMin", 0);
                ContentValues r = new ContentValues();
                r.put(CalendarContract.Reminders.EVENT_ID, eventId);
                r.put(CalendarContract.Reminders.MINUTES, Math.max(0, remind));
                r.put(CalendarContract.Reminders.METHOD, CalendarContract.Reminders.METHOD_ALERT);
                ctx.getContentResolver().insert(CalendarContract.Reminders.CONTENT_URI, r);
                n++;
            }
            return n;
        } catch (Exception e) {
            return -1;
        }
    }

    /** 读取未来 60 天其他日历事件（排除日序专用日历），JSON 数组字符串 */
    public static String read(Context ctx) { return readRange(ctx, 0, 60, 100); }

    /** 导出用：过去 30 天到未来 365 天系统待办/事件（含地点备注），上限 500 */
    public static String readExport(Context ctx) { return readRange(ctx, -30, 365, 500); }

    private static String readRange(Context ctx, int fromDays, int toDays, int cap) {
        JSONArray out = new JSONArray();
        if (!hasPerm(ctx)) return out.toString();
        long now = System.currentTimeMillis() + fromDays * 86400000L;
        long until = System.currentTimeMillis() + toDays * 86400000L;
        long own = findCalendar(ctx);
        Uri.Builder b = CalendarContract.Instances.CONTENT_URI.buildUpon();
        ContentUris.appendId(b, now);
        ContentUris.appendId(b, until);
        String[] proj = {CalendarContract.Instances.EVENT_ID, CalendarContract.Instances.TITLE,
                CalendarContract.Instances.BEGIN, CalendarContract.Instances.END,
                CalendarContract.Instances.ALL_DAY, CalendarContract.Instances.CALENDAR_ID,
                CalendarContract.Instances.CALENDAR_DISPLAY_NAME,
                CalendarContract.Instances.EVENT_LOCATION, CalendarContract.Instances.DESCRIPTION};
        try (Cursor c = ctx.getContentResolver().query(b.build(), proj, null, null,
                CalendarContract.Instances.BEGIN + " ASC")) {
            if (c != null) {
                while (c.moveToNext() && out.length() < cap) {
                    if (own > 0 && c.getLong(5) == own) continue;
                    JSONObject o = new JSONObject();
                    o.put("id", c.getLong(0));
                    o.put("title", c.isNull(1) ? "" : c.getString(1));
                    o.put("start", c.getLong(2));
                    o.put("end", c.getLong(3));
                    o.put("allDay", c.getInt(4) == 1);
                    o.put("calendar", c.isNull(6) ? "" : c.getString(6));
                    o.put("location", c.isNull(7) ? "" : c.getString(7));
                    String desc = c.isNull(8) ? "" : c.getString(8);
                    o.put("notes", desc.startsWith(MARK) ? "" : desc);
                    out.put(o);
                }
            }
        } catch (Exception ignored) {}
        return out.toString();
    }
}
