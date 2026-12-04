package ir.valedyar.app;

import android.app.AppOpsManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.location.Location;
import android.location.LocationManager;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Process;

import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;

public final class DeviceReport {

    private DeviceReport() {
    }

    public static int battery(Context context) {
        try {
            Intent intent = context.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (intent == null) return -1;
            int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
            if (level < 0 || scale <= 0) return -1;
            return Math.round(level * 100f / scale);
        } catch (Exception e) {
            return -1;
        }
    }

    public static String model() {
        String manufacturer = Build.MANUFACTURER == null ? "" : Build.MANUFACTURER;
        String model = Build.MODEL == null ? "" : Build.MODEL;
        if (model.toLowerCase().startsWith(manufacturer.toLowerCase())) return model;
        return (manufacturer + " " + model).trim();
    }

    public static boolean hasUsageAccess(Context context) {
        try {
            AppOpsManager manager = (AppOpsManager) context.getSystemService(Context.APP_OPS_SERVICE);
            if (manager == null) return false;
            int mode;
            if (Build.VERSION.SDK_INT >= 29) {
                mode = manager.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.getPackageName());
            } else {
                mode = manager.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.getPackageName());
            }
            return mode == AppOpsManager.MODE_ALLOWED;
        } catch (Exception e) {
            return false;
        }
    }

    public static int screenMinutes(Context context) {
        try {
            android.app.usage.UsageStatsManager manager =
                    (android.app.usage.UsageStatsManager) context.getSystemService(Context.USAGE_STATS_SERVICE);
            if (manager == null || !hasUsageAccess(context)) return 0;
            Calendar start = Calendar.getInstance();
            start.set(Calendar.HOUR_OF_DAY, 0);
            start.set(Calendar.MINUTE, 0);
            start.set(Calendar.SECOND, 0);
            start.set(Calendar.MILLISECOND, 0);
            long now = System.currentTimeMillis();
            java.util.List<android.app.usage.UsageStats> stats =
                    manager.queryUsageStats(android.app.usage.UsageStatsManager.INTERVAL_DAILY, start.getTimeInMillis(), now);
            if (stats == null) return 0;
            long total = 0;
            for (android.app.usage.UsageStats stat : stats) {
                total += Math.max(0, stat.getTotalTimeInForeground());
            }
            long minutes = total / 60000L;
            long maxMinutes = Math.max(1, (now - start.getTimeInMillis()) / 60000L);
            if (minutes > maxMinutes) minutes = maxMinutes;
            return (int) Math.min(minutes, 24 * 60);
        } catch (Exception e) {
            return 0;
        }
    }

    public static double[] location(Context context) {
        try {
            LocationManager manager = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
            if (manager == null) return null;
            Location best = null;
            for (String provider : manager.getProviders(true)) {
                Location location = manager.getLastKnownLocation(provider);
                if (location == null) continue;
                if (best == null || location.getTime() > best.getTime()) best = location;
            }
            if (best == null) return null;
            return new double[]{best.getLatitude(), best.getLongitude()};
        } catch (SecurityException e) {
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    public static Map<String, Object> status(Context context, boolean locked, boolean withLocation) {
        Map<String, Object> status = new HashMap<>();
        status.put("online", true);
        status.put("battery", battery(context));
        status.put("model", model());
        status.put("lastSeen", System.currentTimeMillis());
        status.put("updatedAt", System.currentTimeMillis());
        status.put("screenMinutes", screenMinutes(context));
        status.put("locked", locked);
        if (withLocation) {
            double[] point = location(context);
            if (point != null) {
                status.put("lat", point[0]);
                status.put("lng", point[1]);
                status.put("locationAt", System.currentTimeMillis());
            }
        }
        return status;
    }
}
