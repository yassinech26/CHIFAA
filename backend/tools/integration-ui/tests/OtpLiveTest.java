package com.example.chifaaapp.patient;

import android.content.Context;
import android.os.SystemClock;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.chifaaapp.R;
import com.example.chifaaapp.knowledge.KnowledgeSession;
import com.google.gson.JsonParser;
import java.io.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.pressBack;
import static androidx.test.espresso.action.ViewActions.*;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.*;
import static org.junit.Assert.*;

/** Real transport: only OTP delivery is replaced with a private device fixture. */
@RunWith(AndroidJUnit4.class)
public class OtpLiveTest {
    private void await(org.hamcrest.Matcher<android.view.View> matcher) {
        long end=SystemClock.uptimeMillis()+20000;
        AssertionError last=null;
        do {
            try { onView(matcher).check(matches(isDisplayed()));return; }
            catch(AssertionError|androidx.test.espresso.NoMatchingViewException e) { last=new AssertionError(e);SystemClock.sleep(150); }
        } while(SystemClock.uptimeMillis()<end);
        throw last;
    }
    private void press(int id) { onView(withId(id)).perform(scrollTo(),click()); }
    @Test public void otpToKnowledgeChatAndConsentWithdrawal() throws Exception {
        Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
        String phone;
        try(Reader r=new FileReader(new File(context.getCacheDir(),"receipt-config"))) {
            phone=JsonParser.parseReader(r).getAsJsonObject().get("phone").getAsString();
        }
        PatientRepository repository=PatientRepository.INSTANCE;
        repository.close();
        try(ActivityScenario<LoginActivity> screen=ActivityScenario.launch(LoginActivity.class)) {
            onView(withId(R.id.phone)).perform(replaceText(phone),closeSoftKeyboard());
            press(R.id.send_code);
            await(withId(R.id.otp_code));
            String code;
            try(BufferedReader r=new BufferedReader(new FileReader(new File(context.getCacheDir(),"receipt-otp")))) { code=r.readLine(); }
            onView(withId(R.id.otp_code)).perform(replaceText(code),closeSoftKeyboard());
            press(R.id.verify);
            await(withId(R.id.open_library));
            assertNotNull(KnowledgeSession.authenticatedClient());
            assertNotNull(repository.session().userPid);
            press(R.id.open_library);
            await(withText("Guide Alpha"));
            pressBack();
            press(R.id.open_chat);
            await(withText(R.string.chat_empty));
            onView(withId(R.id.chat_new)).perform(click());
            await(withText(R.string.chat_first));
            pressBack();
            pressBack();
            // Change consent through E1's real Retrofit route, then re-enter both modules.
            var response=repository.api.change(new Models.Change("Health data",false)).execute();
            if(response.errorBody()!=null) response.errorBody().close();
            assertEquals(200,response.code());
            press(R.id.open_chat);
            await(withText(R.string.chat_consent));
            pressBack();
            press(R.id.open_library);
            await(withText("Guide Alpha"));
        } finally { repository.close(); }
    }
}
