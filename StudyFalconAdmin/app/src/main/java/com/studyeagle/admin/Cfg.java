package com.studyeagle.admin;

// Same Firebase project as the store app (copy of the values in the store's Config.java)
public class Cfg {

    // Same TODO as Config.FIREBASE_URL in the store app - paste the real Realtime Database URL.
    public static final String FIREBASE_URL = "https://study-eagle-default-rtdb.firebaseio.com";

    // Firebase Web API key (used only to sign in with your admin email + password)
    public static final String API_KEY = "AIzaSyDrFlxFGAqIEJYQ1-mslYesEiC3KlZIBP4";

    // MUST be the same as Config.OBF_KEY in the store app (links are stored scrambled in Firebase)
    public static final String OBF_KEY = "TG-StudyEagle";
}
