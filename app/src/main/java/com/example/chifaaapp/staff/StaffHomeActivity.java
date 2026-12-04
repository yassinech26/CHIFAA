package com.example.chifaaapp.staff;

import android.os.Bundle;
import android.view.WindowManager;
import com.example.chifaaapp.R;
import com.example.chifaaapp.local.*;
import com.example.chifaaapp.safety.*;
import com.google.gson.*;

public class StaffHomeActivity extends LocalActivity {
    @Override protected int title() { return R.string.e3_staff; }
    @Override protected void setup(Bundle state) {
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        String role=RetrofitClient.role();
        if(role==null || !SafetySession.isOpen()) { open(StaffLoginActivity.class); finish(); return; }
        if("Content team".equals(role)||"Admin".equals(role)) {
            button(ui.header,R.string.e3_manage,()->open(com.example.chifaaapp.admin.directory.AdminDirectoryActivity.class));
            button(ui.header,R.string.staff_directory_stats,()->model.run(()->ApiRepository.execute(ApiRepository.API.directoryStats())));
        }
        if("Content team".equals(role)||"Clinical reviewer".equals(role))
            button(ui.header,R.string.b2_list,()->open(com.example.chifaaapp.clinicalreview.ContentListActivity.class));
        if("Safety reviewer".equals(role)) {
            button(ui.header,R.string.b3_queue,()->open(SafetyQueueActivity.class));
            button(ui.header,R.string.staff_safety_stats,()->model.run(()->ApiRepository.execute(ApiRepository.API.safetyStats())));
        }
        if("Data steward".equals(role)||"Admin".equals(role))
            button(ui.header,R.string.staff_audit,()->model.run(()->ApiRepository.execute(ApiRepository.API.audit(0,50))));
        button(ui.footer,R.string.e3_logout,()-> {
            var call=RetrofitClient.logout();
            // The captured token is revoked even after the local session is cleared.
            call.enqueue(new retrofit2.Callback<Void>() {
                public void onResponse(retrofit2.Call<Void> c,retrofit2.Response<Void> r) {}
                public void onFailure(retrofit2.Call<Void> c,Throwable t) {}
            });
            finish();
        });
    }
    @Override protected void onResume() {
        super.onResume();
        if(RetrofitClient.role()==null || !SafetySession.isOpen()) finish();
    }
    @Override protected void onResult(Object result) {
        if(result instanceof JsonArray) {
            JsonArray records=(JsonArray)result;
            single(card->{
                text(card,getString(R.string.staff_audit_recent),true);
                for(JsonElement record:records) {
                    JsonObject row=record.getAsJsonObject();
                    text(card,ApiRepository.value(row,"staff_id")+" · "+ApiRepository.value(row,"action")+" · "+
                        ApiRepository.value(row,"table_name")+" · "+ApiRepository.value(row,"record_ref")+" · "+
                        ApiRepository.value(row,"accessed_at"),false);
                }
            });
        } else {
            JsonObject stats=(JsonObject)result;
            single(card->{
                for(var item:stats.entrySet()) {
                    int label;
                    switch(item.getKey()) {
                        case "organisations": label=R.string.e3_directory; break;
                        case "due": label=R.string.e3_due; break;
                        case "Open": label=R.string.staff_open; break;
                        case "In progress": label=R.string.staff_progress; break;
                        case "Resolved": label=R.string.staff_resolved; break;
                        default: label=R.string.staff_closed;
                    }
                    text(card,getString(label)+" : "+(item.getValue().isJsonNull()?getString(R.string.staff_small_group):item.getValue().getAsString()),false);
                }
            });
        }
    }
}
