// STUDYxPANDA - small native guard: (1) hides the link-scrambling key, (2) checks the APK signature.
// This only makes cracking harder - it cannot make it impossible (see README).
#include <jni.h>
#include <string.h>
#include <ctype.h>

#define EXPORT extern "C" JNIEXPORT __attribute__((visibility("default")))

// ---- 1) KEY (scrambled). Make a new one with tools/make_native_key.py ----
static const unsigned char kEnc[] = {0x0E, 0x26, 0x45, 0x3C, 0x1F, 0x1A, 0xE9, 0xEA, 0xDF, 0xF6, 0xC4, 0xC3, 0xCB, 0xC7};
static const int kLen = 14;

// ---- 2) EXPECTED SIGNATURE (SHA-256 of your release certificate, hex, with or without ':') ----
// Leave "" while testing: the check is then OFF. Fill it after you build your first RELEASE apk
// (long-press "Developer Profile" in the app to see the value).
static const char kExpected[] = "";

EXPORT jbyteArray JNICALL
Java_com_studyxpanda_store_Native_key(JNIEnv *env, jclass) {
    unsigned char buf[64];
    int n = kLen < 64 ? kLen : 64;
    for (int i = 0; i < n; i++) buf[i] = (unsigned char) (kEnc[i] ^ ((0x5A + i * 7) & 0xFF));
    jbyteArray out = env->NewByteArray(n);
    env->SetByteArrayRegion(out, 0, n, (const jbyte *) buf);
    memset(buf, 0, sizeof(buf));
    return out;
}

static void norm(const char *in, char *out, int max) {
    int n = 0;
    for (; *in && n < max - 1; in++) {
        if (*in == ':' || *in == ' ') continue;
        out[n++] = (char) tolower((unsigned char) *in);
    }
    out[n] = 0;
}

// true  = signature OK (or check not configured yet)
// false = this APK was NOT signed with your key
EXPORT jboolean JNICALL
Java_com_studyxpanda_store_Native_sigOk(JNIEnv *env, jclass, jstring hex) {
    if (kExpected[0] == 0) return JNI_TRUE;
    if (hex == nullptr) return JNI_FALSE;
    const char *h = env->GetStringUTFChars(hex, nullptr);
    if (h == nullptr) return JNI_FALSE;
    char a[160], b[160];
    norm(h, a, sizeof(a));
    norm(kExpected, b, sizeof(b));
    env->ReleaseStringUTFChars(hex, h);
    return strcmp(a, b) == 0 ? JNI_TRUE : JNI_FALSE;
}

EXPORT jboolean JNICALL
Java_com_studyxpanda_store_Native_sigConfigured(JNIEnv *, jclass) {
    return kExpected[0] != 0 ? JNI_TRUE : JNI_FALSE;
}
