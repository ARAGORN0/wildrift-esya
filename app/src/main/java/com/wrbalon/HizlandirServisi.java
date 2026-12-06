package com.wrbalon;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class HizlandirServisi extends AccessibilityService {
    static HizlandirServisi ornek;
    static String sonSonuc = "";

    private final Handler h = new Handler(Looper.getMainLooper());
    private List<String> liste = new ArrayList<>();
    private int sira = 0;
    private int durdurulan = 0;
    private int asama = 0;
    private int deneme = 0;
    private boolean calisiyor = false;
    private Runnable bitince;

    private static final String[] DURDUR = {"durmaya zorla", "zorla durdur", "force stop"};
    private static final String[] ONAY = {"tamam", "ok", "evet"};

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        ornek = this;
    }

    @Override
    public boolean onUnbind(Intent intent) {
        if (ornek == this) ornek = null;
        return super.onUnbind(intent);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
    }

    @Override
    public void onInterrupt() {
    }

    boolean mesgul() {
        return calisiyor;
    }

    void durdur(List<String> paketler, Runnable bitinceCalis) {
        if (calisiyor) return;
        liste = new ArrayList<>(paketler);
        sira = 0;
        durdurulan = 0;
        calisiyor = true;
        bitince = bitinceCalis;
        Toast.makeText(this, "Optimize ediliyor, " + liste.size()
                + " uygulama kontrol edilecek. Ekrana dokunma.", Toast.LENGTH_LONG).show();
        siradaki();
    }

    private void siradaki() {
        if (sira >= liste.size()) {
            bitir();
            return;
        }
        String p = liste.get(sira++);
        asama = 0;
        deneme = 0;
        try {
            Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + p));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION);
            startActivity(i);
        } catch (Exception e) {
            h.post(this::siradaki);
            return;
        }
        h.postDelayed(this::dene, 700);
    }

    private boolean ayarEkraniMi(AccessibilityNodeInfo kok) {
        CharSequence pk = kok.getPackageName();
        String s = pk == null ? "" : pk.toString();
        return s.contains("settings") || s.startsWith("com.miui.") || s.startsWith("com.xiaomi.")
                || s.startsWith("com.samsung.") || s.startsWith("com.coloros")
                || s.startsWith("com.oplus") || s.contains("packageinstaller");
    }

    private AccessibilityNodeInfo dugmeBul(AccessibilityNodeInfo kok, String[] metinler) {
        for (String m : metinler) {
            List<AccessibilityNodeInfo> l = kok.findAccessibilityNodeInfosByText(m);
            if (l == null) continue;
            for (AccessibilityNodeInfo n : l) {
                AccessibilityNodeInfo c = n;
                int k = 0;
                while (c != null && !c.isClickable() && k < 4) {
                    c = c.getParent();
                    k++;
                }
                if (c != null && c.isClickable()) return c;
            }
        }
        return null;
    }

    private void dene() {
        deneme++;
        AccessibilityNodeInfo kok = getRootInActiveWindow();
        boolean ilerle = false;
        if (kok != null && ayarEkraniMi(kok)) {
            if (asama == 0) {
                AccessibilityNodeInfo d = dugmeBul(kok, DURDUR);
                if (d != null) {
                    if (d.isEnabled()) {
                        if (d.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                            asama = 1;
                            deneme = 0;
                        }
                    } else {
                        ilerle = true;
                    }
                }
            } else {
                AccessibilityNodeInfo o = dugmeBul(kok, ONAY);
                if (o != null && o.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                    durdurulan++;
                    ilerle = true;
                } else if (deneme >= 4) {
                    AccessibilityNodeInfo d2 = dugmeBul(kok, DURDUR);
                    if (d2 != null && !d2.isEnabled()) {
                        durdurulan++;
                        ilerle = true;
                    }
                }
            }
        }
        if (ilerle || deneme > 12) {
            h.postDelayed(this::siradaki, 500);
        } else {
            h.postDelayed(this::dene, 350);
        }
    }

    private void bitir() {
        calisiyor = false;
        sonSonuc = durdurulan + " uygulama durduruldu (" + liste.size() + " kontrol edildi)";
        try {
            Intent i = new Intent(this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP
                    | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(i);
        } catch (Exception e) {
            performGlobalAction(GLOBAL_ACTION_HOME);
        }
        Toast.makeText(this, sonSonuc, Toast.LENGTH_LONG).show();
        if (bitince != null) {
            Runnable r = bitince;
            bitince = null;
            h.postDelayed(r, 800);
        }
    }
}
