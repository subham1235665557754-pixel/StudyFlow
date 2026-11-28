package com.studyfalcon.admin;

import android.util.Base64;

import java.security.SecureRandom;
import java.util.Arrays;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

// Real encryption for links stored in Firebase: AES-256-GCM, key = PBKDF2-HMAC-SHA1("Megatron Fog" secret).
// Stored form:  enc2:<base64url( iv(12 bytes) + ciphertext + tag )>
// The same format is read/written by the Store app, the Admin app and the web AdminPanel.
final class Crypt {

    static final String PFX = "enc2:";
    private static final byte[] SALT = {'M', 'e', 'g', 'a', 't', 'r', 'o', 'n', 'F', 'o', 'g', '/', 'l', 'i', 'n', 'k', 's', '/', 'v', '2'};
    private static final int ITER = 20000;
    private static final SecureRandom RNG = new SecureRandom();

    private static byte[] cachedPw;
    private static SecretKeySpec cachedKey;

    private static synchronized SecretKeySpec key(byte[] pw) throws Exception {
        if (cachedKey != null && Arrays.equals(pw, cachedPw)) return cachedKey;
        cachedKey = new SecretKeySpec(pbkdf2(pw, SALT, ITER, 32), "AES");
        cachedPw = pw.clone();
        return cachedKey;
    }

    // PBKDF2-HMAC-SHA1 written out by hand so it behaves the same on every Android version
    private static byte[] pbkdf2(byte[] pw, byte[] salt, int iter, int len) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA1");
        mac.init(new SecretKeySpec(pw, "HmacSHA1"));
        int hLen = 20, blocks = (len + hLen - 1) / hLen;
        byte[] out = new byte[len];
        for (int b = 1; b <= blocks; b++) {
            byte[] first = new byte[salt.length + 4];
            System.arraycopy(salt, 0, first, 0, salt.length);
            first[salt.length] = (byte) (b >>> 24);
            first[salt.length + 1] = (byte) (b >>> 16);
            first[salt.length + 2] = (byte) (b >>> 8);
            first[salt.length + 3] = (byte) b;
            byte[] u = mac.doFinal(first);
            byte[] t = u.clone();
            for (int i = 1; i < iter; i++) {
                u = mac.doFinal(u);
                for (int j = 0; j < t.length; j++) t[j] ^= u[j];
            }
            int off = (b - 1) * hLen;
            System.arraycopy(t, 0, out, off, Math.min(hLen, len - off));
        }
        return out;
    }

    static String encrypt(byte[] pw, String plain) throws Exception {
        byte[] iv = new byte[12];
        RNG.nextBytes(iv);
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE, key(pw), new GCMParameterSpec(128, iv));
        byte[] ct = c.doFinal(plain.getBytes("UTF-8"));
        byte[] all = new byte[12 + ct.length];
        System.arraycopy(iv, 0, all, 0, 12);
        System.arraycopy(ct, 0, all, 12, ct.length);
        return PFX + Base64.encodeToString(all, Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING);
    }

    // s = full text starting with "enc2:"
    static String decrypt(byte[] pw, String s) throws Exception {
        byte[] all = Base64.decode(s.substring(PFX.length()), Base64.URL_SAFE | Base64.NO_WRAP);
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE, key(pw), new GCMParameterSpec(128, Arrays.copyOfRange(all, 0, 12)));
        return new String(c.doFinal(all, 12, all.length - 12), "UTF-8");
    }
}
