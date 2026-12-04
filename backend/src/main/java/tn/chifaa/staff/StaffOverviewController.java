package tn.chifaa.staff;

import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.constraints.*;

@RestController
@RequestMapping("/api/admin")
public class StaffOverviewController {
    private final StaffAccess access;
    private final JdbcTemplate db;
    private final StaffAudit audit;
    public StaffOverviewController(StaffAccess access,JdbcTemplate db,StaffAudit audit) { this.access=access;this.db=db;this.audit=audit; }
    @GetMapping("/safety-events/statistics") @Transactional
    public Map<String,Object> safety() {
        String actor=access.require("Safety reviewer");
        audit.record(actor,"safety_events","queue","Read","Safety statistics");
        var output=new LinkedHashMap<String,Object>();
        for(String status:List.of("Open","In progress","Resolved","Closed")) {
            Long count=db.queryForObject("select count(distinct user_pid) from safety_events where event_status=?",Long.class,status);
            output.put(status,count>=5?db.queryForObject("select count(*) from safety_events where event_status=?",Long.class,status):null);
        }
        return output;
    }
    @GetMapping("/access-log") @Transactional
    public List<Map<String,Object>> log(@RequestParam(defaultValue="0") @Min(0) int offset,
        @RequestParam(defaultValue="50") @Min(1) @Max(100) int limit) {
        String actor=access.require("Data steward","Admin");
        audit.record(actor,"access_log","list","Read","Audit review");
        return db.queryForList("select log_id,staff_id,table_name,record_ref,action,accessed_at,purpose from access_log order by log_id desc limit ? offset ?",limit,offset);
    }
}
