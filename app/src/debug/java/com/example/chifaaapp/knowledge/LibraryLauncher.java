package com.example.chifaaapp.knowledge;

import android.app.Activity;
import android.content.Intent;
import com.example.chifaaapp.patient.WelcomeActivity;

/** Utilise la même connexion E1 que la version de livraison. */
public final class LibraryLauncher {
    private LibraryLauncher() {}
    public static void open(Activity from) {
        open(from, LibraryActivity.class);
    }
    public static void open(Activity from, Class<? extends Activity> destination) {
        boolean connected = KnowledgeSession.current != null && !KnowledgeSession.current.revoked;
        from.startActivity(new Intent(from, connected ? destination : WelcomeActivity.class));
    }
}
