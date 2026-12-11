package com.axen.noor;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

/** Prayer times, alerts and adhan settings: one focusable row per choice, OK opens it. */
public class SettingsActivity extends Activity {
    private LinearLayout list;
    private Prefs p;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        p = new Prefs(this);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackground(Ui.greenGlow());
        scroll.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        int padH = Ui.dp(this, 120), padV = Ui.dp(this, 28);
        list.setPadding(padH, padV, padH, padV);
        scroll.addView(list);
        setContentView(scroll);
        Scheduler.scheduleNext(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        render(0);
    }

    private void render(int focusIndex) {
        list.removeAllViews();
        Today t = new Today(p, System.currentTimeMillis());
        PrayerCalc.Method m = PrayerCalc.method(p.methodId());

        header("مواقيت الصلاة · " + p.cityAr(), true);
        row("الدولة", Places.countryName(this, p.country()), this::pickCountry);
        row("المدينة", p.cityAr(), () -> pickCity(p.country()));
        row("طريقة الحساب", (p.methodChoice().equals("auto") ? "تلقائي · " + m.nameAr : m.nameAr), this::pickMethod);
        String asr = p.asrFactor() == 2 ? "الحنفي" : "الجمهور";
        row("وقت العصر", p.asrChoice().equals("auto") ? "تلقائي · " + asr : asr, this::pickAsr);
        row("مواقيت اليوم", "الفجر " + t.time(0) + " · الظهر " + t.time(2) + " · العصر " + t.time(3)
                + " · المغرب " + t.time(4) + " · العشاء " + t.time(5), null);

        header("التنبيهات", false);
        row("تنبيه عند دخول الوقت", p.alertAtTime() ? "تشغيل" : "إيقاف", () -> {
            p.sp.edit().putBoolean("alert_at", !p.alertAtTime()).apply(); changed(); });
        row("تنبيه قبل الصلاة", p.alertBefore() == 0 ? "إيقاف" : "قبلها بـ " + Today.ar(p.alertBefore()) + " دقائق", this::pickBefore);
        row("تجربة التنبيه", "", () -> Banner.show(this, t.nextName() + " بعد " + Today.ar(Math.max(1, p.alertBefore())) + " دقائق"));

        header("الأذكار", false);
        row("أذكار الصباح", "بعد الفجر حتى الظهر", () -> startActivity(new Intent(this, AdhkarActivity.class)
                .putExtra(AdhkarActivity.EXTRA_WHICH, Adhkar.MORNING)));
        row("أذكار المساء", "بعد العصر حتى العشاء", () -> startActivity(new Intent(this, AdhkarActivity.class)
                .putExtra(AdhkarActivity.EXTRA_WHICH, Adhkar.EVENING)));
        row("التذكير بالأذكار", p.adhkarRemind() ? "تشغيل: بعد الفجر والعصر بنصف ساعة" : "إيقاف", () -> {
            p.sp.edit().putBoolean("adhkar_remind", !p.adhkarRemind()).apply(); changed(); });

        header("الأذان", false);
        row("الأذان عند دخول الوقت", p.adhanOn() ? "تشغيل: يوقف ما يُعرض حتى ينتهي" : "إيقاف", () -> {
            p.sp.edit().putBoolean("adhan", !p.adhanOn()).apply(); changed(); });
        row("الصلوات التي يُرفع لها الأذان", prayersLabel(), this::pickPrayers);
        row("صوت الأذان", voiceLabel(p.voice()), () -> pickVoice("voice"));
        row("صوت أذان الفجر", p.fajrVoice().isEmpty() ? "مثل باقي الصلوات" : voiceLabel(p.fajrVoice()), () -> pickVoice("fajr_voice"));
        row("مستوى صوت الأذان", p.volume() < 0 ? "صوت التلفاز الحالي" : Today.ar(p.volume()) + "٪", this::pickVolume);
        row("تجربة الأذان الآن", "", () -> AdhanActivity.start(this, t.next() % 6, true));
        row("تجربة الأذان بعد ٣٠ ثانية", "افتح أي تطبيق أو قناة وانتظر", () -> {
            Scheduler.scheduleTest(this, Scheduler.KIND_AT, 30);
            Banner.show(this, "سيُرفع أذان التجربة بعد ٣٠ ثانية");
        });

        header("شاشة التوقف", false);
        row("آية أو حديث عند خمول التلفاز", "اختر «نور» من إعدادات شاشة التوقف", () -> {
            try { startActivity(new Intent(Settings.ACTION_DREAM_SETTINGS)); } catch (Exception ignored) { }
        });
        row("المصادر", "القرآن: مشروع تنزيل tanzil.net · المدن: GeoNames · الطقس: Open-Meteo", null);

        View target = list.getChildAt(Math.min(focusIndex, list.getChildCount() - 1));
        if (target != null && !target.isFocusable()) target = list.getChildAt(1);
        if (target != null) target.requestFocus();
    }

