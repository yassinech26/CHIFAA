package tn.chifaa.staff;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.Clock;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import tn.chifaa.auth.PhoneVault;
import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/api/staff")
public class StaffAuthentication {
    public record Credentials(@NotBlank @Size(max=100) String username,@NotBlank @Size(max=72) String password,
        @Pattern(regexp="[0-9]{6}") String otp) {}
    private final JdbcTemplate db;
    private final StaffSessions sessions;
    private final StaffAudit audit;
    private final Clock clock;
    private final PhoneVault vault;
    private final BCryptPasswordEncoder encoder=new BCryptPasswordEncoder();
    private final String missing=encoder.encode(UUID.randomUUID().toString());
    private long minute;
    private int attempts;
    public StaffAuthentication(JdbcTemplate db,StaffSessions sessions,StaffAudit audit,Clock clock,PhoneVault vault) {
        this.db=db;this.sessions=sessions;this.audit=audit;this.clock=clock;this.vault=vault;
    }
    @PostMapping("/login") @Transactional
    public synchronized StaffSessions.Login login(@Valid @RequestBody Credentials credentials) {
        long current=clock.instant().getEpochSecond()/60;
        if (minute!=current) { minute=current; attempts=0; }
        if (++attempts>60) throw new ResponseStatusException(TOO_MANY_REQUESTS);
        var accounts=db.queryForList("select * from staff where login=? for update",credentials.username());
        var account=accounts.isEmpty()?Map.<String,Object>of():accounts.get(0);
        String hash=(String)account.getOrDefault("password_hash",missing);
        if (!hash.startsWith("$2")) hash=missing;
        boolean valid=credentials.password().getBytes(java.nio.charset.StandardCharsets.UTF_8).length<=72
            && encoder.matches(credentials.password(),hash);
        if (!valid || !Boolean.TRUE.equals(account.get("active"))) throw new ResponseStatusException(UNAUTHORIZED);
        String id=(String)account.get("staff_id");
        if (Boolean.TRUE.equals(account.get("mfa_enabled"))) {
            byte[] sealed=(byte[])account.get("totp_secret_enc");
            if (sealed==null || credentials.otp()==null) throw new ResponseStatusException(UNAUTHORIZED);
            long step=StaffTotp.accept(vault.decrypt(sealed),credentials.otp(),clock.instant().getEpochSecond(),
                account.get("last_totp_step")==null?-1:((Number)account.get("last_totp_step")).longValue());
            if (step<0) throw new ResponseStatusException(UNAUTHORIZED);
            db.update("update staff set last_totp_step=? where staff_id=?",step,id);
        }
        audit.record(id,"staff",id,"Login","Staff authentication");
        return sessions.issue(id,(String)account.get("role"),(String)account.get("password_hash"));
    }
    @PostMapping("/logout") @ResponseStatus(NO_CONTENT)
    public void logout(@RequestHeader("Authorization") String header) {
        if (header.startsWith("Bearer ")) sessions.revoke(header.substring(7));
    }
}
