package ir.valedyar.app;

import android.accessibilityservice.AccessibilityService;
import android.content.SharedPreferences;
import android.view.accessibility.AccessibilityEvent;

public class AppControlService extends AccessibilityService {

    private SharedPreferences prefs;

    @Override
    public void onServiceConnected() {
        super.onServiceConnected();
        prefs = getSharedPreferences("valedyar", MODE_PRIVATE);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null || event.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return;
        if (event.getPackageName() == null) return;
        if (prefs == null) prefs = getSharedPreferences("valedyar", MODE_PRIVATE);

        String packageName = event.getPackageName().toString();
        if (packageName.equals(getPackageName())) return;

        String blocked = prefs.getString("blockedApps", "");
        if (blocked.trim().isEmpty()) return;
        for (String item : blocked.split(",")) {
            if (item.trim().equalsIgnoreCase(packageName)) {
                performGlobalAction(GLOBAL_ACTION_HOME);
                return;
            }
        }
    }

    @Override
    public void onInterrupt() {
    }
}