    private void changed() {
        Scheduler.scheduleNext(this);
        StateProvider.notifyChanged(this);
        View f = getCurrentFocus();
        render(f != null ? list.indexOfChild(f) : 0);
    }

    private void header(String s, boolean first) {
        TextView h = Ui.text(this, s, first ? 30 : 19, first ? 0xFFFFFFFF : Ui.GOLD, first ? Fonts.medium(this) : Fonts.regular(this));
        h.setGravity(Gravity.START);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = Ui.dp(this, first ? 0 : 26);
        lp.bottomMargin = Ui.dp(this, 10);
        list.addView(h, lp);
    }

    private void row(String label, String value, Runnable action) {
        TextView r = new TextView(this);
        SpannableStringBuilder s = new SpannableStringBuilder(label);
        if (!value.isEmpty()) {
            int start = s.length();
            s.append("  ·  ").append(value);
            s.setSpan(new ForegroundColorSpan(0xA6FFFFFF), start, s.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        r.setText(s);
        r.setTextColor(0xF2FFFFFF);
        r.setTextSize(TypedValue.COMPLEX_UNIT_SP, 21);
        r.setTypeface(Fonts.regular(this));
        r.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        int ph = Ui.dp(this, 22), pv = Ui.dp(this, 14);
        r.setPadding(ph, pv, ph, pv);
        r.setBackground(rowBackground());
        r.setFocusable(true);
        r.setClickable(action != null);
        if (action != null) r.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(this, 8);
        list.addView(r, lp);
    }

    private StateListDrawable rowBackground() {
        GradientDrawable normal = new GradientDrawable();
        normal.setColor(0xCC1C1F1E);
        normal.setCornerRadius(Ui.dp(this, 12));
        GradientDrawable focused = new GradientDrawable();
        focused.setColor(0xFF2A2F2C);
        focused.setCornerRadius(Ui.dp(this, 12));
        focused.setStroke(Ui.dp(this, 3), 0xFFF2B51B);
        StateListDrawable d = new StateListDrawable();
        d.addState(new int[]{android.R.attr.state_focused}, focused);
        d.addState(new int[]{}, normal);
        return d;
    }

    private AlertDialog.Builder dialog(String title) {
        return new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert).setTitle(title);
    }

    private void pickCountry() {
        List<Places.Country> cs = Places.countries(this);
        String[] names = new String[cs.size()];
        int sel = 0;
        for (int i = 0; i < names.length; i++) { names[i] = cs.get(i).nameAr; if (cs.get(i).code.equals(p.country())) sel = i; }
        dialog("الدولة").setSingleChoiceItems(names, sel, (d, i) -> { d.dismiss(); pickCity(cs.get(i).code); }).show();
    }

    private void pickCity(String country) {
        List<Places.City> cs = Places.cities(this, country);
        if (cs.isEmpty()) return;
        String[] names = new String[cs.size()];
        int sel = -1;
        for (int i = 0; i < names.length; i++) {
            Places.City c = cs.get(i);
            names[i] = c.nameAr.equals(c.nameEn) ? c.nameEn : c.nameAr + "  (" + c.nameEn + ")";
            if (country.equals(p.country()) && c.nameEn.equals(p.cityEn())) sel = i;
        }
        dialog("المدينة · " + Places.countryName(this, country)).setSingleChoiceItems(names, sel, (d, i) -> {
            d.dismiss();
            p.setCity(cs.get(i));
            changed();
        }).show();
    }

    private void pickMethod() {
        String[] names = new String[PrayerCalc.METHODS.length + 1];
        names[0] = "تلقائي حسب الدولة";
        int sel = 0;
        for (int i = 0; i < PrayerCalc.METHODS.length; i++) {
            names[i + 1] = PrayerCalc.METHODS[i].nameAr;
            if (PrayerCalc.METHODS[i].id.equals(p.methodChoice())) sel = i + 1;
        }
        dialog("طريقة الحساب").setSingleChoiceItems(names, sel, (d, i) -> {
            d.dismiss();
            p.sp.edit().putString("method", i == 0 ? "auto" : PrayerCalc.METHODS[i - 1].id).apply();
            changed();
        }).show();
    }

    private void pickAsr() {
        String[] ids = {"auto", "1", "2"};
        String[] names = {"تلقائي حسب الدولة", "الجمهور (ظل المثل)", "الحنفي (ظل المثلين)"};
        int sel = java.util.Arrays.asList(ids).indexOf(p.asrChoice());
        dialog("وقت العصر").setSingleChoiceItems(names, sel, (d, i) -> {
            d.dismiss(); p.sp.edit().putString("asr", ids[i]).apply(); changed(); }).show();
    }

    private void pickBefore() {
        int[] mins = {0, 5, 10, 15, 20, 30};
        String[] names = {"إيقاف", "٥ دقائق", "١٠ دقائق", "١٥ دقيقة", "٢٠ دقيقة", "٣٠ دقيقة"};
        int sel = 0;
        for (int i = 0; i < mins.length; i++) if (mins[i] == p.alertBefore()) sel = i;
        dialog("تنبيه قبل الصلاة").setSingleChoiceItems(names, sel, (d, i) -> {
            d.dismiss(); p.sp.edit().putInt("alert_before", mins[i]).apply(); changed(); }).show();
    }

    private String prayersLabel() {
        int mask = p.adhanMask(), n = 0;
        for (int i : new int[]{0, 2, 3, 4, 5}) if ((mask & (1 << i)) != 0) n++;
        if (n == 5) return "الصلوات الخمس";
        if (n == 0) return "لا شيء";
        StringBuilder b = new StringBuilder();
        for (int i : new int[]{0, 2, 3, 4, 5}) if ((mask & (1 << i)) != 0) b.append(b.length() > 0 ? "، " : "").append(Today.NAMES[i]);
        return b.toString();
    }

    private void pickPrayers() {
        int[] idx = {0, 2, 3, 4, 5};
        String[] names = new String[5];
        boolean[] on = new boolean[5];
        for (int k = 0; k < 5; k++) { names[k] = Today.NAMES[idx[k]]; on[k] = (p.adhanMask() & (1 << idx[k])) != 0; }
        dialog("الصلوات التي يُرفع لها الأذان").setMultiChoiceItems(names, on, (d, k, checked) -> on[k] = checked)
                .setPositiveButton("حفظ", (d, w) -> {
                    int mask = 0;
                    for (int k = 0; k < 5; k++) if (on[k]) mask |= 1 << idx[k];
                    p.sp.edit().putInt("adhan_mask", mask).apply();
                    changed();
                }).show();
    }

    private String voiceLabel(String id) {
        List<String> all = Voices.all(this);
        if (all.isEmpty()) return "لا توجد تسجيلات بعد";
        return Voices.label(Voices.pick(all, id));
    }

    private void pickVoice(String key) {
        List<String> all = Voices.all(this);
        if (all.isEmpty()) {
            dialog("صوت الأذان").setMessage("ضع ملفات الأذان (MP3) في مجلد التطبيق على التلفاز:\nAndroid/data/com.axen.noor/files/adhan/")
                    .setPositiveButton("حسناً", null).show();
            return;
        }
        boolean fajr = key.equals("fajr_voice");
        String[] names = new String[all.size() + (fajr ? 1 : 0)];
        int off = 0;
        if (fajr) { names[0] = "مثل باقي الصلوات"; off = 1; }
        for (int i = 0; i < all.size(); i++) names[i + off] = Voices.label(all.get(i));
        String cur = p.sp.getString(key, "");
        int sel = cur.isEmpty() ? (fajr ? 0 : 0) : all.indexOf(cur) + off;
        final int o = off;
        dialog(fajr ? "صوت أذان الفجر" : "صوت الأذان").setSingleChoiceItems(names, sel, (d, i) -> {
            d.dismiss();
            p.sp.edit().putString(key, i < o ? "" : all.get(i - o)).apply();
            changed();
        }).show();
    }

    private void pickVolume() {
        int[] v = {-1, 40, 60, 80, 100};
        String[] names = {"صوت التلفاز الحالي", "٤٠٪", "٦٠٪", "٨٠٪", "١٠٠٪"};
        int sel = 0;
        for (int i = 0; i < v.length; i++) if (v[i] == p.volume()) sel = i;
        dialog("مستوى صوت الأذان").setSingleChoiceItems(names, sel, (d, i) -> {
            d.dismiss(); p.sp.edit().putInt("volume", v[i]).apply(); changed(); }).show();
    }
}
