package com.studyfalcon.admin;

// Same Firebase project as the store app (copy of the values in the store's Config.java)
public class Cfg {

    // Same TODO as Config.FIREBASE_URL in the store app - paste the real Realtime Database URL.
    public static final String FIREBASE_URL = "https://studyxpenguin-ee6a9-default-rtdb.firebaseio.com";

    // Firebase Web API key (used only to sign in with your admin email + password)
    public static final String API_KEY = "AIzaSyCxX5NW8_2N6GzcQnJNaNWK3qFIPUrjqx8";

    // MUST be the same as Config.OBF_KEY in the store app (links are stored scrambled in Firebase)
    public static final String OBF_KEY = "TG-SigmaModder";
}
