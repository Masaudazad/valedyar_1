package ir.valedyar.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class LockActivity extends Activity {

    private String reason = "این دستگاه توسط والد قفل شده است";

    public static void show(Context context, String reason) {
        Intent intent = new Intent(context, LockActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        intent.putExtra("reason", reason);
        try {
            context.startActivity(intent);
        } catch (Exception ignored) {
            try {
                Notifications.showLock(context, reason);
            } catch (Exception ignored2) {
            }
        }
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        } else {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                    | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        reason = getIntent().getStringExtra("reason");
        if (reason == null || reason.trim().isEmpty())
            reason = "این دستگاه توسط والد قفل شده است";

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(dp(24), dp(40), dp(24), dp(40));
        GradientDrawable background = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR, new int[]{0xFF0B1220, 0xFF1E293B});
        root.setBackground(background);

        TextView lock = new TextView(this);
        lock.setText("قفل");
        lock.setTextSize(64);
        lock.setTextColor(Color.WHITE);
        lock.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        lock.setGravity(Gravity.CENTER);
        root.addView(lock);

        TextView title = new TextView(this);
        title.setText("دستگاه در حال حاضر قفل است");
        title.setTextSize(22);
        title.setTextColor(Color.WHITE);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, dp(10), 0, dp(6));
        root.addView(title);

        TextView reasonView = new TextView(this);
        reasonView.setText(reason);
        reasonView.setTextSize(16);
        reasonView.setTextColor(0xFFFCA5A5);
        reasonView.setGravity(Gravity.CENTER);
        reasonView.setPadding(0, dp(6), 0, dp(20));
        root.addView(reasonView);

        TextView when = new TextView(this);
        when.setText("زمان: " + new SimpleDateFormat("HH:mm", Locale.US).format(new Date()));
        when.setTextSize(13);
        when.setTextColor(0xFF94A3B8);
        when.setGravity(Gravity.CENTER);
        when.setPadding(0, 0, 0, dp(26));
        root.addView(when);

        Button request = new Button(this);
        request.setText("درخواست رفع قفل از والد");
        request.setAllCaps(false);
        request.setTextColor(Color.WHITE);
        GradientDrawable requestBg = new GradientDrawable();
        requestBg.setColor(0xFF2563EB);
        requestBg.setCornerRadius(dp(14));
        request.setBackground(requestBg);
        request.setPadding(dp(16), dp(10), dp(16), dp(10));
        request.setOnClickListener(view -> requestUnlock());
        LinearLayout.LayoutParams requestParams = new LinearLayout.LayoutParams(-1, -2);
        requestParams.setMargins(0, dp(6), 0, dp(6));
        root.addView(request, requestParams);

        Button close = new Button(this);
        close.setText("بستن صفحه قفل");
        close.setAllCaps(false);
        close.setTextColor(0xFFCBD5E1);
        GradientDrawable closeBg = new GradientDrawable();
        closeBg.setColor(0xFF334155);
        closeBg.setCornerRadius(dp(14));
        close.setBackground(closeBg);
        close.setPadding(dp(16), dp(10), dp(16), dp(10));
        close.setOnClickListener(view -> finish());
        LinearLayout.LayoutParams closeParams = new LinearLayout.LayoutParams(-1, -2);
        closeParams.setMargins(0, dp(6), 0, dp(6));
        root.addView(close, closeParams);

        TextView hint = new TextView(this);
        hint.setText("این صفحه بخشی از سامانه کنترل والدین والدیار است.");
        hint.setTextSize(11);
        hint.setTextColor(0xFF64748B);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(0, dp(22), 0, 0);
        root.addView(hint);

        setContentView(root);
    }

    private void requestUnlock() {
        try {
            FirebaseDb.init(this);
            FirebaseAuth auth = FirebaseDb.auth();
            if (auth.getCurrentUser() != null) {
                String uid = auth.getCurrentUser().getUid();
                Map<String, Object> event = new HashMap<>();
                event.put("type", "unlock");
                event.put("text", "فرزند درخواست رفع قفل دارد");
                event.put("time", System.currentTimeMillis());
                FirebaseDb.root()
                        .child("devices").child(uid).child("events").push().setValue(event)
                        .addOnSuccessListener(unused ->
                                Toast.makeText(this, "درخواست برای والد ارسال شد", Toast.LENGTH_SHORT).show())
                        .addOnFailureListener(e ->
                                Toast.makeText(this, "ارسال درخواست ناموفق بود: " + FirebaseDb.friendly(e), Toast.LENGTH_LONG).show());
            } else {
                Toast.makeText(this, "هنوز به سرویس متصل نشده‌اید", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Toast.makeText(this, "خطا: " + e.getLocalizedMessage(), Toast.LENGTH_SHORT).show();
        }
        finish();
    }

    @Override
    public void onBackPressed() {
        Toast.makeText(this, "برای بستن صفحه از دکمه پایین استفاده کنید", Toast.LENGTH_SHORT).show();
    }
}
