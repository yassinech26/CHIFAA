package com.example.chifaaapp.safety;
import android.app.Activity;
import android.content.Intent;
public final class SafetyLauncher {
    private SafetyLauncher() {}
    public static boolean available() { return SafetySession.isOpen(); }
    public static void open(Activity from) { open(from,SafetyQueueActivity.class); }
    public static void open(Activity from,Class<? extends Activity> destination) {
        from.startActivity(new Intent(from,available()?destination:com.example.chifaaapp.staff.StaffLoginActivity.class));
    }
}
