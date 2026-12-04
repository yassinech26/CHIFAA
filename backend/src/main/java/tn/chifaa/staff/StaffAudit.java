package tn.chifaa.staff;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class StaffAudit {
    private final JdbcTemplate db;
    public StaffAudit(JdbcTemplate db) { this.db=db; }
    public void record(String actor,String action,String resource) {
        record(actor,"organisations",resource,action,"Directory administration");
    }
    public void record(String actor,String table,String resource,String action,String purpose) {
        db.update("insert into access_log(staff_id,table_name,record_ref,action,purpose) values (?,?,?,?,?)",
            actor,table,resource,action,purpose);
    }
}
