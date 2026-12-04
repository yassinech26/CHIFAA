package tn.chifaa.staff;

import com.fasterxml.jackson.databind.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import tn.chifaa.PostgresJwtTest;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@TestPropertySource(properties="spring.flyway.locations=classpath:db/migration")
class StaffIntegrationTest extends PostgresJwtTest {
    @Autowired JdbcTemplate db;
    @Autowired ObjectMapper json;
    @Autowired tn.chifaa.auth.PhoneVault vault;
    private String password;
    @BeforeEach void seed() {
        password=java.util.UUID.randomUUID().toString();
        db.update("delete from access_log"); db.update("delete from staff");
        for(String[] row:new String[][]{{"CT-01","Content team"},{"SR-01","Safety reviewer"},{"CR-01","Clinical reviewer"},{"AD-01","Admin"},{"DS-01","Data steward"}})
            db.update("insert into staff(staff_id,login,role,password_hash,mfa_enabled) values (?,?,?,?,false)",row[0],row[0],row[1],new BCryptPasswordEncoder().encode(password));
    }
    String login(String id) throws Exception {
        return "Bearer "+json.readTree(mvc.perform(post("/api/staff/login").contentType("application/json")
            .content(json.writeValueAsString(java.util.Map.of("username",id,"password",password))))
            .andExpect(status().isOk()).andExpect(jsonPath("staffId").value(id)).andReturn().getResponse().getContentAsString()).path("token").asText();
    }
    @Test void directoryCrudRbacAuditAndPublicAccess() throws Exception {
        String ct=login("CT-01"), sr=login("SR-01");
        String body="""
            {"name":"Service fictif intégration","serviceType":"TRANSPORT","governorate":"TN-34","cost":"FREE","languages":["French"]}
            """;
        mvc.perform(post("/api/admin/organisations").contentType("application/json").content(body)).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/admin/organisations").header("Authorization",sr).contentType("application/json").content(body)).andExpect(status().isForbidden());
        String id=json.readTree(mvc.perform(post("/api/admin/organisations").header("Authorization",ct).contentType("application/json").content(body))
            .andExpect(status().isCreated()).andExpect(jsonPath("verificationDue").value(true)).andReturn().getResponse().getContentAsString()).path("id").asText();
        mvc.perform(get("/api/organisations").param("q","fictif").param("category","TRANSPORT").param("governorate","TN-34"))
            .andExpect(status().isOk()).andExpect(jsonPath("items[0].id").value(id));
        mvc.perform(patch("/api/admin/organisations/"+id).header("Authorization",ct).contentType("application/json").content(body.replace("intégration","modifié")))
            .andExpect(status().isOk()).andExpect(jsonPath("name").value("Service fictif modifié"));
        mvc.perform(post("/api/admin/organisations/"+id+"/verify").header("Authorization",ct).contentType("application/json").content("{\"method\":\"Partner confirmation\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("verificationDue").value(false));
        mvc.perform(get("/api/organisations/"+id)).andExpect(status().isOk());
        mvc.perform(get("/api/admin/organisations").header("Authorization",sr)).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/access-log").header("Authorization",ct)).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/access-log").header("Authorization",login("DS-01"))).andExpect(status().isOk());
        assertEquals(3,db.queryForObject("select count(*) from access_log where record_ref=?",Integer.class,id));
        db.update("delete from organisations where org_id=?",id);
    }
    @Test void staffSessionsRespectLogoutDeactivationAndPatientSeparation() throws Exception {
        String ct=login("CT-01");
        mvc.perform(get("/api/admin/kb").header("Authorization",ct)).andExpect(status().isOk());
        mvc.perform(get("/api/admin/safety-events").header("Authorization",ct)).andExpect(status().isForbidden());
        mvc.perform(get("/api/kb").header("Authorization",ct)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/organisations").header("Authorization",patientBearer(patient(true)))).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/staff/logout").header("Authorization",ct)).andExpect(status().isNoContent());
        mvc.perform(get("/api/admin/kb").header("Authorization",ct)).andExpect(status().isUnauthorized());
        String fresh=login("CT-01"); db.update("update staff set active=false where staff_id='CT-01'");
        mvc.perform(get("/api/admin/kb").header("Authorization",fresh)).andExpect(status().isUnauthorized());
    }
    @Test void clinicalAndSafetyRolesUseTheSameStaffLogin() throws Exception {
        mvc.perform(get("/api/admin/kb").header("Authorization",login("CR-01"))).andExpect(status().isOk());
        String sr=login("SR-01");
        mvc.perform(get("/api/admin/safety-events").header("Authorization",sr)).andExpect(status().isOk());
        mvc.perform(get("/api/admin/safety-events/statistics").header("Authorization",sr))
            .andExpect(status().isOk()).andExpect(jsonPath("Open").isEmpty());
        mvc.perform(get("/api/admin/safety-events").header("Authorization",login("AD-01"))).andExpect(status().isForbidden());
    }
    @Test void healthWithdrawalBlocksM5AndKeepsM4AndPublicDirectoryAvailable() throws Exception {
        var pid=patient(true); String token=patientBearer(pid);
        mvc.perform(get("/api/chat/sessions").header("Authorization",token)).andExpect(status().isOk());
        mvc.perform(put("/api/consents").header("Authorization",token).contentType("application/json")
            .content("{\"purpose\":\"Health data\",\"version\":\"v1.0\",\"given\":false}")).andExpect(status().isOk());
        mvc.perform(get("/api/chat/sessions").header("Authorization",token)).andExpect(status().isForbidden());
        mvc.perform(get("/api/kb").header("Authorization",token)).andExpect(status().isOk());
        mvc.perform(get("/api/organisations").header("Authorization",token)).andExpect(status().isOk());
    }
    @Test void mfaRequiredAndCodeCannotBeReplayed() throws Exception {
        byte[] secret="12345678901234567890".getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        db.update("update staff set mfa_enabled=true,totp_secret_enc=? where staff_id='CT-01'",vault.encrypt(java.util.Base64.getEncoder().encodeToString(secret)));
        mvc.perform(post("/api/staff/login").contentType("application/json").content(json.writeValueAsString(java.util.Map.of("username","CT-01","password",password))))
            .andExpect(status().isUnauthorized());
        String otp=StaffTotp.code(secret,java.time.Instant.now().getEpochSecond()/30);
        String body=json.writeValueAsString(java.util.Map.of("username","CT-01","password",password,"otp",otp));
        mvc.perform(post("/api/staff/login").contentType("application/json").content(body)).andExpect(status().isOk());
        mvc.perform(post("/api/staff/login").contentType("application/json").content(body)).andExpect(status().isUnauthorized());
    }
    @Test void invalidCredentialsAndInvalidDirectoryValuesAreRejected() throws Exception {
        mvc.perform(post("/api/staff/login").contentType("application/json").content("{\"username\":\"missing\",\"password\":\"invalid\"}"))
            .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/organisations").param("category","INVALID")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/admin/access-log").header("Authorization",login("DS-01")).param("limit","101")).andExpect(status().isBadRequest());
    }
}
