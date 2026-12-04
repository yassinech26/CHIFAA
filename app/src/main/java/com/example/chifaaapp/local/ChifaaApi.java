package com.example.chifaaapp.local;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import retrofit2.Call;
import retrofit2.http.*;

public interface ChifaaApi extends com.example.chifaaapp.directory.DirectoryApiService {
    @GET("api/admin/access-log") Call<JsonArray> audit(@Query("offset") int offset,@Query("limit") int limit);
    @POST("api/staff/login") Call<JsonObject> login(@Body JsonObject body);
    @POST("api/staff/logout") Call<Void> logout(@Header("Authorization") String authorization);
    @GET("api/admin/organisations") Call<JsonObject> adminDirectory(@Query("page") int page, @Query("stale") boolean stale);
    @GET("api/admin/organisations/statistics") Call<JsonObject> directoryStats();
    @GET("api/admin/safety-events/statistics") Call<JsonObject> safetyStats();
    @POST("api/admin/organisations") Call<JsonObject> createOrganisation(@Body JsonObject body);
    @PATCH("api/admin/organisations/{id}") Call<JsonObject> updateOrganisation(@Path("id") String id, @Body JsonObject body);
    @POST("api/admin/organisations/{id}/verify") Call<JsonObject> verify(@Path("id") String id, @Body JsonObject body);
}
