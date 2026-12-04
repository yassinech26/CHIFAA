package com.example.chifaaapp.local;

import com.example.chifaaapp.BuildConfig;
import java.util.concurrent.TimeUnit;
import okhttp3.OkHttpClient;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public final class RetrofitClient {
    private static volatile String token;
    private static volatile String role;
    private static volatile long generation;
    private static final Retrofit RETROFIT = new Retrofit.Builder().baseUrl(BuildConfig.PATIENT_API.substring(0, BuildConfig.PATIENT_API.length()-4))
            .client(new OkHttpClient.Builder().followRedirects(false).callTimeout(15, TimeUnit.SECONDS).addInterceptor(chain -> {
                var request = chain.request();
                String current = token;
                if (current != null && request.header("Authorization")==null)
                    request = request.newBuilder().header("Authorization", "Bearer " + current).build();
                var response=chain.proceed(request);
                if(response.code()==401 && current!=null && ("Bearer "+current).equals(request.header("Authorization"))) revoke(current);
                return response;
            }).build()).addConverterFactory(GsonConverterFactory.create()).build();
    public static final ChifaaApi API = create(ChifaaApi.class);

    private RetrofitClient() {}
    public static <T> T create(Class<T> service) { return RETROFIT.create(service); }
    public static String role() { return role; }
    public static String baseUrl() { return BuildConfig.PATIENT_API.substring(0, BuildConfig.PATIENT_API.length()-4); }
    public static long generation() { return generation; }
    public static synchronized retrofit2.Call<Void> logout() {
        var call=API.logout("Bearer "+token);
        clear();
        return call;
    }
    public static synchronized void save(String accessToken, String newRole) { token = accessToken; role = newRole; generation++; }
    private static synchronized void revoke(String denied) { if(denied.equals(token)) clear(); }
    public static synchronized void clear() { role = null; token = null; generation++; com.example.chifaaapp.safety.SafetySession.close(); }
}
