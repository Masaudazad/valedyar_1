package ir.valedyar.app;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.text.method.DigitsKeyListener;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.ValueEventListener;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends Activity {

    private static final int BG = 0xFFF4F7FC;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int INK = 0xFF0F172A;
    private static final int MUTED = 0xFF64748B;
    private static final int STROKE = 0xFFE2E8F0;
    private static final int PRIMARY = 0xFF1D4ED8;
    private static final int ACCENT = 0xFF0E7490;
    private static final int SUCCESS = 0xFF059669;
    private static final int DANGER = 0xFFDC2626;
    private static final int WARN = 0xFFB45309;
    private static final int SOFT = 0xFFEFF5FF;

    private final SecureRandom random = new SecureRandom();
    private boolean isChild;
    private SharedPreferences prefs;
    private LinearLayout root;
    private FirebaseAuth auth;
    private DatabaseReference db;
    private String uid;
    private String pairedChildUid;
    private String parentUid;

    private TextView codeLabel;
    private TextView statusLabel;
    private LinearLayout childBox;
    private LinearLayout alertsBox;
    private DataSnapshot lastStatus;
    private DataSnapshot lastCommands;
    private ValueEventListener requestsListener;
    private ValueEventListener statusListener;
    private ValueEventListener commandsListener;
    private ValueEventListener eventsListener;
    private boolean approvalShowing;
    private LinearLayout dbBanner;
    private boolean dbHelpShown;
    private boolean dbFixPending;
    private boolean authInProgress;
    private boolean authErrorShown;
    private int codePublishToken;

    private EditText codeInput;
    private TextView childStatus;
    private LinearLayout childPanel;
    private ValueEventListener childRequestListener;
    private ValueEventListener childCommandsListener;

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private TextView text(String value, float size, boolean bold, int color) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        view.setPadding(0, dp(4), 0, dp(4));
        view.setLineSpacing(dp(2), 1f);
        return view;
    }

    private LinearLayout newCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        GradientDrawable background = new GradientDrawable();
        background.setColor(WHITE);
        background.setCornerRadius(dp(16));
        background.setStroke(dp(1), STROKE);
        card.setBackground(background);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.setMargins(0, dp(8), 0, dp(8));
        card.setLayoutParams(params);
        return card;
    }

    private Button button(String label, int color) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextSize(14);
        button.setTextColor(Color.WHITE);
        GradientDrawable background = new GradientDrawable();
        background.setColor(color);
        background.setCornerRadius(dp(12));
        button.setBackground(background);
        button.setPadding(dp(12), dp(6), dp(12), dp(6));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.setMargins(0, dp(6), 0, dp(6));
        button.setLayoutParams(params);
        return button;
    }

    private LinearLayout header(String title, String subtitle) {
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(dp(20), dp(28), dp(20), dp(24));
        GradientDrawable background = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR, new int[]{0xFF0B2447, 0xFF0E7490});
        background.setCornerRadius(dp(24));
        header.setBackground(background);
        TextView titleView = text(title, 28, true, WHITE);
        titleView.setGravity(Gravity.CENTER);
        TextView subtitleView = text(subtitle, 14, false, 0xFFDDEEF7);
        subtitleView.setGravity(Gravity.CENTER);
        header.addView(titleView);
        header.addView(subtitleView);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.setMargins(0, 0, 0, dp(8));
        header.setLayoutParams(params);
        return header;
    }

    private void sectionTitle(String label) {
        TextView view = text(label, 17, true, INK);
        view.setPadding(0, dp(18), 0, dp(2));
        root.addView(view);
    }

    private void row(LinearLayout card, String key, String value) {
        LinearLayout line = new LinearLayout(this);
        line.setOrientation(LinearLayout.HORIZONTAL);
        line.setPadding(0, dp(5), 0, dp(5));
        TextView keyView = text(key, 13, false, MUTED);
        TextView valueView = text(value, 13, true, INK);
        valueView.setGravity(Gravity.END);
        LinearLayout.LayoutParams keyParams = new LinearLayout.LayoutParams(0, -2, 1f);
        LinearLayout.LayoutParams valueParams = new LinearLayout.LayoutParams(0, -2, 1.3f);
        line.addView(keyView, keyParams);
        line.addView(valueView, valueParams);
        card.addView(line);
    }

    private void footer() {
        TextView footer = text("والدیار • کنترل والدین هوشمند • نسخه ۲.۷", 11, false, MUTED);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, dp(22), 0, dp(30));
        root.addView(footer);
    }

    private String formatTime(long millis) {
        if (millis <= 0) return "بدون گزارش";
        return new SimpleDateFormat("HH:mm", Locale.US).format(new Date(millis));
    }

    private String maskUid(String value) {
        if (value == null || value.length() < 8) return "نامشخص";
        return value.substring(0, 4) + "…" + value.substring(value.length() - 4);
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

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        isChild = "child".equals(BuildConfig.ROLE);
        prefs = getSharedPreferences("valedyar", MODE_PRIVATE);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setPadding(dp(14), dp(14), dp(14), dp(10));
        scroll.addView(root);
        setContentView(scroll);

        if (isChild) {
            if (prefs.getBoolean("paired", false)) showChildDashboard();
            else showPairScreen();
        } else {
            buildParentUi();
        }

        startFirebase();
    }

    private void startFirebase() {
        if (authInProgress) return;
        authInProgress = true;
        try {
            FirebaseDb.init(this);
            auth = FirebaseDb.auth();
            db = FirebaseDb.root();
            if (auth.getCurrentUser() != null) {
                authInProgress = false;
                authErrorShown = false;
                onAuthenticated();
            } else {
                auth.signInAnonymously().addOnCompleteListener(task -> {
                    authInProgress = false;
                    if (task.isSuccessful()) {
                        authErrorShown = false;
                        onAuthenticated();
                    } else {
                        Exception error = task.getException();
                        showAuthError(error == null ? "خطای نامشخص" : FirebaseDb.friendly(error));
                    }
                });
            }
        } catch (Exception e) {
            authInProgress = false;
            showAuthError(e.getLocalizedMessage() == null ? "خطای نامشخص" : e.getLocalizedMessage());
        }
    }

    private void setStatus(String value, int color) {
        if (statusLabel != null) {
            statusLabel.setText(value);
            statusLabel.setTextColor(color);
        }
    }

    private String appSha1() {
        try {
            PackageInfo info = getPackageManager().getPackageInfo(
                    getPackageName(), PackageManager.GET_SIGNATURES);
            Signature[] signatures = info.signatures;
            if (signatures == null || signatures.length == 0) return "نامشخص";
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            byte[] hash = digest.digest(signatures[0].toByteArray());
            StringBuilder builder = new StringBuilder();
            for (byte b : hash) builder.append(String.format(Locale.US, "%02X", b));
            return builder.toString();
        } catch (Exception e) {
            return "نامشخص";
        }
    }

    private void showAuthError(String message) {
        setStatus("وضعیت: اتصال به Firebase برقرار نشد", DANGER);
        if (isChild) {
            if (!authErrorShown) {
                authErrorShown = true;
                toast("اتصال به Firebase برقرار نشد: " + message);
            }
            return;
        }
        if (authErrorShown || isFinishing()) return;
        authErrorShown = true;
        new AlertDialog.Builder(this)
                .setTitle("ورود به Firebase ناموفق بود")
                .setMessage("کد جفت‌سازی بدون اتصال به Firebase ساخته نمی‌شود.\n\n"
                        + "خطا: " + message + "\n\n"
                        + "۱) اینترنت یا VPN را بررسی کنید.\n"
                        + "۲) در Firebase Console → Authentication روش Anonymous را فعال نگه دارید.\n"
                        + "۳) قوانین Realtime Database را Publish کنید.\n\n"
                        + "SHA-1 این نصب: " + appSha1())
                .setPositiveButton("تلاش دوباره", (dialog, which) -> {
                    authErrorShown = false;
                    startFirebase();
                })
                .setNegativeButton("بستن", null)
                .show();
    }

    private void onAuthenticated() {
        uid = auth.getCurrentUser() == null ? null : auth.getCurrentUser().getUid();
        if (uid == null) return;
        if (isChild) {
            if (prefs.getBoolean("paired", false)) {
                startChildSync();
            } else {
                parentUid = prefs.getString("parentUid", null);
                if (parentUid != null) {
                    if (childStatus != null) childStatus.setText("در انتظار تأیید والد…");
                    listenChildRequest();
                }
            }
        } else {
            authErrorShown = false;
            setStatus("وضعیت: متصل به سرویس والدین", SUCCESS);
            String saved = prefs.getString("childUid", null);
            if (saved != null) attachChild(saved);
            listenRequests();
            publishNewCode();
        }
    }

    private String newCode() {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < 10; i++) builder.append(random.nextInt(10));
        return builder.toString();
    }

    private void publishNewCode() {
        final String code = newCode();
        if (codeLabel != null) {
            codeLabel.setText(code);
            codeLabel.setTextColor(PRIMARY);
        }
        setStatus("وضعیت: در حال ثبت کد در سرور…", WARN);
        if (uid == null || db == null) {
            startFirebase();
            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                if (uid == null && !authErrorShown) {
                    showCodePublishError(code,
                            "ورود به Firebase کامل نشد. اینترنت/VPN را بررسی کنید و دوباره تلاش کنید.");
                }
            }, 12000);
            return;
        }
        writePairCode(code);
    }

    private void writePairCode(final String code) {
        if (uid == null || db == null) {
            showCodePublishError(code, "اتصال به Firebase برقرار نیست");
            return;
        }
        final int token = ++codePublishToken;
        long expiresAt = System.currentTimeMillis() + 10 * 60 * 1000L;
        Map<String, Object> value = new HashMap<>();
        value.put("parentUid", uid);
        value.put("expiresAt", expiresAt);
        final com.google.android.gms.tasks.Task<Void> task =
                db.child("pairCodes").child(code).setValue(value);
        task.addOnCompleteListener(done -> {
            if (token != codePublishToken) return;
            if (done.isSuccessful()) {
                if (codeLabel != null) {
                    codeLabel.setText(code);
                    codeLabel.setTextColor(PRIMARY);
                }
                setStatus("وضعیت: کد فعال است؛ منتظر درخواست فرزند", WARN);
                hideDbBanner();
            } else {
                Exception error = done.getException();
                if (FirebaseDb.isPermissionError(error)) {
                    showDbPermissionHelp();
                    setStatus("وضعیت: ثبت کد رد شد (قوانین دیتابیس)", DANGER);
                } else {
                    showCodePublishError(code, friendlyDbError(error));
                }
            }
        });
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            if (token == codePublishToken && !task.isComplete()) {
                showCodePublishError(code,
                        "پاسخی از Firebase دریافت نشد. اتصال اینترنت/VPN را بررسی کنید.");
            }
        }, 15000);
    }

    private void showCodePublishError(String code, String reason) {
        if (codeLabel != null) {
            codeLabel.setText(code);
            codeLabel.setTextColor(DANGER);
        }
        setStatus("وضعیت: کد ساخته شد ولی در سرور ثبت نشد", DANGER);
        toast("ثبت کد ناموفق بود: " + reason);
        if (isChild || isFinishing()) return;
        new AlertDialog.Builder(this)
                .setTitle("کد ساخته شد ولی ثبت نشد")
                .setMessage("کد «" + code + "» روی صفحه ساخته شد، اما ارسال آن به Firebase انجام نشد.\n\n"
                        + "علت: " + reason + "\n\n"
                        + "۱) اینترنت/VPN را بررسی کنید.\n"
                        + "۲) قوانین Realtime Database را Publish کنید.\n"
                        + "۳) مطمئن شوید Authentication → Anonymous فعال است.\n\n"
                        + "SHA-1 این نصب: " + appSha1())
                .setPositiveButton("تلاش دوباره", (dialog, which) -> publishNewCode())
                .setNegativeButton("بستن", null)
                .show();
    }

    private void listenRequests() {
        if (uid == null) return;
        if (requestsListener != null) db.child("pairRequests").child(uid).removeEventListener(requestsListener);
        requestsListener = new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                for (DataSnapshot child : snapshot.getChildren()) {
                    String status = stringValue(child, "status", "");
                    String childUid = child.getKey();
                    if (childUid == null) continue;
                    if ("pending".equals(status)) {
                        showApproval(childUid, stringValue(child, "code", ""));
                        break;
                    }
                }
            }

            @Override
            public void onCancelled(DatabaseError error) {
                handleDbError(error == null ? null : error.toException(), "دریافت درخواست‌ها ناموفق بود");
            }
        };
        db.child("pairRequests").child(uid).addValueEventListener(requestsListener);
    }

    private void showApproval(String childUid, String code) {
        if (approvalShowing || isFinishing()) return;
        approvalShowing = true;
        new AlertDialog.Builder(this)
                .setTitle("درخواست جفت‌سازی")
                .setMessage("دستگاه " + maskUid(childUid) + " با کد " + code
                        + " درخواست اتصال داده است. آیا این دستگاه را می‌شناسید و اتصال را تأیید می‌کنید؟")
                .setPositiveButton("تأیید اتصال", (dialog, which) -> approveChild(childUid))
                .setNegativeButton("رد درخواست", (dialog, which) -> db.child("pairRequests").child(uid)
                        .child(childUid).child("status").setValue("rejected"))
                .setCancelable(false)
                .show()
                .setOnDismissListener(dialog -> approvalShowing = false);
    }

    private void approveChild(String childUid) {
        Map<String, Object> update = new HashMap<>();
        update.put("status", "approved");
        update.put("approvedAt", System.currentTimeMillis());
        db.child("pairRequests").child(uid).child(childUid).updateChildren(update)
                .addOnFailureListener(e -> handleDbError(e, "تأیید درخواست ناموفق بود"));
        attachChild(childUid);
    }

    private void attachChild(String childUid) {
        pairedChildUid = childUid;
        prefs.edit().putString("childUid", childUid).apply();

        if (statusLabel != null) {
            statusLabel.setText("وضعیت: در حال اتصال به دستگاه فرزند…");
            statusLabel.setTextColor(WARN);
        }
        renderChildPanel();

        Map<String, Object> link = new HashMap<>();
        link.put("parentUid", uid);
        link.put("childUid", childUid);
        link.put("createdAt", System.currentTimeMillis());
        db.child("links").child(childUid).updateChildren(link)
                .addOnSuccessListener(unused -> {
                    dbFixPending = false;
                    hideDbBanner();
                    setupChildListeners(childUid);
                })
                .addOnFailureListener(e -> {
                    if (FirebaseDb.isPermissionError(e)) {
                        dbFixPending = true;
                        if (statusLabel != null) {
                            statusLabel.setText("وضعیت: عدم دسترسی به دیتابیس؛ قوانین را Publish کنید");
                            statusLabel.setTextColor(DANGER);
                        }
                        showDbPermissionHelp();
                    } else {
                        toast("ثبت اتصال ناموفق بود: " + friendlyDbError(e));
                    }
                    setupChildListeners(childUid);
                });
    }

    private String friendlyDbError(Exception e) {
        return FirebaseDb.friendly(e);
    }

    private void handleDbError(Exception error, String label) {
        if (FirebaseDb.isPermissionError(error)) {
            showDbPermissionHelp();
        } else {
            toast(label + ": " + friendlyDbError(error));
        }
    }

    private void showDbPermissionHelp() {
        dbFixPending = true;
        if (isChild) {
            if (!dbHelpShown) {
                dbHelpShown = true;
                toast("قوانین دیتابیس منتشر نشده؛ از والد بخواهید Rules را Publish کند");
            }
            return;
        }
        if (dbBanner != null) {
            dbBanner.setVisibility(View.VISIBLE);
            LinearLayout box = (LinearLayout) dbBanner.getChildAt(0);
            TextView title = box == null ? null : (TextView) box.getChildAt(0);
            if (title != null) {
                title.setText("اتصال دیتابیس برقرار نشد");
            }
        }
        if (dbHelpShown || isFinishing()) return;
        dbHelpShown = true;
        new AlertDialog.Builder(this)
                .setTitle("قوانین دیتابیس منتشر نشده است")
                .setMessage("اتصال به کد جفت‌سازی و درخواست‌ها برقرار است، اما دسترسی به مسیرهای "
                        + "links و devices رد می‌شود. این یعنی نسخهٔ منتشرشدهٔ Rules قدیمی است.\n\n"
                        + FirebaseDb.rulesHint())
                .setPositiveButton("باز کردن Firebase Console",
                        (dialog, which) -> FirebaseDb.openConsoleRules(this))
                .setNegativeButton("بستن", null)
                .show();
    }

    private void hideDbBanner() {
        dbFixPending = false;
        if (dbBanner != null) dbBanner.setVisibility(View.GONE);
    }

    private void retryDbSetup() {
        if (isChild) {
            hideDbBanner();
            if (uid != null && db != null) {
                sendChildStatus(true);
                if (parentUid != null) listenChildRequest();
            }
            return;
        }
        dbHelpShown = false;
        hideDbBanner();
        if (auth == null || db == null) {
            startFirebase();
            return;
        }
        if (pairedChildUid != null) {
            attachChild(pairedChildUid);
        } else {
            publishNewCode();
        }
    }

    private void setupChildListeners(String childUid) {
        if (db == null) return;
        if (statusListener != null)
            db.child("devices").child(childUid).child("status").removeEventListener(statusListener);
        if (commandsListener != null)
            db.child("devices").child(childUid).child("commands").removeEventListener(commandsListener);
        if (eventsListener != null)
            db.child("devices").child(childUid).child("events").removeEventListener(eventsListener);

        statusListener = new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                lastStatus = snapshot;
                if (snapshot != null && snapshot.exists()) {
                    if (statusLabel != null) {
                        statusLabel.setText("وضعیت: دستگاه فرزند متصل شد");
                        statusLabel.setTextColor(SUCCESS);
                    }
                    dbFixPending = false;
                    hideDbBanner();
                }
                renderChildPanel();
            }

            @Override
            public void onCancelled(DatabaseError error) {
                handleDbError(error == null ? null : error.toException(), "خطای خواندن وضعیت");
            }
        };
        commandsListener = new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                lastCommands = snapshot;
                renderChildPanel();
            }

            @Override
            public void onCancelled(DatabaseError error) {
                handleDbError(error == null ? null : error.toException(), "خطای خواندن دستورات");
            }
        };
        eventsListener = new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                renderAlerts(snapshot);
            }

            @Override
            public void onCancelled(DatabaseError error) {
                handleDbError(error == null ? null : error.toException(), "خطای خواندن هشدارها");
            }
        };

        db.child("devices").child(childUid).child("status").addValueEventListener(statusListener);
        db.child("devices").child(childUid).child("commands").addValueEventListener(commandsListener);
        db.child("devices").child(childUid).child("events")
                .orderByKey().limitToLast(8).addValueEventListener(eventsListener);

        renderChildPanel();
    }

    private void renderChildPanel() {
        if (childBox == null) return;
        childBox.removeAllViews();
        if (pairedChildUid == null) {
            LinearLayout placeholder = newCard();
            placeholder.addView(text("هنوز دستگاهی متصل نیست", 15, true, INK));
            placeholder.addView(text("کد بالا را در نسخه فرزند وارد کنید تا اتصال برقرار شود.", 13, false, MUTED));
            childBox.addView(placeholder);
            return;
        }

        LinearLayout card = newCard();
        card.addView(text("دستگاه فرزند", 16, true, INK));

        long lastSeen = longValue(lastStatus, "lastSeen", 0);
        boolean online = lastSeen > 0 && System.currentTimeMillis() - lastSeen < 2 * 60 * 1000L;
        int battery = (int) longValue(lastStatus, "battery", -1);
        int screen = (int) longValue(lastStatus, "screenMinutes", 0);
        String model = stringValue(lastStatus, "model", "نامشخص");
        boolean locked = boolValue(lastCommands, "lock", false);
        int dailyLimit = (int) longValue(lastCommands, "dailyLimit", 0);
        String bedtimeStart = stringValue(lastCommands, "bedtimeStart", "");
        String bedtimeEnd = stringValue(lastCommands, "bedtimeEnd", "");
        String blocked = stringValue(lastCommands, "blockedApps", "");

        row(card, "شناسه", maskUid(pairedChildUid));
        row(card, "وضعیت اتصال", online ? "آنلاین" : "آفلاین");
        row(card, "مدل دستگاه", model);
        row(card, "شارژ باتری", battery >= 0 ? battery + "%" : "نامشخص");
        row(card, "استفاده امروز", screen + " دقیقه");
        row(card, "آخرین گزارش", formatTime(lastSeen));
        row(card, "وضعیت قفل", locked ? "قفل است" : "باز است");
        row(card, "محدودیت روزانه", dailyLimit > 0 ? dailyLimit + " دقیقه" : "تعیین نشده");
        row(card, "حالت خواب", bedtimeStart.isEmpty() || bedtimeEnd.isEmpty()
                ? "تعیین نشده" : bedtimeStart + " تا " + bedtimeEnd);
        row(card, "برنامه‌های مسدود", blocked.trim().isEmpty() ? "ندارد" : countItems(blocked) + " برنامه");

        boolean hasLocation = lastStatus != null && lastStatus.hasChild("lat") && lastStatus.hasChild("lng");
        if (hasLocation) {
            double lat = doubleValue(lastStatus, "lat", 0);
            double lng = doubleValue(lastStatus, "lng", 0);
            row(card, "موقعیت", String.format(Locale.US, "%.5f, %.5f", lat, lng));
            Button map = button("نمایش روی نقشه", ACCENT);
            map.setOnClickListener(view -> openMap(lat, lng));
            card.addView(map);
        } else {
            row(card, "موقعیت", "در دسترس نیست");
        }

        childBox.addView(card);
    }

    private double doubleValue(DataSnapshot snapshot, String key, double fallback) {
        if (snapshot == null || !snapshot.hasChild(key)) return fallback;
        try {
            Double value = snapshot.child(key).getValue(Double.class);
            if (value != null) return value;
        } catch (Exception ignored) {
        }
        return fallback;
    }

    private int countItems(String csv) {
        int count = 0;
        for (String item : csv.split(",")) if (!item.trim().isEmpty()) count++;
        return count;
    }

    private void openMap(double lat, double lng) {
        try {
            Uri uri = Uri.parse("geo:" + lat + "," + lng + "?q=" + lat + "," + lng + "(فرزند)");
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (Exception e) {
            toast("برنامه نقشه پیدا نشد");
        }
    }

    private void renderAlerts(DataSnapshot snapshot) {
        if (alertsBox == null) return;
        alertsBox.removeAllViews();
        LinearLayout card = newCard();
        int count = 0;
        List<DataSnapshot> items = new ArrayList<>();
        for (DataSnapshot child : snapshot.getChildren()) items.add(child);
        for (int i = items.size() - 1; i >= 0; i--) {
            DataSnapshot item = items.get(i);
            String type = stringValue(item, "type", "");
            String message = stringValue(item, "text", "");
            long time = longValue(item, "time", 0);
            String prefix = "پیام";
            if ("sos".equals(type)) prefix = "درخواست کمک";
            else if ("unlock".equals(type)) prefix = "درخواست رفع قفل";
            else if ("message".equals(type)) prefix = "پیام فرزند";
            else if ("location".equals(type)) prefix = "موقعیت";
            TextView line = text(prefix + ": " + message, 13, false, INK);
            TextView when = text(formatTime(time), 11, false, MUTED);
            card.addView(line);
            card.addView(when);
            count++;
        }
        if (count == 0) card.addView(text("هشدار جدیدی وجود ندارد.", 13, false, MUTED));
        alertsBox.addView(card);
    }

    private void buildParentUi() {
        root.removeAllViews();
        root.addView(header("والدیار", "کنترل والدین به سبک پیناردین"));

        statusLabel = text("وضعیت: در حال آماده‌سازی…", 14, true, WARN);
        statusLabel.setGravity(Gravity.CENTER);
        root.addView(statusLabel);

        dbBanner = new LinearLayout(this);
        dbBanner.setOrientation(LinearLayout.VERTICAL);
        LinearLayout bannerCard = newCard();
        bannerCard.addView(text("اتصال دیتابیس برقرار نشد", 15, true, DANGER));
        bannerCard.addView(text("نسخهٔ منتشرشدهٔ قوانین Realtime Database با این نسخه هم‌خوان نیست. "
                + "فایل database.rules.json را در Firebase Console جایگزین و Publish کنید.", 12, false, MUTED));
        Button openRules = button("باز کردن Firebase Console", PRIMARY);
        openRules.setOnClickListener(view -> FirebaseDb.openConsoleRules(this));
        bannerCard.addView(openRules);
        Button retry = button("تلاش دوباره پس از Publish", ACCENT);
        retry.setOnClickListener(view -> retryDbSetup());
        bannerCard.addView(retry);
        dbBanner.addView(bannerCard);
        dbBanner.setVisibility(View.GONE);
        root.addView(dbBanner);

        LinearLayout codeCard = newCard();
        codeCard.addView(text("کد جفت‌سازی", 17, true, INK));
        codeCard.addView(text("این کد را در نسخه فرزند وارد کنید. کد ۱۰ دقیقه اعتبار دارد و اتصال فقط با تأیید شما انجام می‌شود.", 13, false, MUTED));
        codeLabel = text("----", 30, true, PRIMARY);
        codeLabel.setGravity(Gravity.CENTER);
        codeLabel.setPadding(0, dp(10), 0, dp(10));
        codeCard.addView(codeLabel);
        Button refresh = button("ساخت کد جدید", PRIMARY);
        refresh.setOnClickListener(view -> publishNewCode());
        codeCard.addView(refresh);
        root.addView(codeCard);

        sectionTitle("دستگاه فرزند");
        childBox = new LinearLayout(this);
        childBox.setOrientation(LinearLayout.VERTICAL);
        root.addView(childBox);
        renderChildPanel();

        sectionTitle("کنترل‌ها");
        LinearLayout controls = newCard();
        controls.addView(text("مدیریت از راه دور", 16, true, INK));
        controls.addView(text("دستورها بلافاصله به دستگاه فرزند ارسال می‌شوند.", 12, false, MUTED));

        Button lock = button("قفل فوری دستگاه", DANGER);
        lock.setOnClickListener(view -> sendCommand(single("lock", true,
                "lockChangedAt", System.currentTimeMillis(),
                "lockReason", "قفل فوری توسط والد")));
        controls.addView(lock);

        Button unlock = button("رفع قفل", SUCCESS);
        unlock.setOnClickListener(view -> sendCommand(single("lock", false,
                "lockChangedAt", System.currentTimeMillis(),
                "lockReason", "")));
        controls.addView(unlock);

        Button daily = button("محدودیت زمان روزانه", PRIMARY);
        daily.setOnClickListener(view -> showDailyLimitDialog());
        controls.addView(daily);

        Button bedtime = button("حالت خواب و مطالعه", PRIMARY);
        bedtime.setOnClickListener(view -> showBedtimeDialog());
        controls.addView(bedtime);

        Button blocked = button("برنامه‌های مسدود", PRIMARY);
        blocked.setOnClickListener(view -> showBlockedAppsDialog());
        controls.addView(blocked);

        Button location = button("درخواست موقعیت", ACCENT);
        location.setOnClickListener(view -> sendCommand(single("requestLocationAt", System.currentTimeMillis())));
        controls.addView(location);

        Button message = button("ارسال پیام به فرزند", ACCENT);
        message.setOnClickListener(view -> showMessageDialog());
        controls.addView(message);
        root.addView(controls);

        sectionTitle("هشدارها و پیام‌ها");
        alertsBox = new LinearLayout(this);
        alertsBox.setOrientation(LinearLayout.VERTICAL);
        root.addView(alertsBox);

        footer();
    }

    private Map<String, Object> single(String k1, Object v1) {
        Map<String, Object> map = new HashMap<>();
        map.put(k1, v1);
        return map;
    }

    private Map<String, Object> single(String k1, Object v1, String k2, Object v2) {
        Map<String, Object> map = single(k1, v1);
        map.put(k2, v2);
        return map;
    }

    private Map<String, Object> single(String k1, Object v1, String k2, Object v2, String k3, Object v3) {
        Map<String, Object> map = single(k1, v1, k2, v2);
        map.put(k3, v3);
        return map;
    }

    private void sendCommand(Map<String, Object> updates) {
        ensureReady(() -> {
            if (db == null || uid == null) {
                toast("هنوز به سرویس متصل نشده‌اید");
                return;
            }
            if (pairedChildUid == null) {
                toast("ابتدا دستگاه فرزند را متصل کنید");
                return;
            }
            String childUid = pairedChildUid;
            Map<String, Object> link = new HashMap<>();
            link.put("parentUid", uid);
            link.put("childUid", childUid);
            link.put("updatedAt", System.currentTimeMillis());
            updates.put("updatedAt", System.currentTimeMillis());
            db.child("links").child(childUid).updateChildren(link).addOnCompleteListener(linkTask -> {
                db.child("devices").child(childUid).child("commands").updateChildren(updates)
                        .addOnSuccessListener(unused -> toast("دستور ارسال شد"))
                        .addOnFailureListener(e -> {
                            String linkErr = (!linkTask.isSuccessful()) ? (" | link: " + friendlyDbError(linkTask.getException())) : "";
                            toast("ارسال دستور ناموفق بود: " + friendlyDbError(e) + linkErr);
                        });
            });
        }, null);
    }

    private void ensureReady(Runnable action, Runnable onFailure) {
        try {
            if (db == null || auth == null) startFirebase();
            if (auth != null && auth.getCurrentUser() != null) {
                if (uid == null) uid = auth.getCurrentUser().getUid();
                if (action != null) action.run();
                return;
            }
            if (auth == null) {
                showAuthError("Firebase آماده نیست");
                if (onFailure != null) onFailure.run();
                return;
            }
            auth.signInAnonymously().addOnCompleteListener(task -> {
                if (task.isSuccessful() && auth.getCurrentUser() != null) {
                    uid = auth.getCurrentUser().getUid();
                    authErrorShown = false;
                    if (action != null) action.run();
                } else {
                    Exception error = task.getException();
                    showAuthError(error == null ? "خطا" : FirebaseDb.friendly(error));
                    if (onFailure != null) onFailure.run();
                }
            });
        } catch (Exception e) {
            showAuthError(e.getMessage() == null ? "خطا" : e.getMessage());
            if (onFailure != null) onFailure.run();
        }
    }

    private void showDailyLimitDialog() {
        if (pairedChildUid == null) {
            toast("ابتدا دستگاه فرزند را متصل کنید");
            return;
        }
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setHint("مثلاً ۱۲۰");
        int current = (int) longValue(lastCommands, "dailyLimit", 0);
        if (current > 0) input.setText(String.valueOf(current));
        input.setPadding(dp(12), dp(10), dp(12), dp(10));
        new AlertDialog.Builder(this)
                .setTitle("محدودیت روزانه (دقیقه)")
                .setView(input)
                .setPositiveButton("ذخیره", (dialog, which) -> {
                    try {
                        int minutes = Integer.parseInt(input.getText().toString().trim());
                        if (minutes < 0) throw new NumberFormatException();
                        sendCommand(single("dailyLimit", minutes, "dailyLimitSetAt", System.currentTimeMillis()));
                    } catch (Exception e) {
                        toast("عدد معتبر وارد کنید");
                    }
                })
                .setNegativeButton("انصراف", null)
                .show();
    }

    private void showBedtimeDialog() {
        if (pairedChildUid == null) {
            toast("ابتدا دستگاه فرزند را متصل کنید");
            return;
        }
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(8), dp(16), dp(8));
        EditText start = new EditText(this);
        start.setHint("شروع، مثلاً 22:00");
        start.setText(stringValue(lastCommands, "bedtimeStart", "22:00"));
        EditText end = new EditText(this);
        end.setHint("پایان، مثلاً 07:00");
        end.setText(stringValue(lastCommands, "bedtimeEnd", "07:00"));
        box.addView(text("زمان شروع خواب", 12, false, MUTED));
        box.addView(start);
        box.addView(text("زمان پایان خواب", 12, false, MUTED));
        box.addView(end);
        new AlertDialog.Builder(this)
                .setTitle("حالت خواب و مطالعه")
                .setView(box)
                .setPositiveButton("ذخیره", (dialog, which) -> {
                    String from = start.getText().toString().trim();
                    String to = end.getText().toString().trim();
                    if (!from.matches("^([01]?\\d|2[0-3]):[0-5]\\d$")
                            || !to.matches("^([01]?\\d|2[0-3]):[0-5]\\d$")) {
                        toast("ساعت را به شکل 22:00 وارد کنید");
                        return;
                    }
                    sendCommand(single("bedtimeStart", from, "bedtimeEnd", to,
                            "bedtimeSetAt", System.currentTimeMillis()));
                })
                .setNegativeButton("انصراف", null)
                .show();
    }

    private void showBlockedAppsDialog() {
        if (pairedChildUid == null) {
            toast("ابتدا دستگاه فرزند را متصل کنید");
            return;
        }
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        input.setMinLines(3);
        input.setGravity(Gravity.TOP | Gravity.START);
        input.setHint("com.instagram.android, com.zhiliaoapp.musically");
        input.setText(stringValue(lastCommands, "blockedApps", ""));
        input.setPadding(dp(12), dp(10), dp(12), dp(10));
        new AlertDialog.Builder(this)
                .setTitle("برنامه‌های مسدود")
                .setMessage("شناسه بسته هر برنامه را با کاما جدا کنید. برای اعمال واقعی، سرویس دسترسی در گوشی فرزند باید فعال باشد.")
                .setView(input)
                .setPositiveButton("ذخیره", (dialog, which) -> sendCommand(single(
                        "blockedApps", input.getText().toString().trim(),
                        "blockedSetAt", System.currentTimeMillis())))
                .setNegativeButton("انصراف", null)
                .show();
    }

    private void showMessageDialog() {
        if (pairedChildUid == null) {
            toast("ابتدا دستگاه فرزند را متصل کنید");
            return;
        }
        EditText input = new EditText(this);
        input.setHint("متن پیام به فرزند…");
        input.setPadding(dp(12), dp(10), dp(12), dp(10));
        new AlertDialog.Builder(this)
                .setTitle("ارسال پیام")
                .setView(input)
                .setPositiveButton("ارسال", (dialog, which) -> {
                    String message = input.getText().toString().trim();
                    if (message.isEmpty()) {
                        toast("متن پیام خالی است");
                        return;
                    }
                    sendCommand(single("message", message, "messageAt", System.currentTimeMillis()));
                })
                .setNegativeButton("انصراف", null)
                .show();
    }

    private void showPairScreen() {
        if (root == null) return;
        root.removeAllViews();
        root.addView(header("والدیار", "نسخه فرزند • اتصال به والد"));

        LinearLayout card = newCard();
        card.addView(text("اتصال به پنل والدین", 18, true, INK));
        card.addView(text("کد ۱۰ رقمی را از پنل والدین بگیرید و در کادر زیر وارد کنید. پس از تأیید والد، دستگاه به پنل متصل می‌شود.", 13, false, MUTED));
        codeInput = new EditText(this);
        codeInput.setHint("کد ۱۰ رقمی");
        codeInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        codeInput.setKeyListener(DigitsKeyListener.getInstance("0123456789"));
        codeInput.setTextSize(20);
        codeInput.setGravity(Gravity.CENTER);
        codeInput.setPadding(dp(10), dp(12), dp(10), dp(12));
        card.addView(codeInput);
        Button send = button("ارسال درخواست اتصال", PRIMARY);
        send.setOnClickListener(view -> {
            String code = codeInput.getText().toString().trim();
            if (code.length() < 6) {
                toast("کد را کامل وارد کنید");
                return;
            }
            sendPairRequest(code);
        });
        card.addView(send);
        childStatus = text("", 14, true, WARN);
        childStatus.setGravity(Gravity.CENTER);
        card.addView(childStatus);
        root.addView(card);

        LinearLayout note = newCard();
        note.addView(text("چطور کار می‌کند؟", 15, true, INK));
        note.addView(text("۱. در گوشی والد کد جفت‌سازی ساخته می‌شود.\n۲. همان کد را اینجا وارد می‌کنید.\n۳. والد درخواست را می‌بیند و تأیید می‌کند.\n۴. پس از تأیید، وضعیت دستگاه و کنترل‌ها فعال می‌شوند.", 13, false, MUTED));
        root.addView(note);
        footer();
    }

    private void sendPairRequest(String code) {
        ensureReady(() -> {
            if (childStatus != null) {
                childStatus.setTextColor(WARN);
                childStatus.setText("در حال بررسی کد…");
            }
            db.child("pairCodes").child(code).get().addOnCompleteListener(task -> {
                if (!task.isSuccessful()) {
                    if (childStatus != null) childStatus.setText("بررسی کد ناموفق بود: " + friendlyDbError(task.getException()));
                    handleDbError(task.getException(), "بررسی کد ناموفق بود");
                    return;
                }
                DataSnapshot snapshot = task.getResult();
                if (snapshot == null || !snapshot.exists()) {
                    if (childStatus != null) childStatus.setText("کد یافت نشد یا منقضی شده است");
                    return;
                }
                String foundParent = stringValue(snapshot, "parentUid", null);
                long expires = longValue(snapshot, "expiresAt", 0);
                if (foundParent == null || foundParent.equals(uid)) {
                    if (childStatus != null) childStatus.setText("این کد معتبر نیست");
                    return;
                }
                if (expires < System.currentTimeMillis()) {
                    if (childStatus != null) childStatus.setText("اعتبار کد تمام شده است؛ کد جدید بگیرید");
                    return;
                }

                parentUid = foundParent;
                prefs.edit().putString("parentUid", foundParent).putBoolean("paired", false).apply();

                Map<String, Object> request = new HashMap<>();
                request.put("childUid", uid);
                request.put("parentUid", foundParent);
                request.put("code", code);
                request.put("status", "pending");
                request.put("createdAt", System.currentTimeMillis());
                request.put("device", DeviceReport.model());

                db.child("pairRequests").child(foundParent).child(uid).setValue(request)
                        .addOnCompleteListener(write -> {
                            if (write.isSuccessful()) {
                                if (childStatus != null) {
                                    childStatus.setTextColor(WARN);
                                    childStatus.setText("در انتظار تأیید والد…");
                                }
                                listenChildRequest();
                            } else {
                                if (childStatus != null) {
                                    childStatus.setText("ارسال درخواست ناموفق بود: " + friendlyDbError(write.getException()));
                                }
                                handleDbError(write.getException(), "ارسال درخواست ناموفق بود");
                            }
                        });
            });
        }, () -> { if (childStatus != null) childStatus.setText("اتصال به Firebase برقرار نشد"); });
    }

    private void listenChildRequest() {
        if (parentUid == null || uid == null) return;
        if (childRequestListener != null)
            db.child("pairRequests").child(parentUid).child(uid).removeEventListener(childRequestListener);
        childRequestListener = new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                String status = stringValue(snapshot, "status", "");
                if ("approved".equals(status)) {
                    prefs.edit().putBoolean("paired", true).apply();
                    showChildDashboard();
                    startChildSync();
                } else if ("rejected".equals(status)) {
                    if (childStatus != null) {
                        childStatus.setTextColor(DANGER);
                        childStatus.setText("درخواست رد شد؛ کد جدید بگیرید");
                    }
                    prefs.edit().putBoolean("paired", false).apply();
                }
            }

            @Override
            public void onCancelled(DatabaseError error) {
                if (childStatus != null) childStatus.setText("خطای دیتابیس: " + friendlyDbError(error == null ? null : error.toException()));
                handleDbError(error == null ? null : error.toException(), "خطای دیتابیس");
            }
        };
        db.child("pairRequests").child(parentUid).child(uid).addValueEventListener(childRequestListener);
    }

    private void showChildDashboard() {
        if (root == null) return;
        root.removeAllViews();
        root.addView(header("والدیار فرزند", "دستگاه شما به والد متصل است"));

        childStatus = text("متصل به پنل والدین", 14, true, SUCCESS);
        childStatus.setGravity(Gravity.CENTER);
        root.addView(childStatus);

        childPanel = new LinearLayout(this);
        childPanel.setOrientation(LinearLayout.VERTICAL);
        root.addView(childPanel);
        renderChildStatus();

        sectionTitle("اقدام‌ها");
        LinearLayout actions = newCard();
        Button location = button("ارسال موقعیت فعلی", ACCENT);
        location.setOnClickListener(view -> {
            requestChildPermissions();
            sendChildStatus(true);
            toast("موقعیت ارسال شد");
        });
        actions.addView(location);

        Button status = button("به‌روزرسانی وضعیت دستگاه", PRIMARY);
        status.setOnClickListener(view -> {
            sendChildStatus(true);
            toast("وضعیت به والد ارسال شد");
        });
        actions.addView(status);

        Button message = button("ارسال پیام به والد", PRIMARY);
        message.setOnClickListener(view -> showChildMessageDialog());
        actions.addView(message);

        Button sos = button("درخواست کمک (SOS)", DANGER);
        sos.setOnClickListener(view -> showSosDialog());
        actions.addView(sos);

        Button accessibility = button("فعال‌سازی مسدودسازی برنامه‌ها", ACCENT);
        accessibility.setOnClickListener(view -> {
            try {
                startActivity(new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS));
                toast("سرویس والدیار را در فهرست پیدا و فعال کنید");
            } catch (Exception e) {
                toast("تنظیمات دسترسی باز نشد");
            }
        });
        actions.addView(accessibility);

        Button useAccess = button("اجازه آمار استفاده از برنامه‌ها", PRIMARY);
        useAccess.setOnClickListener(view -> {
            try {
                startActivity(new Intent(android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS));
            } catch (Exception e) {
                toast("تنظیمات باز نشد");
            }
        });
        actions.addView(useAccess);

        Button unpair = button("قطع اتصال از این دستگاه", 0xFF64748B);
        unpair.setOnClickListener(view -> showUnpairDialog());
        actions.addView(unpair);
        root.addView(actions);

        footer();
        requestChildPermissions();
        renderChildStatus();
    }

    private void renderChildStatus() {
        if (childPanel == null) return;
        childPanel.removeAllViews();
        LinearLayout card = newCard();
        card.addView(text("وضعیت اتصال", 16, true, INK));
        row(card, "والد", maskUid(prefs.getString("parentUid", null)));
        row(card, "قفل دستگاه", prefs.getBoolean("lock", false) ? "فعال" : "غیرفعال");
        int limit = prefs.getInt("dailyLimit", 0);
        row(card, "محدودیت روزانه", limit > 0 ? limit + " دقیقه" : "تعیین نشده");
        String start = prefs.getString("bedtimeStart", "");
        String end = prefs.getString("bedtimeEnd", "");
        row(card, "حالت خواب", start.isEmpty() || end.isEmpty() ? "تعیین نشده" : start + " تا " + end);
        String blocked = prefs.getString("blockedApps", "");
        row(card, "برنامه‌های مسدود", blocked.trim().isEmpty() ? "ندارد" : countItems(blocked) + " برنامه");
        int battery = DeviceReport.battery(this);
        row(card, "باتری", battery >= 0 ? battery + "%" : "نامشخص");
        String lastMessage = prefs.getString("lastParentMessage", "");
        if (!lastMessage.trim().isEmpty()) row(card, "آخرین پیام والد", lastMessage);
        childPanel.addView(card);
    }

    private void startChildSync() {
        ChildService.start(this);
        listenChildCommands();
        sendChildStatus(true);
    }

    private void listenChildCommands() {
        if (uid == null || db == null) return;
        if (childCommandsListener != null)
            db.child("devices").child(uid).child("commands").removeEventListener(childCommandsListener);
        childCommandsListener = new ValueEventListener() {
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
                    Notifications.showAlert(MainActivity.this, "پیام والد", message);
                    toast("پیام جدید از والد: " + message);
                }

                if (lockAt > prefs.getLong("lockPromptSeen", 0)) {
                    prefs.edit().putLong("lockPromptSeen", lockAt).apply();
                    String reason = stringValue(snapshot, "lockReason", "قفل از طرف والد");
                    if (locked) {
                        LockActivity.show(MainActivity.this, reason);
                        Notifications.showLock(MainActivity.this, reason);
                    } else {
                        Notifications.clearLock(MainActivity.this);
                    }
                }

                if (locationAt > prefs.getLong("locationRequestSeen", 0)) {
                    prefs.edit().putLong("locationRequestSeen", locationAt).apply();
                    sendChildStatus(true);
                }

                renderChildStatus();
            }

            @Override
            public void onCancelled(DatabaseError error) {
                handleDbError(error == null ? null : error.toException(), "خطای دیتابیس");
            }
        };
        db.child("devices").child(uid).child("commands").addValueEventListener(childCommandsListener);
    }

    private void sendChildStatus(boolean includeLocation) {
        if (uid == null || db == null) return;
        Map<String, Object> status = DeviceReport.status(this,
                prefs.getBoolean("lock", false), includeLocation);
        db.child("devices").child(uid).child("status").updateChildren(status)
                .addOnSuccessListener(unused -> {
                    if (childStatus != null && prefs.getBoolean("paired", false)) {
                        childStatus.setTextColor(SUCCESS);
                        childStatus.setText("متصل به پنل والدین");
                    }
                })
                .addOnFailureListener(e -> {
                    if (childStatus != null) {
                        childStatus.setTextColor(DANGER);
                        childStatus.setText("عدم دسترسی دیتابیس: " + friendlyDbError(e));
                    }
                    handleDbError(e, "ارسال وضعیت ناموفق بود");
                });
    }

    private void writeChildEvent(String type, String text) {
        writeChildEvent(type, text, null, null);
    }

    private void writeChildEvent(String type, String text, Runnable onSuccess, Runnable onFailure) {
        ensureReady(() -> {
            if (uid == null || db == null) {
                toast("اتصال به Firebase برقرار نیست");
                if (onFailure != null) onFailure.run();
                return;
            }
            String childId = uid;
            Map<String, Object> event = new HashMap<>();
            event.put("type", type);
            event.put("text", text);
            event.put("time", System.currentTimeMillis());
            db.child("devices").child(childId).child("events").push().setValue(event)
                    .addOnSuccessListener(unused -> { if (onSuccess != null) onSuccess.run(); })
                    .addOnFailureListener(e -> {
                        String msg = e.getMessage() == null ? "ارسال ناموفق" : e.getMessage();
                        if (msg.toLowerCase().contains("permission")) {
                            msg = "عدم دسترسی Firebase: Rules منتشر نشده یا Anonymous فعال نیست";
                        }
                        toast("خطا: " + msg);
                        if (onFailure != null) onFailure.run();
                    });
        }, onFailure);
    }

    private void showChildMessageDialog() {
        EditText input = new EditText(this);
        input.setHint("متن پیام به والد…");
        input.setPadding(dp(12), dp(10), dp(12), dp(10));
        new AlertDialog.Builder(this)
                .setTitle("ارسال پیام به والد")
                .setView(input)
                .setPositiveButton("ارسال", (dialog, which) -> {
                    String message = input.getText().toString().trim();
                    if (message.isEmpty()) {
                        toast("متن پیام خالی است");
                        return;
                    }
                    toast("در حال ارسال…");
                    writeChildEvent("message", message,
                            () -> toast("پیام ارسال شد"),
                            () -> toast("ارسال پیام ناموفق بود؛ اتصال یا Firebase را بررسی کنید"));
                })
                .setNegativeButton("انصراف", null)
                .show();
    }

    private void showSosDialog() {
        new AlertDialog.Builder(this)
                .setTitle("درخواست کمک")
                .setMessage("یک هشدار فوری برای والد ارسال شود؟")
                .setPositiveButton("ارسال هشدار", (dialog, which) -> {
                    toast("در حال ارسال…");
                    writeChildEvent("sos", "فرزند درخواست کمک فوری دارد",
                            () -> { sendChildStatus(true); toast("هشدار برای والد ارسال شد"); },
                            () -> toast("ارسال هشدار ناموفق بود"));
                })
                .setNegativeButton("انصراف", null)
                .show();
    }

    private void showUnpairDialog() {
        new AlertDialog.Builder(this)
                .setTitle("قطع اتصال")
                .setMessage("اتصال این دستگاه به پنل والدین قطع شود؟ برای اتصال دوباره به کد جدید نیاز دارید.")
                .setPositiveButton("قطع اتصال", (dialog, which) -> {
                    prefs.edit().putBoolean("paired", false).clear().apply();
                    ChildService.stop(this);
                    if (childCommandsListener != null && db != null && uid != null) {
                        db.child("devices").child(uid).child("commands").removeEventListener(childCommandsListener);
                        childCommandsListener = null;
                    }
                    showPairScreen();
                })
                .setNegativeButton("انصراف", null)
                .show();
    }

    private void requestChildPermissions() {
        List<String> permissions = new ArrayList<>();
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS);
        }
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            permissions.add(Manifest.permission.ACCESS_FINE_LOCATION);
        }
        if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            permissions.add(Manifest.permission.ACCESS_COARSE_LOCATION);
        }
        if (!permissions.isEmpty()) {
            requestPermissions(permissions.toArray(new String[0]), 10);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 10 && prefs.getBoolean("paired", false)) {
            sendChildStatus(true);
        }
    }

    @Override
    protected void onDestroy() {
        if (db != null) {
            if (uid != null && requestsListener != null)
                db.child("pairRequests").child(uid).removeEventListener(requestsListener);
            if (parentUid != null && uid != null && childRequestListener != null)
                db.child("pairRequests").child(parentUid).child(uid).removeEventListener(childRequestListener);
            if (uid != null && childCommandsListener != null)
                db.child("devices").child(uid).child("commands").removeEventListener(childCommandsListener);
            if (pairedChildUid != null) {
                if (statusListener != null)
                    db.child("devices").child(pairedChildUid).child("status").removeEventListener(statusListener);
                if (commandsListener != null)
                    db.child("devices").child(pairedChildUid).child("commands").removeEventListener(commandsListener);
                if (eventsListener != null)
                    db.child("devices").child(pairedChildUid).child("events").removeEventListener(eventsListener);
            }
        }
        super.onDestroy();
    }
}
