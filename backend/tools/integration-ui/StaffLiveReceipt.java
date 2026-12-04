package tn.chifaa;

import java.nio.file.*;
import java.util.*;
import java.io.*;
import org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/** Real HTTPS/Retrofit staff login and directory smoke test on an isolated backend. */
public class StaffLiveReceipt extends DeviceCheck {
    @org.springframework.boot.test.context.TestConfiguration(proxyBeanMethods=false)
    static class OtpConfiguration {
        @org.springframework.context.annotation.Bean @org.springframework.context.annotation.Primary
        DeviceDelivery receiptDelivery() { return new DeviceDelivery(); }
    }
    static class DeviceDelivery implements tn.chifaa.auth.OtpDelivery {
        java.util.function.Consumer<String> sink;
        public void send(UUID challenge,String code) { sink.accept(code); }
    }
    @Override protected Set<Class<?>> extraSources() { return Set.of(OtpConfiguration.class); }
    private final String bridge,serial;
    private final Path root=Path.of("backend/target/integration-ui").toAbsolutePath();
    StaffLiveReceipt(String bridge,String serial) { super(bridge,serial);this.bridge=bridge;this.serial=serial; }
    void command(String... args)throws Exception {
        var values=new ArrayList<>(List.of(bridge,"-s",serial));values.addAll(List.of(args));
        var p=new ProcessBuilder(values).redirectErrorStream(true).start();
        String output=new String(p.getInputStream().readAllBytes(),java.nio.charset.StandardCharsets.UTF_8);
        if(p.waitFor()!=0) throw new IOException("ADB failed: "+args[0]);
    }
    @Override protected void exercise(ServletWebServerApplicationContext ctx,JdbcTemplate db,String url,String certificate)throws Exception {
        String password=UUID.randomUUID().toString();
        db.update("insert into staff(staff_id,login,password_hash,role,mfa_enabled) values ('CT-LIVE','CT-LIVE',?,'Content team',false)",new BCryptPasswordEncoder().encode(password));
        // Copy the normal debug resources once into the test overlay, then replace
        // only its TLS configuration. Adding a second same-priority resource
        // directory would produce duplicates; dropping debug resources loses layouts.
        Path debugResources=Path.of("app/src/debug/res");
        try(var files=Files.walk(debugResources)) {
            for(Path file:files.filter(Files::isRegularFile).toList()) {
                Path target=root.resolve("res").resolve(debugResources.relativize(file));
                Files.createDirectories(target.getParent());
                Files.copy(file,target,StandardCopyOption.REPLACE_EXISTING);
            }
        }
        Files.createDirectories(root.resolve("res/raw")); Files.createDirectories(root.resolve("res/xml"));
        Files.writeString(root.resolve("res/raw/receipt_tls.pem"),certificate);
        Files.writeString(root.resolve("res/xml/patient_debug_tls.xml"),"<network-security-config><domain-config><domain>localhost</domain><trust-anchors><certificates src=\"@raw/receipt_tls\"/></trust-anchors></domain-config></network-security-config>");
        String base=root.toString().replace('\\','/');
        String testSource=Path.of("backend/tools/integration-ui/tests").toAbsolutePath().toString().replace('\\','/');
        Files.writeString(root.resolve("receipt.gradle"),"allprojects { afterEvaluate { p -> if (p.path == ':app') { p.layout.buildDirectory.set(p.file('"+base+"/build')); p.android.sourceSets.debug.res.setSrcDirs(['"+base+"/res']); p.android.sourceSets.androidTest.java.srcDir('"+testSource+"') } } }");
        var build=new ProcessBuilder("cmd.exe","/c","gradlew.bat","--offline","--console=plain","-I",root.resolve("receipt.gradle").toString(),"-PchifaaApi="+url+"api/",":app:assembleDebug",":app:assembleDebugAndroidTest").inheritIO();
        if(build.start().waitFor()!=0) throw new IOException("Live APK build failed");
        for(String apk:List.of("debug/app-debug.apk","androidTest/debug/app-debug-androidTest.apk"))
            command("install","-r","-t",root.resolve("build/outputs/apk/"+apk).toString());
        instrument(Map.of("username","CT-LIVE","password",password),"cache/receipt-config","staffLive","staff.StaffLiveTest#loginDirectoryAndVerification");
        if(db.queryForObject("select count(*) from organisations where org_name='Service fictif HTTPS' and verified_date is not null",Integer.class)!=1)
            throw new AssertionError("Directory record not verified");
        if(db.queryForObject("select count(*) from access_log where staff_id='CT-LIVE'",Integer.class)<3)
            throw new AssertionError("Missing authentication/directory audit");
        System.out.println("Staff login, directory and audit verified over HTTPS/Retrofit on emulator");
        new org.springframework.jdbc.datasource.init.ResourceDatabasePopulator(
            new org.springframework.core.io.ClassPathResource("knowledge-api-fixtures.sql")).execute(db.getDataSource());
        ctx.getBean(DeviceDelivery.class).sink=code->{
            try { writeDeviceFile("cache/receipt-otp",code); }
            catch(Exception e) { throw new IllegalStateException("Cannot deliver temporary OTP",e); }
        };
        try {
            instrument(Map.of("phone","+12025550100"),"cache/receipt-config","otpLive",
                "patient.OtpLiveTest#otpToKnowledgeChatAndConsentWithdrawal");
            if(db.queryForObject("select count(*) from chat_sessions",Integer.class)!=1)
                throw new AssertionError("OTP UI conversation missing");
            System.out.println("OTP screen, M4/M5 navigation and health withdrawal verified over HTTPS");
        } finally { removeDeviceFile("cache/receipt-otp"); }
    }
    public static void main(String[] args)throws Exception {
        System.setProperty("spring.profiles.active","demo-seed");
        System.setProperty("chifaa.chat.kb-version","KB-20261124");
        new StaffLiveReceipt(args[0],args[1]).run();
    }
}
