package com.example.chifaaapp.staff;

import android.content.Context;
import android.os.SystemClock;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.chifaaapp.R;
import com.example.chifaaapp.directory.DirectoryActivity;
import com.example.chifaaapp.local.*;
import com.google.gson.*;
import java.io.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import static androidx.test.espresso.Espresso.*;
import static androidx.test.espresso.action.ViewActions.*;
import static androidx.test.espresso.assertion.ViewAssertions.*;
import static androidx.test.espresso.matcher.ViewMatchers.*;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class StaffLiveTest {
    private void awaitText(int text) {
        long deadline=SystemClock.uptimeMillis()+20000;
        AssertionError last=null;
        do {
            try { onView(withText(text)).check(matches(isDisplayed())); return; }
            catch (AssertionError|androidx.test.espresso.NoMatchingViewException e) { last=new AssertionError(e); SystemClock.sleep(150); }
        } while(SystemClock.uptimeMillis()<deadline);
        throw last;
    }
    @Test public void loginDirectoryAndVerification() throws Exception {
        Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
        JsonObject config;
        try(Reader reader=new FileReader(new File(context.getCacheDir(),"receipt-config"))) { config=JsonParser.parseReader(reader).getAsJsonObject(); }
        RetrofitClient.clear();
        try(ActivityScenario<StaffLoginActivity> scenario=ActivityScenario.launch(StaffLoginActivity.class)) {
            onView(withHint(R.string.e3_username)).perform(replaceText(config.get("username").getAsString()));
            onView(withHint(R.string.e3_password)).perform(replaceText(config.get("password").getAsString()),androidx.test.espresso.action.ViewActions.closeSoftKeyboard());
            onView(withText(R.string.e3_login)).perform(click());
            awaitText(R.string.e3_manage);
            onView(withText(R.string.e3_manage)).perform(click());
            awaitText(R.string.e3_add);
            // Use the same Retrofit transport as B4 to create and verify a fictional entry.
            JsonObject body=JsonParser.parseString("{\"name\":\"Service fictif HTTPS\",\"serviceType\":\"TRANSPORT\",\"governorate\":\"TN-34\",\"cost\":\"FREE\",\"languages\":[\"French\"]}").getAsJsonObject();
            JsonObject item=ApiRepository.execute(ApiRepository.API.createOrganisation(body));
            String id=item.get("id").getAsString();
            JsonObject method=new JsonObject();method.addProperty("method","Partner confirmation");
            assertFalse(ApiRepository.execute(ApiRepository.API.verify(id,method)).get("verificationDue").getAsBoolean());
            onView(withText(R.string.e3_refresh)).perform(click());
            long limit=SystemClock.uptimeMillis()+20000;
            while(SystemClock.uptimeMillis()<limit) {
                try { onView(withText("Service fictif HTTPS")).check(matches(isDisplayed()));break; }
                catch (AssertionError|androidx.test.espresso.NoMatchingViewException e) { SystemClock.sleep(150); }
            }
            onView(withText("Service fictif HTTPS")).check(matches(isDisplayed()));
        }
        try(ActivityScenario<DirectoryActivity> directory=ActivityScenario.launch(DirectoryActivity.class)) {
            awaitText(R.string.e3_detail);
            onView(withText("Service fictif HTTPS")).check(matches(isDisplayed()));
            onView(withText(R.string.e3_detail)).perform(click());
            awaitText(R.string.e3_dial);
            onView(withText(R.string.e3_dial)).check(matches(org.hamcrest.Matchers.not(isEnabled())));
        }
        ApiRepository.execute(RetrofitClient.logout());
        assertEquals(401,ApiRepository.API.adminDirectory(0,false).execute().code());
        RetrofitClient.clear();
    }
}
