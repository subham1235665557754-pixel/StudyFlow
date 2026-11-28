STUDYxPANDA  -  v8  (rebranded from STUDYxPANDA; Store app + Admin app, Firebase-controlled)
================================================================================

REBRAND (this version)
  - App name -> "STUDYxPANDA" (strings.xml, Config.DEFAULT_STORE_NAME, splash, default texts).
  - Firebase project switched to the one you gave me (projectId raj-study-9ecaa):
      Config.java (store app) and Cfg.java (admin app) FIREBASE_API_KEY / API_KEY updated.
      OBF_KEY changed to "TEAMxROHIT-key" in BOTH apps (must always match between them).
  - IMPORTANT - FIREBASE_URL is a placeholder (https://raj-study-9ecaa-default-rtdb.firebaseio.com).
    The firebaseConfig snippet you pasted does not include the Realtime Database URL (that's a
    separate product from the Firestore/Auth config shown there). Open Firebase console > Build >
    Realtime Database and copy the exact URL shown at the top of the data view - it may instead be
    something like https://raj-study-9ecaa-default-rtdb.asia-southeast1.firebasedatabase.app
    (region can vary). Paste the real one into:
      StudyxPandaStore/app/src/main/java/com/studyxpanda/store/Config.java  (FIREBASE_URL)
      StudyxPandaAdmin/app/src/main/java/com/studyxpanda/admin/Cfg.java     (FIREBASE_URL)
    If you skip this, every screen will just show empty/offline since it's reading the wrong database.
  - Old "TEAMxROHIT" placeholder text/links removed from every default and sample file.
  - App ICON NOT changed: the "STUDYxPANDA" image you shared bundles Physics Wallah, Unacademy,
    StudyIQ, Drishti, Vision IAS, Utkarsh, KGS and others' logos - using other companies' trademarks
    like that is a legal/Play-Store risk, and "FREE BATCHES" next to them reads as redistributing
    their paid content, which I won't help bake into the app. Send a logo that's just your own
    branding (e.g. the cap+book+"STUDYxPANDA" part on its own, no other brand's logo) and I'll
    drop it into mipmap-hdpi/xhdpi/xxhdpi/xxxhdpi/mdpi as ic_launcher.png for you.

FOLDERS
  StudyxPandaStore/   the store app   (package com.studyxpanda.store)  - open this folder in AIDE
  StudyxPandaAdmin/   the NEW admin app (package com.studyxpanda.admin) - open this folder in AIDE
  firebase/           rules + import files
  AdminPanel/         optional web admin (index.html), Gate tab now also uses Firebase

WHAT CHANGED IN v7
 1. NO MORE PASTEBIN. The key gate JSON now lives in Firebase at  /gate.
    The store app reads it from there (Gate.java). Edit it in the Admin app > Key Gate,
    as a form or as full JSON text. Gate.CONFIG_URL was removed from the code.
 2. App description hidden on the home cards. The description now shows only inside the
    app detail sheet (tap the card), and only if you wrote one ("No description." text is gone).
 3. Side bar on the home screen (menu button, top left). Home, Study Hub, Favourites,
    Notices, Refresh, your own links, Telegram/YouTube/WhatsApp/Instagram, Share, Theme, Developer.
    Back button closes it.
 4. Study Hub is now controlled by the admin (no app update needed):
      - add your own tiles (title, text, link, icon, colour, order)         /hubtiles
      - add resources by subject (the app shows subject filter chips)         /resources
      - change title / subtitle, show a tip message, hide built-in tools     /studyhub
 5. Side bar links are also added by the admin                               /menu
 6. New AIDE Admin app (see below). versionCode of the store app is now 2 (versionName 2.0).

FIRST-TIME SETUP (5 minutes)
 1. Firebase console > Authentication > Sign-in method > turn on Email/Password,
    then Users > Add user (your admin email + password).
 2. Realtime Database > Rules > paste firebase/firebase_rules.json, replace
    yourname@gmail.com with your admin email > Publish.
    (Everyone can read, only your admin login can write.)
 3. Open StudyxPandaAdmin in AIDE, run it, sign in.
 4. Admin app > Key Gate > "Create default gate config". Done: your key page is live from Firebase.
    (Or: Realtime Database > Import JSON > firebase/firebase_import_full.json, but that
     replaces everything in the database, so only use it on an empty database.)
 5. Run StudyxPandaStore in AIDE.

ADMIN APP (StudyxPandaAdmin)
  Quick switches   Maintenance mode, Force update (one tap)
  Apps             add / edit / delete, servers, icon, colour, screenshots, featured, order
  Slider           home banners
  Notices          announcements + notifications ("send again" tick re-sends one)
  Side menu        extra links in the store side bar
  Store settings   name, tagline, logos, developer profile, social links, maintenance, force update
  Key gate         ON/OFF switch, General, Servers, Page texts, Messages, Colours, Social, Update date,
                   "Edit everything as JSON", "Reset to default"
  Study Hub        Hub settings, Hub tiles, Resources
  Tools            Edit any Firebase node as JSON, Firebase rules text, Sign out
  Every edit screen has a "JSON" button (top right) to see/edit that item as raw JSON.
  Links are stored scrambled in Firebase (same OBF key as the store app: Config.OBF_KEY).
  If you change Config.OBF_KEY in the store app, change Cfg.OBF_KEY in the admin app too.
  Tapping the store name 5 times on the home screen still opens the admin app if installed.

FIREBASE DATA MAP
  /config      store settings + maintenance + force update      (Admin > Store settings)
  /apps        apps                                              (Admin > Apps)
  /slides      home slider                                       (Admin > Slider)
  /announcements  notices                                        (Admin > Notices)
  /gate        key gate config (the old Pastebin JSON)           (Admin > Key Gate)
  /menu        extra side bar links                              (Admin > Side menu)
  /studyhub    Study Hub title, subtitle, tip, hidden tools      (Admin > Hub settings)
  /hubtiles    extra Study Hub tiles                             (Admin > Hub tiles)
  /resources   Study resources                                   (Admin > Resources)
  Link fields accept a normal URL, or  app:<appId>  to open one of your store apps.

NOTES
  - Gate JSON is public-read (the app has to read it), same as the Pastebin was. The shortener
    token inside it is visible to anyone who looks at your database URL.
  - minVersion for force update compares with versionCode (store app is now 2).
  - Study Hub data (notes, tasks, cards, focus time) is still saved on the phone only.

PROTECT YOUR APP (what's already on, what you should also do)
  No Android app can be made 100% unbreakable - someone with enough time can always get the
  decompiled source back (that's what dex2jar/apktool/jadx do). The goal is to make that not
  worth the effort, and to make sure a cracked copy still cannot read or write your data.
  This project now does, automatically, for both StudyxPandaStore and StudyxPandaAdmin:
   1. ProGuard/R8 is ON for release builds (app/build.gradle: minifyEnabled true).
      Class/method names get shrunk to a, b, c... and unused code is removed, so a
      decompiled APK is far harder to read. It does NOT encrypt strings (your Firebase
      URL, API key etc. are still visible as plain text inside the APK - that is normal
      and fine, see point 3).
      Build the RELEASE variant for anything you share (AIDE: Build > Generate Signed APK,
      or set your build to "release" instead of "debug"). A debug build skips ProGuard.
   2. android:allowBackup="false" on the Admin app, so `adb backup` (no root needed on a
      debuggable device) cannot pull its saved Firebase login out of the phone.
      The Store app keeps allowBackup="true" on purpose, so a user's notes/tasks/favourites
      survive a reinstall; its local data (a cached copy of public store data + an activation
      key the user already owns) isn't sensitive enough to disable this for.
  What ProGuard CANNOT protect, and what to do about each:
   3. Your Firebase URL / Web API key in Config.java are plain text in the APK no matter what -
      that is normal for every Firebase Android app, they are not secret keys. What actually
      protects your data is the Realtime Database RULES (firebase/firebase_rules.json):
      .write only allowed for your admin email. Make sure you published them - without them,
      anyone who decompiles the APK (or just opens <your-db>.json in a browser) can read
      AND WRITE your whole database.
   4. Sign release builds with your OWN keystore and keep it private + backed up. Anyone with
      your keystore can publish an "update" to your users that replaces your app. Never commit
      the keystore file or its password anywhere public.
   5. Gate.SECRET in Gate.java and Cfg.OBF_KEY / OBF_KEY in Config.java only scramble data from
      a casual look (XOR + Base64) - they stop someone skimming your Firebase console, not a
      determined attacker who decompiles the app (the key is right there in the decompiled
      code). Don't rely on them for anything truly secret.
   6. Each link-shortener server token in the key gate config (gate_servers in the Admin app)
      is also visible to anyone who reads /gate in Firebase, since the app has to read it to
      work. If a token gets abused, generate a new one on the shortener's dashboard and update
      it in Admin > Key Gate > Servers - no app update needed.
   7. To make casual cloning harder, change your applicationId (package name, in both
      build.gradle AND AndroidManifest.xml for each app) to something only you use before you
      share the APK, and keep versionCode increasing on every release you push through
      Admin > Control (force update) so old decompiled copies get nudged to update.
   8. For anti-tampering beyond this, the standard next steps are Google Play App Signing +
      the Play Integrity API (checks the installed APK's signature matches what you published
      before trusting the client) - that needs a Play Console listing and server-side checking,
      which is a bigger change than this project currently does.

HISTORY (v3 - v6)
  v3.x  No VIP keys / user counting / Android ID. Maintenance mode + force update. Every text of the key page from JSON.
  v5    Classic key page layout, coloured cards, hero/pill/tag texts empty (hidden) by default.
  v6    Study Hub: AI Doubt (Gemini app), Focus Timer, Tasks & Exams, Notes, Flashcards, Resources.

v8.1 CHANGES
  - Web scroll fix: WebAppActivity (touch handling, text zoom, no overscroll-behavior CSS) and
    assets/hide_header.js (header is restored automatically if hiding it would stop page scrolling).
  - Developer's own social links (Telegram / Instagram / YouTube / WhatsApp) - Admin app > Store settings,
    web AdminPanel. Shown in the store under Developer Profile > "Developer's Social". Empty = hidden.
  - New launcher icon (own branding only: cap + book) in both apps.
  - Android: minSdkVersion 21, so Android 5.0+ (covers Android 7+). Share the signed RELEASE APK.

v12: web AdminPanel removed (use the Admin app). App secret is now TG-SigmaModder.
