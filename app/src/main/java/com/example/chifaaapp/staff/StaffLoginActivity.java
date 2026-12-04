package com.example.chifaaapp.staff;

import android.os.Bundle;
import android.text.InputType;
import android.view.WindowManager;
import android.widget.EditText;
import com.example.chifaaapp.*;
import com.example.chifaaapp.local.*;
import com.example.chifaaapp.safety.SafetySession;
import com.google.gson.JsonObject;

public class StaffLoginActivity extends LocalActivity {
    private EditText username,password,otp;
    @Override protected int title() { return R.string.e3_staff; }
    @Override protected void setup(Bundle state) {
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        username=input(ui.header,R.string.e3_username,InputType.TYPE_CLASS_TEXT,"");
        password=input(ui.header,R.string.e3_password,InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD,"");
        otp=input(ui.header,R.string.staff_otp,InputType.TYPE_CLASS_NUMBER,"");
        password.setSaveEnabled(false); otp.setSaveEnabled(false);
        button(ui.footer,R.string.e3_login,()-> {
            JsonObject body=new JsonObject();
            body.addProperty("username",username.getText().toString().trim());
            body.addProperty("password",password.getText().toString());
            if(otp.length()>0) body.addProperty("otp",otp.getText().toString());
            password.setText(""); otp.setText("");
            model.run(()->ApiRepository.execute(ApiRepository.API.login(body)));
        });
    }
    @Override protected void onResult(Object result) {
        JsonObject response=(JsonObject)result;
        String token=response.get("token").getAsString(), role=response.get("role").getAsString();
        RetrofitClient.save(token,role);
        SafetySession.open(RetrofitClient.baseUrl(),token,role);
        open(StaffHomeActivity.class);
        finish();
    }
}
