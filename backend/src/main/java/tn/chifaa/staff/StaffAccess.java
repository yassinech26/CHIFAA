package tn.chifaa.staff;

import java.util.Arrays;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.FORBIDDEN;

@Component
public class StaffAccess {
    private final JdbcTemplate db;
    public StaffAccess(JdbcTemplate db) { this.db=db; }
    public String require(String... roles) {
        var authentication=SecurityContextHolder.getContext().getAuthentication();
        if (authentication==null) throw new ResponseStatusException(FORBIDDEN);
        String id=authentication.getName();
        var actual=db.queryForList("select role from staff where staff_id=? and active",String.class,id);
        if (actual.size()!=1 || !Arrays.asList(roles).contains(actual.get(0))) throw new ResponseStatusException(FORBIDDEN);
        return id;
    }
}
