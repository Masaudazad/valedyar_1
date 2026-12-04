package ir.valedyar.app;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

public final class FirebaseDb {

    public static final String PROJECT_ID = "valedyar-dda50";
    public static final String URL =
            "https://valedyar-dda50-default-rtdb.europe-west1.firebasedatabase.app";

    private FirebaseDb() {
    }

    public static void init(Context context) {
        FirebaseApp.initializeApp(context);
    }

    public static FirebaseAuth auth() {
        return FirebaseAuth.getInstance();
    }

    public static DatabaseReference root() {
        return FirebaseDatabase.getInstance(URL).getReference();
    }

    public static boolean isPermissionError(Exception error) {
        if (error == null || error.getMessage() == null) return false;
        String message = error.getMessage().toLowerCase();
        return message.contains("permission")
                || message.contains("denied")
                || message.contains("unauthorized");
    }

    public static String friendly(Exception error) {
        if (error == null || error.getMessage() == null) return "خطای نامشخص";
        String lower = error.getMessage().toLowerCase();
        if (isPermissionError(error)) {
            return "عدم دسترسی دیتابیس (قوانین Realtime Database را Publish کنید و Anonymous را فعال نگه دارید)";
        }
        if (lower.contains("network") || lower.contains("disconnected")
                || lower.contains("unreachable") || lower.contains("timeout")
                || lower.contains("unknownhost")) {
            return "اتصال اینترنت/شبکه به Firebase برقرار نیست";
        }
        return error.getMessage();
    }

    public static String consoleRulesUrl() {
        return "https://console.firebase.google.com/project/" + PROJECT_ID
                + "/database/" + PROJECT_ID + "-default-rtdb/rules";
    }

    public static void openConsoleRules(Context context) {
        try {
            context.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(consoleRulesUrl())));
        } catch (Exception ignored) {
        }
    }

    public static String rulesHint() {
        return "در Firebase Console مسیر Realtime Database → Rules را باز کنید، "
                + "محتوای فایل database.rules.json این پروژه را جایگزین کنید و Publish بزنید. "
                + "همچنین در Authentication روش Anonymous باید فعال باشد.";
    }
}
