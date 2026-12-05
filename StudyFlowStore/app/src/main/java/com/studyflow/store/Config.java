package com.studyflow.store;

public class Config {

    // Firebase Realtime Database URL
    public static final String FIREBASE_URL = "https://studyflow-19b1f-default-rtdb.firebaseio.com";

    // Firebase Web API key (Admin login ke liye - ye public key hoti hai)
    public static final String FIREBASE_API_KEY = "AIzaSyDaicShESDQjoH1RNdLJ_FTFxf0hpn2fLA";

    public static final String DEFAULT_STORE_NAME = "STUDY FLOW";

    // App links ko Firebase mein chhupane (obfuscate) ke liye key - chaho to badal lo
    // OBF_KEY now lives (scrambled) in app/src/main/cpp/native-lib.cpp - see tools/make_native_key.py
}
