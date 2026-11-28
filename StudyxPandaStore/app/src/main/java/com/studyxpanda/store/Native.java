package com.studyxpanda.store;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.os.Build;

import java.security.MessageDigest;

// Bridge to the small C++ library (app/src/main/cpp/native-lib.cpp)
public class Native {

    static boolean loaded = false;

    static {
        try {
            System.loadLibrary("rpguard");
            loaded = true;
        } catch (Throwable t) {
            loaded = false;
        }
    }

    static native byte[] key();

    static native boolean sigOk(String sha256Hex);

    static native boolean sigConfigured();

    // The scrambling key (empty if the native library could not load on this phone)
    // same scrambled bytes as native-lib.cpp (kept in sync by tools/make_native_key.py)
    private static final int[] ENC = {0x08, 0x20, 0x22, 0x21, 0x3F, 0x2E, 0xCC, 0xDB, 0xC0, 0xD0, 0xED, 0xE2, 0x83, 0xDE, 0xD9, 0xBA};

    private static byte[] javaKey() {
        byte[] k = new byte[ENC.length];
        for (int i = 0; i < k.length; i++) k[i] = (byte) (ENC[i] ^ ((0x5A + i * 7) & 0xFF));
        return k;
    }

    public static byte[] keyBytes() {
        if (loaded) {
            try {
                byte[] k = key();
                if (k != null && k.length > 0) return k;
            } catch (Throwable t) {
                // fall through to the Java copy
            }
        }
        return javaKey(); // never leave the app without a working key
    }

    // SHA-256 of this APK's signing certificate (hex)
    @SuppressWarnings("deprecation")
    public static String signatureHex(Context c) {
        try {
            Signature[] sigs;
            if (Build.VERSION.SDK_INT >= 28) {
                PackageInfo pi = c.getPackageManager().getPackageInfo(c.getPackageName(), PackageManager.GET_SIGNING_CERTIFICATES);
                sigs = pi.signingInfo.getApkContentsSigners();
            } else {
                PackageInfo pi = c.getPackageManager().getPackageInfo(c.getPackageName(), PackageManager.GET_SIGNATURES);
                sigs = pi.signatures;
            }
            if (sigs == null || sigs.length == 0) return "";
            byte[] d = MessageDigest.getInstance("SHA-256").digest(sigs[0].toByteArray());
            StringBuilder sb = new StringBuilder();
            for (byte x : d) sb.append(String.format("%02x", x));
            return sb.toString();
        } catch (Throwable t) {
            return "";
        }
    }

    // true = fine to run. false = APK was re-signed / modified by someone else.
    public static boolean verify(Context c) {
        if (!loaded) return true; // never lock out a phone just because the library could not load
        try {
            if (!sigConfigured()) return true;
            return sigOk(signatureHex(c));
        } catch (Throwable t) {
            return true;
        }
    }
}
