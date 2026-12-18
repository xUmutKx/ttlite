package com.xumutkx.ttlite;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.UUID;

final class Store {
    private final SharedPreferences p;
    Store(Context c) {
        p = c.getApplicationContext().getSharedPreferences("tt", 0);
        Row.serverOrder = p.getBoolean("porder", false);
    }
    String get(String k) { return p.getString(k, ""); }
    void put(String k, String v) { p.edit().putString(k, v).apply(); }
    int getInt(String k, int d) { return p.getInt(k, d); }
    void putInt(String k, int v) { p.edit().putInt(k, v).apply(); }
    boolean getFlag(String k, boolean d) { return p.getBoolean(k, d); }
    void setFlag(String k, boolean v) { p.edit().putBoolean(k, v).apply(); }
    String deviceId() {
        String d = get("dev");
        if (d.isEmpty()) { d = UUID.randomUUID().toString(); put("dev", d); }
        return d;
    }
    boolean loggedIn() { return !get("rt").isEmpty(); }
    void logout() {
        String d = get("dev"), t = get("theme");
        SharedPreferences.Editor e = p.edit();
        // widget ve uygulama ayarları (tema, bildirim, sıra) kalsın
        for (String k : p.getAll().keySet()) if (!k.matches("w\\d+_.*|notif|nthr|nss|porder|layout|nask")) e.remove(k);
        e.putString("dev", d).putString("theme", t).apply();
    }
}
