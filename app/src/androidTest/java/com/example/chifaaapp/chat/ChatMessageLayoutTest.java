package com.example.chifaaapp.chat;

import android.content.Context;
import android.content.res.Configuration;
import android.view.ContextThemeWrapper;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.chifaaapp.R;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.Locale;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class ChatMessageLayoutTest {
    @Test public void frenchReplyAndReferenceFitNarrowScreen() { check("fr", 1f); }
    @Test public void largeFrenchTextRemainsComplete() { check("fr", 1.6f); }
    @Test public void arabicReplyAndReferenceRemainComplete() { check("ar", 1.6f); }

    private void check(String language, float fontScale) {
        java.util.concurrent.atomic.AtomicReference<View> preview = new java.util.concurrent.atomic.AtomicReference<>();
        try (androidx.test.core.app.ActivityScenario<com.example.chifaaapp.MainActivity> screen =
                androidx.test.core.app.ActivityScenario.launch(com.example.chifaaapp.MainActivity.class)) {
        screen.onActivity(activity -> {
            activity.setTheme(R.style.KbTheme);
            Context target = InstrumentationRegistry.getInstrumentation().getTargetContext();
            Configuration config = new Configuration(target.getResources().getConfiguration());
            config.fontScale = fontScale;
            config.setLocale(Locale.forLanguageTag(language));
            Context context = new ContextThemeWrapper(target.createConfigurationContext(config), R.style.KbTheme);
            View row = activity.getLayoutInflater().cloneInContext(context).inflate(R.layout.chat_message, null, false);
            row.findViewById(R.id.chat_bubble).setBackgroundResource(R.drawable.chat_companion);
            ((TextView) row.findViewById(R.id.chat_role)).setText(R.string.chat_ai);
            row.setLayoutDirection("ar".equals(language) ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
            row.findViewById(R.id.chat_resource_heading).setVisibility(View.GONE);
            TextView body = row.findViewById(R.id.chat_body);
            TextView reference = row.findViewById(R.id.chat_reference);
            assertTrue("Use the same Material button as the companion screen",
                    reference instanceof com.google.android.material.button.MaterialButton);
            String text = "ar".equals(language)
                    ? "محتوى تجريبي غير معتمد. هذا النص مخصص لاختبار عرض الإجابة كاملة ولا يشكل نصيحة طبية. يجب أن تظهر نهاية الإجابة دون اقتطاع."
                    : "Contenu fictif – non validé\nContenu entièrement fictif pour tester CHIFAA. Ne constitue pas un conseil médical. La dernière phrase doit être visible intégralement.";
            body.setText(text);
            reference.setText("ar".equals(language)
                    ? "المرجع · محتوى تجريبي — استقبال ومعلومات إضافية بعنوان طويل لاختبار العرض\nمصدر تجريبي"
                    : "Fiche de référence · Fiche de démonstration — accueil et informations complémentaires\nSource fictive de démonstration");
            int width = Math.round(280 * context.getResources().getDisplayMetrics().density);
            row.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
            row.layout(0, 0, width, row.getMeasuredHeight());
            complete(body);
            complete(reference);
            assertTrue("Reference must start below the complete reply", reference.getTop() >= body.getBottom());
            assertTrue("Rating must start below the complete reference",
                    row.findViewById(R.id.chat_rate).getTop() >= reference.getBottom());
            preview.set(row);
        });
        if ("true".equals(InstrumentationRegistry.getArguments().getString("chatLayoutPreview"))
                && "fr".equals(language) && fontScale == 1f) {
                screen.onActivity(activity -> {
                    android.widget.ScrollView scroll = new android.widget.ScrollView(activity);
                    scroll.setPadding(20, 60, 20, 20);
                    scroll.addView(preview.get());
                    activity.setContentView(scroll);
                });
                android.os.SystemClock.sleep(30000);
        }
        }
    }

    private void complete(TextView view) {
        assertNotNull(view.getLayout());
        int last = view.getLayout().getLineCount() - 1;
        assertEquals("Final character is laid out", view.getText().length(), view.getLayout().getLineEnd(last));
        for (int line = 0; line <= last; line++) assertEquals("No ellipsis", 0, view.getLayout().getEllipsisCount(line));
        assertTrue("All text lines fit the measured height", view.getLayout().getLineBottom(last)
                <= view.getHeight() - view.getCompoundPaddingTop() - view.getCompoundPaddingBottom());
    }
}
