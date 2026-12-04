package ir.valedyar.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            SharedPreferences prefs = context.getSharedPreferences("valedyar", Context.MODE_PRIVATE);
            if (prefs.getBoolean("paired", false)) ChildService.start(context);
        } catch (Exception ignored) {
        }
    }
}
