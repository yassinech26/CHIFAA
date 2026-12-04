package tn.chifaa.staff;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class StaffTotpTest {
    @Test void rfcVectorAndReplayWindow() {
        byte[] key="12345678901234567890".getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        assertEquals("287082",StaffTotp.code(key,59/30));
        String secret=java.util.Base64.getEncoder().encodeToString(key);
        assertEquals(1,StaffTotp.accept(secret,"287082",59,-1));
        assertEquals(-1,StaffTotp.accept(secret,"287082",59,1));
        assertEquals(-1,StaffTotp.accept(secret,"287082",300,-1));
    }
}
