package tn.chifaa.staff;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** RFC 6238 SHA-1, 30-second counter, six digits. Secret stored as encrypted Base64. */
final class StaffTotp {
    static String code(byte[] key,long step) {
        try {
            Mac mac=Mac.getInstance("HmacSHA1"); mac.init(new SecretKeySpec(key,"HmacSHA1"));
            byte[] value=mac.doFinal(ByteBuffer.allocate(8).putLong(step).array());
            int offset=value[value.length-1]&15;
            int number=ByteBuffer.wrap(value,offset,4).getInt()&0x7fffffff;
            return String.format(java.util.Locale.ROOT,"%06d",number%1000000);
        } catch (java.security.GeneralSecurityException e) { throw new IllegalStateException(e); }
    }
    static long accept(String secret,String supplied,long seconds,long previous) {
        byte[] key=java.util.Base64.getDecoder().decode(secret);
        for(long step=seconds/30-1;step<=seconds/30+1;step++) {
            if(step>previous && MessageDigest.isEqual(code(key,step).getBytes(StandardCharsets.US_ASCII),
                supplied.getBytes(StandardCharsets.US_ASCII))) return step;
        }
        return -1;
    }
}
