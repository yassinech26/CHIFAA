import java.util.HashMap;
import org.flywaydb.core.Flyway;
import org.postgresql.ds.PGSimpleDataSource;
/** Isolated laboratory migration; catalogue placeholders are never official values. */
public class ArchiveFlyway {
    public static void main(String[] args) {
        var db=new PGSimpleDataSource();
        db.setURL("jdbc:postgresql://127.0.0.1:"+System.getenv("PGPORT")+"/candidate");
        db.setUser(System.getenv("PGUSER")); db.setPassword(System.getenv("PGPASSWORD"));
        var placeholders=new HashMap<String,String>();
        for(int i=1;i<=5;i++) placeholders.put("at044Source"+i,"TEST_SOURCE_"+i);
        for(int i=1;i<=7;i++) placeholders.put("at022Type"+i,"TEST_TRIGGER_"+i);
        var flyway=Flyway.configure().dataSource(db).locations("filesystem:"+args[0]).placeholders(placeholders).load();
        flyway.migrate(); flyway.validate();
    }
}
