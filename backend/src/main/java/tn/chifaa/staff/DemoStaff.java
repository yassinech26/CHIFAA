package tn.chifaa.staff;
import org.springframework.context.annotation.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@Configuration @Profile("demo-seed")
class DemoStaff {
    @Bean ApplicationRunner staffDemo(JdbcTemplate db,@Value("${CHIFAA_DEMO_STAFF_PASSWORD:}") String password) {
        return args->{
            if(password.isEmpty()) return;
            if(password.length()<12 || password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72)
                throw new IllegalArgumentException("Demo staff password must contain at least 12 characters and at most 72 UTF-8 bytes");
            String hash=new BCryptPasswordEncoder().encode(password);
            for(String[] account:new String[][]{{"CT-DEMO","Content team"},{"CR-DEMO","Clinical reviewer"},
                {"SR-DEMO","Safety reviewer"},{"DS-DEMO","Data steward"},{"AD-DEMO","Admin"}})
                db.update("insert into staff(staff_id,login,password_hash,role,mfa_enabled) values (?,?,?,?,false) on conflict(staff_id) do nothing",
                    account[0],account[0],hash,account[1]);
        };
    }
}
