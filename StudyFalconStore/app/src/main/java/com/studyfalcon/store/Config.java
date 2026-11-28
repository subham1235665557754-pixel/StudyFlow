package com.studyfalcon.store;

public class Config {

    // Firebase Realtime Database URL
    public static final String FIREBASE_URL = "https://studyxpenguin-ee6a9-default-rtdb.firebaseio.com";

    // Firebase Web API key (Admin login ke liye - ye public key hoti hai)
    public static final String FIREBASE_API_KEY = "AIzaSyCxX5NW8_2N6GzcQnJNaNWK3qFIPUrjqx8";

    public static final String DEFAULT_STORE_NAME = "STUDY FALCON";

    // App links ko Firebase mein chhupane (obfuscate) ke liye key - chaho to badal lo
    // OBF_KEY now lives (scrambled) in app/src/main/cpp/native-lib.cpp - see tools/make_native_key.py
}
