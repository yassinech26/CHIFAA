package com.example.chifaaapp.patient;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.example.chifaaapp.MainActivity;
import com.example.chifaaapp.R;
import com.example.chifaaapp.knowledge.KnowledgeSession;
import org.junit.Test;
import org.junit.runner.RunWith;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.*;
import static androidx.test.espresso.matcher.ViewMatchers.*;

@RunWith(AndroidJUnit4.class)
public class ModuleEntryTest {
    @Test public void libraryAndCompanionRequireE1LoginWithoutTechnicalToken() {
        PatientRepository.INSTANCE.close();
        KnowledgeSession.close();
        for (int entry : new int[]{R.id.open_library, R.id.open_chat}) {
            try (ActivityScenario<MainActivity> screen = ActivityScenario.launch(MainActivity.class)) {
                onView(withId(entry)).perform(click());
                onView(withId(R.id.sign_in)).check(matches(isDisplayed()));
                onView(withId(R.id.kb_dev_token)).check(doesNotExist());
            }
        }
    }
}
