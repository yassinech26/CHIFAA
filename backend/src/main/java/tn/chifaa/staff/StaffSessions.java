package tn.chifaa.staff;

import java.time.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.security.SecureRandom;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class StaffSessions {
    public record Ticket(String staffId,String role,Instant expiresAt,String passwordHash) {}
    public record Login(String token,String staffId,String role,Instant expiresAt) {}
    private final Map<String,Ticket> tokens=new ConcurrentHashMap<>();
    private final SecureRandom random=new SecureRandom();
    private final Clock clock;
    private final JdbcTemplate db;
    public StaffSessions(Clock clock,JdbcTemplate db) { this.clock=clock; this.db=db; }
    public synchronized Login issue(String id,String role,String passwordHash) {
        tokens.entrySet().removeIf(x->!x.getValue().expiresAt().isAfter(clock.instant()));
        if (tokens.size()>=1000) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.TOO_MANY_REQUESTS);
        byte[] bytes=new byte[32]; random.nextBytes(bytes);
        String token=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        var ticket=new Ticket(id,role,clock.instant().plusSeconds(1800),passwordHash);
        tokens.put(token,ticket);
        return new Login(token,id,role,ticket.expiresAt());
    }
    public Ticket resolve(String token) {
        Ticket ticket=tokens.get(token);
        if (ticket==null) return null;
        boolean active=ticket.expiresAt().isAfter(clock.instant()) && Boolean.TRUE.equals(db.queryForObject(
            "select exists(select 1 from staff where staff_id=? and active and role=? and password_hash=?)",
            Boolean.class,ticket.staffId(),ticket.role(),ticket.passwordHash()));
        if (!active) { tokens.remove(token); return null; }
        return ticket;
    }
    public void revoke(String token) { tokens.remove(token); }
}
