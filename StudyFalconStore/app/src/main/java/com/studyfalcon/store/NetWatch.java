package com.studyfalcon.store;

import android.app.Activity;
import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.net.NetworkRequest;
import android.os.Build;

// Internet on/off detection (instant callbacks)
public class NetWatch {

    public static boolean online(Context c) {
        try {
            ConnectivityManager cm = (ConnectivityManager) c.getApplicationContext().getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return false;
            if (Build.VERSION.SDK_INT >= 23) {
                Network n = cm.getActiveNetwork();
                if (n == null) return false;
                NetworkCapabilities nc = cm.getNetworkCapabilities(n);
                return nc != null && nc.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
            }
            NetworkInfo ni = cm.getActiveNetworkInfo();
            return ni != null && ni.isConnected();
        } catch (Exception e) {
            return true;
        }
    }

    public static ConnectivityManager.NetworkCallback watch(final Activity a, final Runnable lostAction, final Runnable backAction) {
        try {
            ConnectivityManager cm = (ConnectivityManager) a.getApplicationContext().getSystemService(Context.CONNECTIVITY_SERVICE);
            ConnectivityManager.NetworkCallback cb = new ConnectivityManager.NetworkCallback() {
                @Override
                public void onLost(Network n) {
                    if (lostAction == null) return;
                    Net.MAIN.postDelayed(new Runnable() {
                        public void run() {
                            if (!a.isFinishing() && !online(a)) lostAction.run();
                        }
                    }, 400);
                }

                @Override
                public void onAvailable(Network n) {
                    if (backAction == null) return;
                    Net.MAIN.postDelayed(new Runnable() {
                        public void run() {
                            if (!a.isFinishing() && online(a)) backAction.run();
                        }
                    }, 400);
                }
            };
            cm.registerNetworkCallback(new NetworkRequest.Builder().addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build(), cb);
            return cb;
        } catch (Exception e) {
            return null;
        }
    }

    public static void unwatch(Context c, ConnectivityManager.NetworkCallback cb) {
        if (cb == null) return;
        try {
            ConnectivityManager cm = (ConnectivityManager) c.getApplicationContext().getSystemService(Context.CONNECTIVITY_SERVICE);
            cm.unregisterNetworkCallback(cb);
        } catch (Exception e) {
            // ignore
        }
    }
}
