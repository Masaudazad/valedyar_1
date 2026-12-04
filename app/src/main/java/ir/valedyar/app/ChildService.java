package ir.valedyar.app;

import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.ValueEventListener;

import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;

public class ChildService extends Service {

    private static final long TICK_MS = 60_000L;
    private static final long LOCK_PROMPT_GAP_MS = 3 * 60_000L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable ticker;
    private SharedPreferences prefs;
    private DatabaseReference db;
    private String uid;
    private ValueEventListener commandsListener;

    public static void start(Context context) {
        Intent intent = new Intent(context, ChildService.class);
        try {
            if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(intent);
            else context.startService(intent);
        } catch (Exception ignored) {
        }
    }

    public static void stop(Context context) {
        try {
            context.stopService(new Intent(context, ChildService.class));
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        prefs = getSharedPreferences("valedyar", MODE_PRIVATE);
        Notifications.ensureChannels(this);
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(Notifications.ID_SERVICE,
                        Notifications.serviceNotification(this),
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
            } else {
                startForeground(Notifications.ID_SERVICE, Notifications.serviceNotification(this));
            }
        } catch (Exception ignored) {
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        ensureAuth();
        scheduleTicker();
        return START_STICKY;
    }

    private void ensureAuth() {
        try {
            FirebaseDb.init(this);
            FirebaseAuth auth = FirebaseDb.auth();
            if (auth.getCurrentUser() != null) attach(auth.getCurrentUser().getUid());
            else auth.signInAnonymously().addOnCompleteListener(task -> {
                if (task.isSuccessful() && auth.getCurrentUser() != null)
                    attach(auth.getCurrentUser().getUid());
            });
        } catch (Exception ignored) {
        }
    }

    private void attach(String userUid) {
        uid = userUid;
        if (db == null) db = FirebaseDb.root();
        listenCommands();
        sendStatus();
    }

    private void listenCommands() {
        if (uid == null) return;
        if (commandsListener != null)
            db.child("devices").child(uid).child("commands").removeEventListener(commandsListener);
        commandsListener = new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                int dailyLimit = (int) longValue(snapshot, "dailyLimit", prefs.getInt("dailyLimit", 0));
                String start = stringValue(snapshot, "bedtimeStart", prefs.getString("bedtimeStart", ""));
                String end = stringValue(snapshot, "bedtimeEnd", prefs.getString("bedtimeEnd", ""));
                String blocked = stringValue(snapshot, "blockedApps", prefs.getString("blockedApps", ""));
                boolean locked = boolValue(snapshot, "lock", prefs.getBoolean("lock", false));
                long lockAt = longValue(snapshot, "lockChangedAt", 0);
                long messageAt = longValue(snapshot, "messageAt", 0);
                String message = stringValue(snapshot, "message", "");
                long locationAt = longValue(snapshot, "requestLocationAt", 0);

                prefs.edit()
                        .putInt("dailyLimit", dailyLimit)
                        .putString("bedtimeStart", start)
                        .putString("bedtimeEnd", end)
                        .putString("blockedApps", blocked)
                        .putBoolean("lock", locked)
                        .apply();

                if (messageAt > prefs.getLong("messageAtSeen", 0) && !message.isEmpty()) {
                    prefs.edit().putLong("messageAtSeen", messageAt)
                            .putString("lastParentMessage", message).apply();
                    Notifications.showAlert(ChildService.this, "پیام والد", message);
                }

                if (lockAt > prefs.getLong("lockPromptSeen", 0)) {
                    prefs.edit().putLong("lockPromptSeen", lockAt).apply();
                    String reason = stringValue(snapshot, "lockReason", "قفل از طرف والد");
                    if (locked) {
                        LockActivity.show(ChildService.this, reason);
                        Notifications.showLock(ChildService.this, reason);
                    } else {
                        Notifications.clearLock(ChildService.this);
                    }
                }

                if (locationAt > prefs.getLong("locationRequestSeen", 0)) {
                    prefs.edit().putLong("locationRequestSeen", locationAt).apply();
                    sendStatus();
                }
                sendStatus();
            }

            @Override
            public void onCancelled(DatabaseError error) {
                notifyDbProblem(error == null ? null : error.toException());
            }
        };
        db.child("devices").child(uid).child("commands").addValueEventListener(commandsListener);
    }

    private void notifyDbProblem(Exception error) {
        long now = System.currentTimeMillis();
        if (now - prefs.getLong("lastDbAlertAt", 0) < 10 * 60_000L) return;
        prefs.edit().putLong("lastDbAlertAt", now).apply();
        String text = FirebaseDb.isPermissionError(error)
                ? "قوانین Realtime Database منتشر نشده است. از والد بخواهید database.rules.json را Publish کند."
                : FirebaseDb.friendly(error);
        Notifications.showAlert(ChildService.this, "خطای دیتابیس", text);
    }

    private long longValue(DataSnapshot snapshot, String key, long fallback) {
        if (snapshot == null || !snapshot.hasChild(key)) return fallback;
        try {
            Long value = snapshot.child(key).getValue(Long.class);
            if (value != null) return value;
            Integer intValue = snapshot.child(key).getValue(Integer.class);
            if (intValue != null) return intValue;
        } catch (Exception ignored) {
        }
        return fallback;
    }

    private String stringValue(DataSnapshot snapshot, String key, String fallback) {
        if (snapshot == null || !snapshot.hasChild(key)) return fallback;
        try {
            String value = snapshot.child(key).getValue(String.class);
            if (value != null) return value;
        } catch (Exception ignored) {
        }
        return fallback;
    }

    private boolean boolValue(DataSnapshot snapshot, String key, boolean fallback) {
        if (snapshot == null || !snapshot.hasChild(key)) return fallback;
        try {
            Boolean value = snapshot.child(key).getValue(Boolean.class);
            if (value != null) return value;
        } catch (Exception ignored) {
        }
        return fallback;
    }

    private void sendStatus() {
        if (uid == null || db == null) return;
        Map<String, Object> status = DeviceReport.status(this,
                prefs.getBoolean("lock", false), true);
        db.child("devices").child(uid).child("status").updateChildren(status)
                .addOnFailureListener(this::notifyDbProblem);
    }

    private void scheduleTicker() {
        if (ticker != null) handler.removeCallbacks(ticker);
        ticker = () -> {
            sendStatus();
            checkSchedule();
            handler.postDelayed(ticker, TICK_MS);
        };
        handler.postDelayed(ticker, TICK_MS);
    }

    private void checkSchedule() {
        if (prefs.getBoolean("lock", false)) {
            promptLock("قفل از طرف والد");
            return;
        }
        if (insideBedtime()) {
            promptLock("حالت خواب یا مطالعه فعال است");
            return;
        }
        int limit = prefs.getInt("dailyLimit", 0);
        if (limit > 0 && DeviceReport.screenMinutes(this) >= limit) {
            promptLock("محدودیت استفاده روزانه به پایان رسیده است");
        }
    }

    private boolean insideBedtime() {
        String start = prefs.getString("bedtimeStart", "");
        String end = prefs.getString("bedtimeEnd", "");
        if (!start.matches("^([01]?\\d|2[0-3]):[0-5]\\d$")
                || !end.matches("^([01]?\\d|2[0-3]):[0-5]\\d$")) return false;
        int now = Calendar.getInstance().get(Calendar.HOUR_OF_DAY) * 60
                + Calendar.getInstance().get(Calendar.MINUTE);
        int from = toMinutes(start);
        int to = toMinutes(end);
        if (from == to) return false;
        if (from < to) return now >= from && now < to;
        return now >= from || now < to;
    }

    private int toMinutes(String value) {
        String[] parts = value.split(":");
        return Integer.parseInt(parts[0]) * 60 + Integer.parseInt(parts[1]);
    }

    private void promptLock(String reason) {
        long now = System.currentTimeMillis();
        if (now - prefs.getLong("lastLockPrompt", 0) < LOCK_PROMPT_GAP_MS) return;
        prefs.edit().putLong("lastLockPrompt", now).apply();
        LockActivity.show(this, reason);
        Notifications.showLock(this, reason);
    }

    @Override
    public void onDestroy() {
        if (ticker != null) handler.removeCallbacks(ticker);
        if (db != null && uid != null && commandsListener != null)
            db.child("devices").child(uid).child("commands").removeEventListener(commandsListener);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
