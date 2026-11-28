package com.studyfalcon.store;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;

// Link kholne ka rasta: "app:<id>" = store ka app, URL = in-app WebView, social = tumhara official link
public class Router {

    public static Intent intent(Context c, String link, String title) {
        if (link == null || link.trim().length() == 0) return null;
        link = link.trim();
        Store.AppItem fromApp = null;
        String t = title == null ? "" : title;
        if (link.startsWith("app:")) {
            Store.AppItem a = Store.appById(link.substring(4));
            if (a == null || a.url.length() == 0) return null;
            link = a.url;
            fromApp = a;
            t = a.name;
        }
        if (!link.startsWith("http")) link = "https://" + link;
        String official = Guard.redirect(link);
        if (official != null) {
            return new Intent(Intent.ACTION_VIEW, Uri.parse(official));
        }
        Intent i = new Intent(c, WebAppActivity.class);
        i.putExtra("url", link);
        i.putExtra("title", t);
        if (fromApp != null) {
            i.putExtra("hideHeader", fromApp.hideHeader);
            i.putExtra("hideCss", fromApp.hideCss);
            i.putExtra("showTitle", fromApp.showTitle);
            i.putExtra("serverNames", fromApp.srvNames.toArray(new String[0]));
            i.putExtra("serverUrls", fromApp.srvUrls.toArray(new String[0]));
            i.putExtra("serverIndex", 0);
            i.putExtra("icon", fromApp.icon);
        }
        return i;
    }
}
