package com.mimoza.app;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int PINK = Color.rgb(190, 105, 143);
    private static final int DARK = Color.rgb(82, 54, 69);
    private static final int PALE = Color.rgb(255, 244, 248);
    private SharedPreferences prefs;
    private LinearLayout root, content;
    private final String[] meals = {"Kahvaltı", "Ara öğün 1", "Öğle yemeği", "Ara öğün 2", "Akşam yemeği"};

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("mimoza", MODE_PRIVATE);
        buildScreen();
    }

    private void buildScreen() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(PALE);
        root.setPadding(dp(18), dp(18), dp(18), dp(18));

        TextView title = new TextView(this);
        title.setText("Mimoza 🌸");
        title.setTextSize(27);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(PINK);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Kendine nazik davran. Küçük adımlar da değerlidir.");
        subtitle.setTextColor(DARK);
        subtitle.setTextSize(14);
        root.addView(subtitle);

        ScrollView scroll = new ScrollView(this);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0, dp(14), 0, dp(12));
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        addSection("Bugünkü öğünlerim");
        String today = new SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(new Date());
        for (int i = 0; i < meals.length; i++) {
            final String key = today + "_meal_" + i;
            CheckBox cb = new CheckBox(this);
            cb.setText(meals[i]);
            cb.setTextColor(DARK);
            cb.setTextSize(16);
            cb.setButtonTintList(android.content.res.ColorStateList.valueOf(PINK));
            cb.setChecked(prefs.getBoolean(key, false));
            cb.setOnCheckedChangeListener((button, checked) -> prefs.edit().putBoolean(key, checked).apply());
            addCard(cb);
        }

        addSection("Bugün nasılım?");
        TextView appetiteLabel = label("İştahım");
        addCard(appetiteLabel);
        Spinner appetite = new Spinner(this);
        setSpinner(appetite, new String[]{"Seç", "İyiydi", "Orta düzeydeydi", "Azdı", "Değişkendi"});
        appetite.setSelection(prefs.getInt(today + "_appetite", 0));
        appetite.setOnItemSelectedListener(new SimpleItemListener(pos -> prefs.edit().putInt(today + "_appetite", pos).apply()));
        addCard(appetite);

        TextView moodLabel = label("Enerjim / ruh hâlim");
        addCard(moodLabel);
        Spinner mood = new Spinner(this);
        setSpinner(mood, new String[]{"Seç", "İyiydi", "Normaldi", "Yorgundum", "Zor bir gündü"});
        mood.setSelection(prefs.getInt(today + "_mood", 0));
        mood.setOnItemSelectedListener(new SimpleItemListener(pos -> prefs.edit().putInt(today + "_mood", pos).apply()));
        addCard(mood);

        addSection("Sevdiğin yiyeceklere göre tarif fikirleri");
        addTextCard("Örnek fikirler: peynirli tost, yoğurt ve meyve, yumurtalı sandviç, ev yapımı poğaça, kuru yemişli yoğurt. Bunlar genel fikirlerdir; sana özel diyet veya porsiyon reçetesi değildir.");
        Button recipes = button("İnternette tarif ara");
        recipes.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=kolay+okula+goturulebilir+besleyici+tarifler"));
            startActivity(intent);
        });
        addCard(recipes);

        addSection("Küçük notum");
        EditText note = new EditText(this);
        note.setHint("Bugün ne kolaydı, ne zor geldi?");
        note.setMinLines(3);
        note.setGravity(Gravity.TOP);
        note.setTextColor(DARK);
        note.setHintTextColor(Color.GRAY);
        note.setText(prefs.getString(today + "_note", ""));
        note.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            public void onTextChanged(CharSequence s, int st, int before, int count) { prefs.edit().putString(today + "_note", s.toString()).apply(); }
            public void afterTextChanged(android.text.Editable e) {}
        });
        addCard(note);

        addTextCard("Not: Bu uygulama tanı koymaz ve kişiye özel beslenme planı oluşturmaz. Özellikle çabuk doyma veya iştahsızlık devam ediyorsa bir doktor/diyetisyenle görüşüp planını onların önerilerine göre düzenle.");
        setContentView(root);
    }

    private void addSection(String text) {
        TextView t = label(text);
        t.setTextSize(19);
        t.setTypeface(null, Typeface.BOLD);
        t.setTextColor(PINK);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(18); p.bottomMargin = dp(6);
        content.addView(t, p);
    }

    private TextView label(String text) {
        TextView t = new TextView(this);
        t.setText(text); t.setTextColor(DARK); t.setTextSize(15);
        return t;
    }

    private void addTextCard(String text) {
        TextView t = label(text);
        t.setTextSize(14);
        addCard(t);
    }

    private void addCard(View view) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(12), dp(10), dp(12), dp(10));
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(Color.WHITE);
        cardBg.setCornerRadius(dp(22));
        cardBg.setStroke(dp(1), Color.rgb(248, 220, 231));
        card.setBackground(cardBg);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.bottomMargin = dp(8);
        content.addView(card, p);
        card.addView(view);
    }

    private Button button(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(Color.WHITE);
        GradientDrawable buttonBg = new GradientDrawable();
        buttonBg.setColor(PINK);
        buttonBg.setCornerRadius(dp(20));
        b.setBackground(buttonBg);
        b.setAllCaps(false);
        return b;
    }

    private void setSpinner(Spinner spinner, String[] values) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, values);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        GradientDrawable spinnerBg = new GradientDrawable();
        spinnerBg.setColor(Color.WHITE);
        spinnerBg.setCornerRadius(dp(18));
        spinnerBg.setStroke(dp(1), Color.rgb(238, 204, 219));
        spinner.setBackground(spinnerBg);
        spinner.setPadding(dp(10), dp(6), dp(10), dp(6));
    }

    private int dp(int n) { return (int)(n * getResources().getDisplayMetrics().density + 0.5f); }

    private interface PositionAction { void run(int position); }
    private static class SimpleItemListener implements AdapterView.OnItemSelectedListener {
        private final PositionAction action;
        SimpleItemListener(PositionAction a) { action = a; }
        public void onItemSelected(AdapterView<?> p, View v, int pos, long id) { action.run(pos); }
        public void onNothingSelected(AdapterView<?> p) {}
    }
}
