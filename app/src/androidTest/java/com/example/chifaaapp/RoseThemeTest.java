package com.example.chifaaapp;

import android.content.Context;
import android.content.res.Configuration;
import android.view.ContextThemeWrapper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.core.graphics.ColorUtils;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import java.util.Locale;
import org.junit.Test;
import static org.junit.Assert.*;

/** Native layout coverage; no network calls, personal data or production database. */
public class RoseThemeTest {
    private static final int[] SCREENS = {
        R.layout.activity_main, R.layout.activity_student3, R.layout.patient_welcome,
        R.layout.patient_age, R.layout.patient_service, R.layout.patient_health_consent,
        R.layout.patient_survey_consent, R.layout.patient_register, R.layout.patient_login,
        R.layout.patient_otp, R.layout.patient_profile, R.layout.patient_edit_profile,
        R.layout.patient_language_settings, R.layout.patient_health_home, R.layout.patient_health_profile,
        R.layout.patient_edit_health, R.layout.patient_fertility, R.layout.patient_create_checkin,
        R.layout.patient_history, R.layout.patient_details, R.layout.patient_chart,
        R.layout.patient_my_data, R.layout.patient_manage_consents, R.layout.patient_export,
        R.layout.patient_delete_account, R.layout.kb_library, R.layout.kb_detail,
        R.layout.chat_history, R.layout.chat_conversation, R.layout.chat_message,
        R.layout.b2_list, R.layout.b2_editor, R.layout.b2_review,
        R.layout.b3_queue, R.layout.b3_detail, R.layout.b3_row, R.layout.kb_row
    };

    @Test public void frenchLightScreens() { inspect("fr", false, 1f); }
    @Test public void arabicLargeTextScreens() { inspect("ar", false, 2f); }
    @Test public void frenchLargeDarkScreens() { inspect("fr", true, 2f); }
    @Test public void arabicDarkScreens() { inspect("ar", true, 1f); }

    private void inspect(String language, boolean night, float scale) {
        try (ActivityScenario<MainActivity> screen = ActivityScenario.launch(MainActivity.class)) {
            screen.onActivity(activity -> {
                Configuration config = new Configuration(activity.getResources().getConfiguration());
                config.setLocale(Locale.forLanguageTag(language));
                config.fontScale = scale;
                config.uiMode = (config.uiMode & ~Configuration.UI_MODE_NIGHT_MASK)
                        | (night ? Configuration.UI_MODE_NIGHT_YES : Configuration.UI_MODE_NIGHT_NO);
                Context context = new ContextThemeWrapper(activity.createConfigurationContext(config), R.style.ChifaaTheme);
                for (int[] pair : new int[][]{{R.color.text_primary,R.color.background},
                        {R.color.text_secondary,R.color.surface},{R.color.on_primary,R.color.primary},
                        {R.color.primary_dark,R.color.primary_light},{R.color.warning,R.color.notice_surface}}) {
                    assertTrue("Readable contrast", ColorUtils.calculateContrast(context.getColor(pair[0]),context.getColor(pair[1])) >= 4.5);
                }
                for (int resource : SCREENS) {
                    View page = activity.getLayoutInflater().cloneInContext(context).inflate(resource, null, false);
                    page.setLayoutDirection(config.getLayoutDirection());
                    int width = Math.round(320 * context.getResources().getDisplayMetrics().density);
                    int height = Math.round(640 * context.getResources().getDisplayMetrics().density);
                    page.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
                    page.layout(0,0,width,height);
                    inspectText(page, activity.getResources().getResourceEntryName(resource));
                }
            });
        }
    }

    private void inspectText(View view, String screen) {
        if (view.getVisibility() != View.VISIBLE) return;
        if (view instanceof TextView && !(view instanceof android.widget.EditText)) {
            TextView text = (TextView)view;
            if (text.length() > 0 && text.getLayout() != null && text.getHeight() > 0) {
                int last = text.getLayout().getLineCount() - 1;
                assertEquals(screen+": complete label "+text.getText(), text.length(), text.getLayout().getLineEnd(last));
                assertEquals(screen+": no ellipsis",0,text.getLayout().getEllipsisCount(last));
                assertTrue(screen+": adequate height for "+text.getText(),text.getLayout().getLineBottom(last)
                        <= text.getHeight()-text.getCompoundPaddingTop()-text.getCompoundPaddingBottom());
            }
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup)view;
            for (int i=0;i<group.getChildCount();i++) inspectText(group.getChildAt(i),screen);
        }
    }
}
