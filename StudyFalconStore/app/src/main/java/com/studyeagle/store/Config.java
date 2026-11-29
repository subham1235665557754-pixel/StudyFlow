package com.studyeagle.store;

public class Config {

    // Firebase Realtime Database URL
    public static final String FIREBASE_URL = "https://study-eagle-default-rtdb.firebaseio.com";

    // Firebase Web API key (Admin login ke liye - ye public key hoti hai)
    public static final String FIREBASE_API_KEY = "AIzaSyDrFlxFGAqIEJYQ1-mslYesEiC3KlZIBP4";

    public static final String DEFAULT_STORE_NAME = "STUDY EAGLE";

    // App links ko Firebase mein chhupane (obfuscate) ke liye key - chaho to badal lo
    // OBF_KEY now lives (scrambled) in app/src/main/cpp/native-lib.cpp - see tools/make_native_key.py
}
