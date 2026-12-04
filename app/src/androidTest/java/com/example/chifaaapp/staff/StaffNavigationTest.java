package com.example.chifaaapp.staff;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.example.chifaaapp.MainActivity;
import com.example.chifaaapp.R;
import com.example.chifaaapp.local.RetrofitClient;
import com.example.chifaaapp.safety.SafetySession;
import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.*;
import static androidx.test.espresso.matcher.ViewMatchers.*;

@RunWith(AndroidJUnit4.class)
public class StaffNavigationTest {
    @After public void clear() { RetrofitClient.clear(); }
    private void connect(String role) {
        RetrofitClient.save("fictional-navigation-token",role);
        SafetySession.open("https://example.invalid/","fictional-navigation-token",role);
    }
    @Test public void staffEntryShowsLoginWithoutTokenForm() {
        RetrofitClient.clear();
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)) {
            onView(withId(R.id.open_staff)).perform(click());
            onView(withHint(R.string.e3_username)).check(matches(isDisplayed()));
            onView(withHint(R.string.e3_password)).check(matches(isDisplayed()));
            onView(withId(R.id.kb_dev_token)).check(doesNotExist());
        }
    }
    @Test public void contentRoleOnlyOffersDirectoryAndDrafts() {
        connect("Content team");
        try(ActivityScenario<StaffHomeActivity> scenario=ActivityScenario.launch(StaffHomeActivity.class)) {
            onView(withText(R.string.e3_manage)).check(matches(isDisplayed()));
            onView(withText(R.string.b2_list)).check(matches(isDisplayed()));
            onView(withText(R.string.b3_queue)).check(doesNotExist());
            onView(withText(R.string.staff_audit)).check(doesNotExist());
        }
    }
    @Test public void safetyRoleOnlyOffersSafetyScreens() {
        connect("Safety reviewer");
        try(ActivityScenario<StaffHomeActivity> scenario=ActivityScenario.launch(StaffHomeActivity.class)) {
            onView(withText(R.string.b3_queue)).check(matches(isDisplayed()));
            onView(withText(R.string.e3_manage)).check(doesNotExist());
            onView(withText(R.string.b2_list)).check(doesNotExist());
        }
    }
}
