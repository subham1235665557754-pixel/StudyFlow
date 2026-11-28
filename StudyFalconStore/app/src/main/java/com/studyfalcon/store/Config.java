package com.studyfalcon.store;

public class Config {

    // Firebase Realtime Database URL
    // TODO: paste your real Realtime Database URL here (Firebase console > Build > Realtime
    // Database > the link shown at the top, e.g. https://raj-study-9ecaa-default-rtdb.
    // <region>.firebasedatabase.app  OR  https://raj-study-9ecaa-default-rtdb.firebaseio.com).
    // The web config you pasted does not include this URL - it has to be copied separately.
    public static final String FIREBASE_URL = "https://raj-study-9ecaa-default-rtdb.firebaseio.com";

    // Firebase Web API key (Admin login ke liye - ye public key hoti hai)
    public static final String FIREBASE_API_KEY = "AIzaSyAszF3HaF6sNaYc8hATsZ0QeAxbYBDDcCQ";

    public static final String DEFAULT_STORE_NAME = "STUDY FALCON";

    // App links ko Firebase mein chhupane (obfuscate) ke liye key - chaho to badal lo
    // OBF_KEY now lives (scrambled) in app/src/main/cpp/native-lib.cpp - see tools/make_native_key.py
}
