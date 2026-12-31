package com.mimoza.app;

import android.app.Activity;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.app.TimePickerDialog;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.Manifest;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.content.Intent;
import android.content.Context;
import android.view.ContextThemeWrapper;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import android.os.Build;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity implements SensorEventListener {
    private static final int PINK = Color.rgb(190, 105, 143);
    private static final int DARK = Color.rgb(82, 54, 69);
    private static final int PALE = Color.rgb(255, 244, 248);
    private SharedPreferences prefs;
    private LinearLayout root, content;
    private TextView stepsValue;
    private TextView timelineView;
    private SensorManager sensorManager;
    private Sensor stepSensor;
    private String activeDay;
    private final String[] meals = {"Kahvaltı", "Ara öğün 1", "Öğle yemeği", "Ara öğün 2", "Akşam yemeği"};

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("mimoza", MODE_PRIVATE);
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        stepSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
        createNotificationChannel();
        buildScreen();
        showWelcomeAnimation();
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 42);
        }
        if (android.os.Build.VERSION.SDK_INT >= 29 && checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACTIVITY_RECOGNITION}, 41);
        }
    }

    private void showWelcomeAnimation() {
        final android.app.Dialog splash = new android.app.Dialog(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(dp(28), dp(32), dp(28), dp(32));
        box.setBackgroundColor(PALE);
        TextView flower = new TextView(this);
        flower.setText("✦"); flower.setTextColor(Color.WHITE); flower.setTextSize(48); flower.setGravity(Gravity.CENTER);
        GradientDrawable circle = new GradientDrawable(); circle.setShape(GradientDrawable.OVAL); circle.setColor(PINK);
        flower.setBackground(circle);
        box.addView(flower, new LinearLayout.LayoutParams(dp(104), dp(104)));
        TextView name = new TextView(this);
        name.setText("Mimoza 🌸"); name.setTextColor(PINK); name.setTextSize(28); name.setTypeface(null, Typeface.BOLD); name.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(-1, -2); np.topMargin = dp(18); box.addView(name, np);
        TextView tagline = new TextView(this);
        tagline.setText("Küçük adımlar, güzel değişimler."); tagline.setTextColor(DARK); tagline.setGravity(Gravity.CENTER);
        box.addView(tagline);
        splash.setContentView(box);
        splash.show();
        if (splash.getWindow() != null) { splash.getWindow().setBackgroundDrawableResource(android.R.color.transparent); splash.getWindow().setLayout(-1, -2); }
        flower.setScaleX(.2f); flower.setScaleY(.2f); flower.setAlpha(0f);
        flower.animate().scaleX(1f).scaleY(1f).alpha(1f).rotation(360f).setDuration(900).setInterpolator(new android.view.animation.OvershootInterpolator(2f)).start();
        flower.animate().scaleX(1.08f).scaleY(1.08f).setStartDelay(950).setDuration(550).withEndAction(() ->
                flower.animate().scaleX(1f).scaleY(1f).setDuration(550).start()).start();
        addSplashSparkles(box);
        name.setAlpha(0f); name.setTranslationY(dp(18));
        name.animate().alpha(1f).translationY(0).setStartDelay(220).setDuration(500).start();
        tagline.setAlpha(0f); tagline.animate().alpha(1f).setStartDelay(480).setDuration(500).start();
        box.postDelayed(() -> { if (!isFinishing() && splash.isShowing()) splash.dismiss(); }, 1900);
    }


    private void showActionAnimation(String emoji, String message) {
        if (root == null || isFinishing()) return;
        final TextView bubble = new TextView(this);
        bubble.setText(emoji + "  " + message + "  ✨");
        bubble.setTextColor(0xFF713B56);
        bubble.setTextSize(17);
        bubble.setTypeface(null, Typeface.BOLD);
        bubble.setGravity(Gravity.CENTER);
        bubble.setPadding(dp(18), dp(12), dp(18), dp(12));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFFFFF0F6);
        bg.setCornerRadius(dp(28));
        bg.setStroke(dp(1), 0xFFF0BBD0);
        bubble.setBackground(bg);
        bubble.setElevation(dp(12));
        bubble.setAlpha(0f);
        bubble.setScaleX(.55f);
        bubble.setScaleY(.55f);
        int width = Math.min(getResources().getDisplayMetrics().widthPixels - dp(32), dp(340));
        android.view.ViewGroupOverlay overlay = root.getOverlay();
        overlay.add(bubble);
        bubble.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.AT_MOST),
                View.MeasureSpec.makeMeasureSpec(dp(70), View.MeasureSpec.AT_MOST));
        int bw = bubble.getMeasuredWidth(), bh = bubble.getMeasuredHeight();
        bubble.layout(0, 0, bw, bh);
        bubble.setX((root.getWidth() - bw) / 2f);
        bubble.setY(Math.max(dp(90), root.getHeight() * .38f));
        bubble.animate().alpha(1f).scaleX(1f).scaleY(1f).translationY(-dp(18))
                .setDuration(360).setInterpolator(new android.view.animation.OvershootInterpolator(1.5f))
                .withEndAction(() -> bubble.animate().alpha(0f).translationY(-dp(78))
                        .setStartDelay(650).setDuration(420)
                        .withEndAction(() -> overlay.remove(bubble)).start()).start();
        final TextView spark = new TextView(this);
        spark.setText("✦  ♡  ✧");
        spark.setTextColor(PINK);
        spark.setTextSize(25);
        spark.setAlpha(0f);
        overlay.add(spark);
        spark.measure(View.MeasureSpec.makeMeasureSpec(dp(140), View.MeasureSpec.AT_MOST),
                View.MeasureSpec.makeMeasureSpec(dp(40), View.MeasureSpec.AT_MOST));
        spark.layout(0, 0, spark.getMeasuredWidth(), spark.getMeasuredHeight());
        spark.setX(Math.max(0, (root.getWidth() - spark.getMeasuredWidth()) / 2f));
        spark.setY(bubble.getY() + dp(55));
        spark.animate().alpha(1f).rotation(12f).translationY(dp(22)).setDuration(500)
                .withEndAction(() -> spark.animate().alpha(0f).translationY(dp(60)).setDuration(350)
                        .withEndAction(() -> overlay.remove(spark)).start()).start();
    }

    private void addSplashSparkles(LinearLayout box) {
        final String[] symbols = {"♡", "✦", "✧", "♥", "✨"};
        final int[] colors = {0xFFE99AB9, 0xFFCB79A0, 0xFFF0B8CF, 0xFFE7A2BD, 0xFFBE698F};
        for (int i = 0; i < symbols.length; i++) {
            final TextView star = new TextView(this);
            star.setText(symbols[i]);
            star.setTextColor(colors[i]);
            star.setTextSize(i == 4 ? 25 : 28);
            star.setAlpha(.15f);
            box.getOverlay().add(star);
            final int index = i;
            star.post(() -> {
                star.measure(View.MeasureSpec.makeMeasureSpec(dp(42), View.MeasureSpec.AT_MOST),
                        View.MeasureSpec.makeMeasureSpec(dp(42), View.MeasureSpec.AT_MOST));
                star.layout(0, 0, star.getMeasuredWidth(), star.getMeasuredHeight());
                star.setX(dp(8 + index * 54));
                star.setY(dp(20 + (index % 2) * 38));
                android.animation.ObjectAnimator rise = android.animation.ObjectAnimator.ofFloat(star, "translationY", 0f, -dp(22));
                rise.setDuration(850 + index * 130L);
                rise.setRepeatCount(android.animation.ValueAnimator.INFINITE);
                rise.setRepeatMode(android.animation.ValueAnimator.REVERSE);
                rise.start();
                star.animate().alpha(.9f).setDuration(450 + index * 80L).start();
            });
        }
    }

    private void buildScreen() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(PALE);
        root.setPadding(dp(18), dp(18), dp(18), dp(18));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(this);
        title.setText("Mimoza 🌸");
        title.setTextSize(27);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(PINK);
        header.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        ImageButton settingsIcon = new ImageButton(this);
        settingsIcon.setImageResource(android.R.drawable.ic_menu_preferences);
        settingsIcon.setContentDescription("Ayarlar");
        settingsIcon.setBackground(roundedBackground(PALE, 14, 0));
        settingsIcon.setColorFilter(PINK);
        settingsIcon.setPadding(dp(10), dp(10), dp(10), dp(10));
        settingsIcon.setOnClickListener(v -> openSettings());
        header.addView(settingsIcon, new LinearLayout.LayoutParams(dp(48), dp(48)));
        root.addView(header);
        animatePop(title, 0);

        TextView subtitle = new TextView(this);
        subtitle.setText("Kendine nazik davran. Küçük adımlar da değerlidir.");
        subtitle.setTextColor(DARK);
        subtitle.setTextSize(14);
        root.addView(subtitle);
        animatePop(subtitle, 140);

        ScrollView scroll = new ScrollView(this);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0, dp(14), 0, dp(12));
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout bottomNav = new LinearLayout(this);
        bottomNav.setGravity(Gravity.CENTER);
        bottomNav.setOrientation(LinearLayout.HORIZONTAL);
        bottomNav.setPadding(dp(4), dp(7), dp(4), dp(4));
        bottomNav.setBackground(roundedBackground(Color.WHITE, 22, 0xFFF8DCE7));
        Button homeTab = button("⌂\\nAna Menü");
        Button avatarTab = button("♡\\nAvatarım");
        homeTab.setOnClickListener(v -> scroll.smoothScrollTo(0, 0));
        avatarTab.setOnClickListener(v -> openAvatar());
        bottomNav.addView(homeTab, new LinearLayout.LayoutParams(0, dp(58), 1));
        bottomNav.addView(avatarTab, new LinearLayout.LayoutParams(0, dp(58), 1));
        root.addView(bottomNav, new LinearLayout.LayoutParams(-1, dp(66)));

        String today = new SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(new Date());
        addDailyMenu(today);

        addSection("Bugünkü öğünlerim");
        activeDay = today;
        for (int i = 0; i < meals.length; i++) {
            final String key = today + "_meal_" + i;
            final String mealName = meals[i];
            CheckBox cb = new CheckBox(this);
            String savedMealTime = prefs.getString(key + "_time", "");
            cb.setText(savedMealTime.isEmpty() ? mealName : mealName + " · " + savedMealTime);
            cb.setTextColor(DARK);
            cb.setTextSize(16);
            cb.setButtonTintList(android.content.res.ColorStateList.valueOf(PINK));
            cb.setChecked(prefs.getBoolean(key, false));
            cb.setOnCheckedChangeListener((button, checked) -> {
                if (checked) {
                    String time = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
                    prefs.edit().putBoolean(key, true).putString(key + "_time", time).apply();
                    button.setText(mealName + " · " + time);
                    appendTimeline(today, time + " — " + mealName + " yedim");
                } else {
                    prefs.edit().putBoolean(key, false).remove(key + "_time").apply();
                    button.setText(mealName);
                }
            });
            addCard(cb);
        }

        addSection("Kalori sayacım 🍓");
        TextView calorieTotal = label("Bugün aldığın: " + prefs.getInt(today + "_calorie_total", 0) + " kcal");
        calorieTotal.setTextSize(20);
        calorieTotal.setTypeface(null, Typeface.BOLD);
        addCard(calorieTotal);
        TextView calorieReference = label("Genel yetişkin referansı: 2000 kcal/gün. Bu kişisel hedef değildir; ihtiyaç kişiye göre değişir.");
        calorieReference.setTextSize(13);
        addCard(calorieReference);
        ProgressBar calorieProgress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        calorieProgress.setMax(2000);
        calorieProgress.setProgress(Math.min(2000, prefs.getInt(today + "_calorie_total", 0)));
        addCard(calorieProgress);
        EditText foodNameInput = new EditText(this);
        foodNameInput.setHint("Yediğin yemeğin adı (örn. menemen)");
        foodNameInput.setSingleLine(true);
        addCard(foodNameInput);
        TextView foodSearchStatus = label("Yemeğin adını yazıp ara; kalorisini internetten bulmaya çalışacağım.");
        addCard(foodSearchStatus);
        LinearLayout foodResults = new LinearLayout(this);
        foodResults.setOrientation(LinearLayout.VERTICAL);
        addCard(foodResults);
        TextView entriesView = label(prefs.getString(today + "_calorie_entries", "Henüz yiyecek eklemedin."));
        entriesView.setTextSize(14);
        addCard(entriesView);
        Button searchFood = button("İnternetten kalorisini bul");
        searchFood.setOnClickListener(v -> {
            String query = foodNameInput.getText().toString().trim();
            if (query.isEmpty()) {
                Toast.makeText(this, "Önce yemeğin adını yaz.", Toast.LENGTH_SHORT).show();
                return;
            }
            foodSearchStatus.setText("İnternette aranıyor...");
            foodResults.removeAllViews();
            searchFood.setEnabled(false);
            searchFoodCalories(query, foodSearchStatus, foodResults, calorieTotal, calorieProgress, calorieReference, entriesView, searchFood);
        });
        addCard(searchFood);

        addSection("Su takibim 💧");
        TextView waterTotal = label("Bugün kaydedilen: " + prefs.getInt(today + "_water", 0) + " ml");
        waterTotal.setTextSize(17);
        waterTotal.setTypeface(null, Typeface.BOLD);
        addCard(waterTotal);
        addTextCard("İçtiğin miktarı seç. Her miktarı gün içinde en fazla 3 kez işaretleyebilirsin.");
        for (int ml : new int[]{50, 100, 150, 200, 250}) {
            addWaterChoice(ml, today, waterTotal);
        }
        addTextCard("Su kayıtları gün bazında saklanır; yeni günün sayacı sıfırdan başlar.");
        timelineView = label(prefs.getString(today + "_timeline", "Henüz kayıt yok."));
        timelineView.setTextSize(13);
        addCard(timelineView);

        addSection("Hatırlatıcılar 🔔");
        addTextCard("Yemek, su ve ilaç saatlerini kendin belirle. Mimoza seçtiğin saatlerde bildirim gönderir.");
        addReminderRow("Yemek hatırlatıcısı", "meal_reminder", "Yemek zamanı 🌸");
        addReminderRow("Su hatırlatıcısı", "water_reminder", "Biraz su içme zamanı 💧");
        addReminderRow("İlaç hatırlatıcısı", "medicine_reminder", "İlaç saatini hatırla 💊");
        EditText medicineName = new EditText(this);
        medicineName.setHint("İlaç adı (isteğe bağlı)");
        medicineName.setText(prefs.getString("medicine_name", ""));
        medicineName.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            public void onTextChanged(CharSequence s, int st, int before, int count) { prefs.edit().putString("medicine_name", s.toString()).apply(); }
            public void afterTextChanged(android.text.Editable e) {}
        });
        addCard(medicineName);
        addTextCard("İlaç hatırlatıcısı yalnızca senin belirlediğin saati hatırlatır; ilaç adı, dozu veya kullanım sıklığı konusunda öneri vermez. Doktorunun/eczacının tarifine uy.");

        addSection("Adım sayacım 👟");
        stepsValue = label(stepSensor == null ? "Bu cihazda adım sensörü bulunamadı." : "Bugünkü adım: " + prefs.getInt(today + "_steps", 0));
        stepsValue.setTextSize(18);
        addCard(stepsValue);
        addTextCard("Adım sayısı telefonun sensörüne bağlıdır. Telefon yanında değilse tüm adımlar sayılmayabilir.");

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

        addSection("Günlük özetim ve önerilerim 🌷");
        addTextCard("Gün sonunda butona basarak yediklerini, su tüketimini, öğünlerini ve gün içindeki durumunu özetleyebilirsin. Öneriler genel bilgilendirmedir.");
        TextView dailySummary = label("Henüz özet oluşturmadın. Gün içindeki kayıtlarını tamamladıktan sonra özetini oluşturabilirsin.");
        dailySummary.setTextSize(14);
        addCard(dailySummary);
        Button createSummary = button("Bugünün özetini oluştur ✨");
        createSummary.setOnClickListener(v -> dailySummary.setText(buildDailySummary(today)));
        addCard(createSummary);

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



    private String buildDailySummary(String day) {
        StringBuilder out = new StringBuilder();
        int calories = prefs.getInt(day + "_calorie_total", 0);
        int water = prefs.getInt(day + "_water", 0);
        int steps = prefs.getInt(day + "_steps", 0);
        int eatenMeals = 0;
        StringBuilder missing = new StringBuilder();
        for (int i = 0; i < meals.length; i++) {
            if (prefs.getBoolean(day + "_meal_" + i, false)) eatenMeals++;
            else {
                if (missing.length() > 0) missing.append(", ");
                missing.append(meals[i]);
            }
        }
        out.append("🌸 BUGÜNÜN ÖZETİ\\n");
        out.append("İşaretlenen öğün: ").append(eatenMeals).append("/").append(meals.length).append("\\n");
        out.append("Kaydedilen enerji: yaklaşık ").append(calories).append(" kcal\\n");
        out.append("İçilen su: ").append(water).append(" ml\\n");
        out.append("Adım: ").append(steps).append("\\n");
        String foodLog = prefs.getString(day + "_calorie_entries", "");
        if (!foodLog.isEmpty()) out.append("\\nYemek kayıtların:\\n").append(foodLog).append("\\n");
        String timeline = prefs.getString(day + "_timeline", "");
        if (!timeline.isEmpty()) out.append("\\nSaatli kayıtların:\\n").append(timeline).append("\\n");
        int appetite = prefs.getInt(day + "_appetite", 0);
        int mood = prefs.getInt(day + "_mood", 0);
        String[] appetiteLabels = {"Belirtilmedi", "İyiydi", "Orta düzeydeydi", "Azdı", "Değişkendi"};
        String[] moodLabels = {"Belirtilmedi", "İyiydi", "Normaldi", "Yorgundum", "Zor bir gündü"};
        out.append("\\nİştah: ").append(appetiteLabels[Math.max(0, Math.min(appetite, appetiteLabels.length - 1))]);
        out.append("\\nEnerji/ruh hâli: ").append(moodLabels[Math.max(0, Math.min(mood, moodLabels.length - 1))]);
        out.append("\\n\\n🌼 BUGÜN NE YAPABİLİRSİN?");
        if (eatenMeals < meals.length) {
            out.append("\\n• Henüz işaretlemediğin öğünler var (").append(missing).append("). Açsan bir sonraki öğününü veya ara öğününü atlamamaya çalış; işaretlemeyi unuttuysan kaydını güncelleyebilirsin.");
        } else {
            out.append("\\n• Tüm öğünleri işaretlemişsin. Düzenli öğün alışkanlığını sürdür.");
        }
        if (calories == 0) {
            out.append("\\n• Kalori kaydı yok. Yediklerini eklemeyi unutmuş olabilirsin; kayıt tutmak zorunlu değil.");
        } else {
            out.append("\\n• Kalori sayacı yalnızca eklediğin yiyecekleri toplar. 2000 kcal uygulamadaki genel yetişkin referansıdır, kişisel hedefin veya zorunlu alt sınırın değildir.");
        }
        if (water == 0) {
            out.append("\\n• Su kaydı görünmüyor. Gün boyunca susuzluk hissine, hava sıcaklığına ve hareketine göre düzenli su içmeyi hatırla.");
        } else {
            out.append("\\n• Su miktarını gün içine yay. Tek seferde çok içmek yerine aralıklarla iç; ihtiyacın kişiye ve koşullara göre değişir.");
        }
        if (appetite == 3 || appetite == 4) out.append("\\n• İştahın az/değişkense küçük ve sık öğünler daha kolay gelebilir. Bu durum sürerse doktor veya diyetisyenle görüş.");
        if (mood == 3 || mood == 4) out.append("\\n• Bugün yorucu geçmiş olabilir. Dinlenmeye, uykuya ve kendine nazik davranmaya zaman ayır.");
        if (steps == 0) out.append("\\n• Adım sayısı kaydedilmemiş. Telefonun adım sensörü desteklemiyor veya izin kapalı olabilir; hareketini sayıya göre değerlendirmek zorunda değilsin.");
        out.append("\\n• İlaç hatırlatıcını doktorunun belirlediği saat ve talimata göre ayarla. Kaçırdığın doz için kendi kendine çift doz alma; doktor/eczacı talimatını izle.");
        out.append("\\n\\nNot: Bu özet uygulamaya girdiğin kayıtlara dayanır; eksik kayıtlar olabilir. Tıbbi değerlendirme veya kişiye özel diyet planı değildir.");
        return out.toString();
    }

    private void appendTimeline(String day, String entry) {
        String key = day + "_timeline";
        String old = prefs.getString(key, "");
        String updated = old.isEmpty() ? entry : old + "\n" + entry;
        prefs.edit().putString(key, updated).apply();
        if (timelineView != null && day.equals(activeDay)) timelineView.setText(updated);
    }

    private void addReminderRow(String title, String key, String message) {
        LinearLayout holder = new LinearLayout(this);
        holder.setOrientation(LinearLayout.VERTICAL);
        TextView heading = label(title + " — eklediğin saatler:");
        heading.setTypeface(null, Typeface.BOLD);
        holder.addView(heading);
        LinearLayout timesBox = new LinearLayout(this);
        timesBox.setOrientation(LinearLayout.VERTICAL);
        holder.addView(timesBox);
        final Runnable[] refresh = new Runnable[1];
        refresh[0] = () -> {
            timesBox.removeAllViews();
            String saved = prefs.getString(key + "_times", "");
            if (saved.isEmpty()) {
                String legacy = prefs.getString(key, "");
                if (!legacy.isEmpty()) {
                    saved = legacy;
                    prefs.edit().putString(key + "_times", legacy).apply();
                }
            }
            if (saved.isEmpty()) {
                timesBox.addView(label("Henüz saat eklemedin."));
            } else {
                for (String time : saved.split(",")) {
                    if (time.trim().isEmpty()) continue;
                    LinearLayout line = new LinearLayout(this);
                    line.setGravity(Gravity.CENTER_VERTICAL);
                    TextView timeText = label("🔔 " + time);
                    line.addView(timeText, new LinearLayout.LayoutParams(0, -2, 1));
                    Button remove = button("Sil");
                    remove.setOnClickListener(v -> {
                        cancelReminder(key + "_" + time.replace(":", ""));
                        java.util.ArrayList<String> list = new java.util.ArrayList<>(java.util.Arrays.asList(prefs.getString(key + "_times", "").split(",")));
                        list.remove(time);
                        String updated = android.text.TextUtils.join(",", list);
                        prefs.edit().putString(key + "_times", updated).apply();
                        refresh[0].run();
                    });
                    line.addView(remove);
                    timesBox.addView(line);
                }
            }
        };
        Button add = button("+ Saat ekle");
        add.setOnClickListener(v -> {
            java.util.Calendar now = java.util.Calendar.getInstance();
            new TimePickerDialog(new ContextThemeWrapper(this, R.style.MimozaTimePicker), (picker, hour, minute) -> {
                String time = String.format(Locale.getDefault(), "%02d:%02d", hour, minute);
                java.util.ArrayList<String> list = new java.util.ArrayList<>();
                String current = prefs.getString(key + "_times", "");
                if (!current.isEmpty()) list.addAll(java.util.Arrays.asList(current.split(",")));
                if (list.contains(time)) {
                    Toast.makeText(this, "Bu saat zaten ekli.", Toast.LENGTH_SHORT).show();
                    return;
                }
                list.add(time);
                java.util.Collections.sort(list);
                prefs.edit().putString(key + "_times", android.text.TextUtils.join(",", list)).apply();
                String alarmKey = key + "_" + time.replace(":", "");
                scheduleDailyReminder(alarmKey, hour, minute, message);
                refresh[0].run();
                Toast.makeText(this, time + " eklendi 🌸", Toast.LENGTH_SHORT).show();
            }, now.get(java.util.Calendar.HOUR_OF_DAY), now.get(java.util.Calendar.MINUTE), true).show();
        });
        holder.addView(add);
        refresh[0].run();
        addCard(holder);
    }


    private void addDailyMenu(String today) {
        addSection("Bugünün örnek beslenme listesi 🌷");
        addTextCard("Miktarlar örnek porsiyonlardır; kişisel tedavi diyeti veya zorunlu hedef değildir. İştahına, alerjilerine ve sağlık durumuna göre değiştir. Doktor/diyetisyeninin verdiği liste varsa onu önceliklendir.");
        String[][][] weekly = {
            {{"Kahvaltı","1 haşlanmış yumurta, 1 dilim peynir, 3 zeytin, 2 dilim ekmek, 1 bardak süt"},
             {"Ara öğün","1 orta boy muz, 1 küçük kase yoğurt"},
             {"Öğle","1 porsiyon kuru fasulye, 5-6 yemek kaşığı pilav, 1 kase cacık"},
             {"Ara öğün","1 peynirli tost (2 dilim ekmekle)"},
             {"Akşam","1 porsiyon tavuk, 5-6 yemek kaşığı bulgur, 1 kase yoğurt"}},
            {{"Kahvaltı","1 yumurtalı omlet, 1 dilim peynir, 4 zeytin, 2 dilim ekmek"},
             {"Ara öğün","1 elma, 1 avuç ceviz içi"},
             {"Öğle","1 porsiyon etli sebze yemeği, 5-6 kaşık makarna, 1 kase yoğurt"},
             {"Ara öğün","1 bardak süt, 1 küçük sandviç"},
             {"Akşam","1 porsiyon mercimek yemeği, 1 kase çorba, 2 dilim ekmek"}},
            {{"Kahvaltı","1 yumurta, 2 dilim peynir, 3 zeytin, 2 dilim ekmek"},
             {"Ara öğün","1 armut, 1 bardak kefir"},
             {"Öğle","1 porsiyon tavuklu pilav, 1 kase ayran/cacık"},
             {"Ara öğün","1 kase yoğurt, 2 yemek kaşığı yulaf"},
             {"Akşam","1 porsiyon kıymalı makarna, 1 kase salata"}},
            {{"Kahvaltı","1 tost (2 dilim ekmek, peynir), 1 bardak süt, 3 zeytin"},
             {"Ara öğün","1 muz, 8-10 fındık"},
             {"Öğle","1 porsiyon nohut, 5-6 kaşık bulgur, 1 kase yoğurt"},
             {"Ara öğün","1 meyve, 1 dilim peynir"},
             {"Akşam","1 porsiyon köfte (3-4 adet), 1 orta patates, salata"}},
            {{"Kahvaltı","1 yumurta, 1 dilim peynir, 4 zeytin, 2 dilim ekmek"},
             {"Ara öğün","1 bardak süt, 1 küçük muz"},
             {"Öğle","1 porsiyon sebzeli/tavuklu makarna, 1 kase yoğurt"},
             {"Ara öğün","1 küçük peynirli sandviç"},
             {"Akşam","1 porsiyon etli bezelye, 5-6 kaşık pilav, cacık"}},
            {{"Kahvaltı","1 menemen (2 yumurtayla), 1 dilim peynir, 2 dilim ekmek"},
             {"Ara öğün","1 kase yoğurt, 1 avuç kuru üzüm"},
             {"Öğle","1 porsiyon mercimek çorbası, 1 peynirli gözleme"},
             {"Ara öğün","1 meyve, 8-10 badem"},
             {"Akşam","1 porsiyon fırında tavuk, 1 orta kase patates/sebze, yoğurt"}},
            {{"Kahvaltı","1 yumurta, 1 dilim peynir, 3 zeytin, 2 dilim ekmek, 1 bardak süt"},
             {"Ara öğün","1 muz veya mevsim meyvesi, 1 avuç fındık"},
             {"Öğle","1 porsiyon kıymalı/mercimekli yemek, 5-6 kaşık pilav, cacık"},
             {"Ara öğün","1 bardak kefir, 1 küçük sandviç"},
             {"Akşam","1 porsiyon balık/tavuk, 1 orta patates veya 5-6 kaşık bulgur, salata"}}
        };
        int dayIndex = (int)(java.util.concurrent.TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis()) % weekly.length);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < weekly[dayIndex].length; i++) {
            String item = weekly[dayIndex][i][0] + ": " + weekly[dayIndex][i][1];
            addPlanCheck(list, today, "sample_" + i, item);
        }
        addCard(list);
        addSection("Kendi beslenme listem 💗");
        addTextCard("Kendi listeni buraya ekleyebilirsin. Her satıra bir öğün veya yiyecek yaz; her gün tamamladıklarını ayrı ayrı işaretleyebilirsin.");
        LinearLayout customList = new LinearLayout(this);
        customList.setOrientation(LinearLayout.VERTICAL);
        String savedCustom = prefs.getString("custom_diet_items", "");
        if (!savedCustom.isEmpty()) {
            int index = 0;
            for (String item : savedCustom.split("\\n")) {
                if (!item.trim().isEmpty()) addPlanCheck(customList, today, "custom_" + index++, item.trim());
            }
        } else {
            customList.addView(label("Henüz kendi listeni eklemedin."));
        }
        addCard(customList);
        Button addCustom = button("Kendi listemi ekle / düzenle ✨");
        addCustom.setOnClickListener(v -> {
            EditText input = new EditText(this);
            input.setHint("Örn. Kahvaltı: 1 yumurta, 3 zeytin...");
            input.setMinLines(4);
            input.setGravity(Gravity.TOP);
            input.setText(prefs.getString("custom_diet_items", "").replace("\\n", "\\n"));
            new android.app.AlertDialog.Builder(this).setTitle("Kendi beslenme listem")
                    .setMessage("Her satıra bir öğün veya yiyecek yaz.")
                    .setView(input)
                    .setPositiveButton("Kaydet", (dialog, which) -> {
                        prefs.edit().putString("custom_diet_items", input.getText().toString().trim()).apply();
                        Toast.makeText(this, "Kendi listen kaydedildi. Güncellenmesi için uygulamayı yeniden aç.", Toast.LENGTH_LONG).show();
                    }).setNegativeButton("İptal", null).show();
        });
        addCard(addCustom);
    }

    private void addPlanCheck(LinearLayout parent, String day, String id, String text) {
        CheckBox check = new CheckBox(this);
        check.setText(text);
        check.setTextColor(DARK);
        check.setTextSize(14);
        check.setButtonTintList(android.content.res.ColorStateList.valueOf(PINK));
        String key = day + "_diet_done_" + id;
        check.setChecked(prefs.getBoolean(key, false));
        check.setOnCheckedChangeListener((button, checked) -> prefs.edit().putBoolean(key, checked).apply());
        parent.addView(check);
    }

    private void openSettings() {
        LinearLayout panel = new LinearLayout(this);
        panel.setPadding(dp(16), dp(12), dp(16), dp(12));
        panel.setOrientation(LinearLayout.VERTICAL);
        EditText age = new EditText(this);
        age.setHint("Yaş");
        age.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        age.setText(prefs.getString("profile_age", ""));
        panel.addView(age);
        EditText height = new EditText(this);
        height.setHint("Boy (cm)");
        height.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        height.setText(prefs.getString("profile_height", ""));
        panel.addView(height);
        EditText weight = new EditText(this);
        weight.setHint("Güncel kilo (kg)");
        weight.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        weight.setText(prefs.getString("profile_weight", ""));
        panel.addView(weight);
        new android.app.AlertDialog.Builder(this).setTitle("Ayarlar ⚙️")
                .setView(panel)
                .setPositiveButton("Kaydet", (dialog, which) -> {
                    String a = age.getText().toString().trim();
                    String h = height.getText().toString().trim();
                    String w = weight.getText().toString().trim().replace(',', '.');
                    try {
                        int av = Integer.parseInt(a), hv = Integer.parseInt(h);
                        double wv = Double.parseDouble(w);
                        if (av < 13 || av > 100 || hv < 100 || hv > 230 || wv < 25 || wv > 300) throw new NumberFormatException();
                        prefs.edit().putString("profile_age", a).putString("profile_height", h).putString("profile_weight", w).apply();
                        Toast.makeText(this, "Yaş, boy ve kilon kaydedildi 🌸", Toast.LENGTH_SHORT).show();
                    } catch (Exception ex) {
                        Toast.makeText(this, "Yaş, boy ve kilo bilgilerini kontrol et.", Toast.LENGTH_SHORT).show();
                    }
                }).setNegativeButton("Kapat", null).show();
    }

    private void openAvatar() {
        LinearLayout panel = new LinearLayout(this);
        panel.setPadding(dp(14), dp(8), dp(14), dp(8));
        panel.setOrientation(LinearLayout.VERTICAL);
        ScrollView scroller = new ScrollView(this);
        scroller.addView(panel);

        TextView title = label("Kendine benzeyen avatarını oluştur 💗");
        title.setTypeface(null, Typeface.BOLD);
        title.setTextSize(17);
        panel.addView(title);
        String currentWeight = prefs.getString("profile_weight", "");
        String heightValue = prefs.getString("profile_height", "");
        AvatarView avatar = new AvatarView(this, bmiFor(currentWeight, heightValue));
        LinearLayout avatarHolder = new LinearLayout(this);
        avatarHolder.setGravity(Gravity.CENTER);
        avatarHolder.addView(avatar, new LinearLayout.LayoutParams(dp(170), dp(220)));
        panel.addView(avatarHolder);
        avatarHolder.setAlpha(0f); avatarHolder.setScaleX(.82f); avatarHolder.setScaleY(.82f); avatarHolder.setTranslationY(dp(18));
        avatarHolder.animate().alpha(1f).scaleX(1f).scaleY(1f).translationY(0).setDuration(620)
                .setInterpolator(new android.view.animation.OvershootInterpolator(1.25f)).start();
        addAvatarChoice(panel, "Ten rengim", new String[]{"Açık ten", "Buğday ten", "Esmer ten", "Koyu ten"}, "avatar_skin", avatar, 0);
        addAvatarChoice(panel, "Saç rengim", new String[]{"Kahverengi", "Siyah", "Sarı", "Kızıl", "Pembe"}, "avatar_hair", avatar, 1);
        addAvatarChoice(panel, "Saç modelim", new String[]{"Uzun saç", "Kısa saç", "At kuyruğu", "Kıvırcık"}, "avatar_style", avatar, 2);
        addAvatarChoice(panel, "Kıyafet rengim", new String[]{"Pembe", "Lila", "Mavi", "Yeşil", "Siyah"}, "avatar_outfit", avatar, 3);

        TextView goalTitle = label("Kilo hedefim 🎯");
        goalTitle.setTypeface(null, Typeface.BOLD);
        goalTitle.setTextSize(17);
        panel.addView(goalTitle);
        EditText target = new EditText(this);
        target.setHint("Hedef kilom (kg)");
        target.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        target.setText(prefs.getString("profile_target_weight", ""));
        panel.addView(target);
        TextView goalInfo = label(buildGoalText(currentWeight, target.getText().toString()));
        panel.addView(goalInfo);
        android.text.TextWatcher goalWatcher = new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            public void onTextChanged(CharSequence s, int st, int before, int count) {
                goalInfo.setText(buildGoalText(prefs.getString("profile_weight", ""), target.getText().toString()));
            }
            public void afterTextChanged(android.text.Editable e) {}
        };
        target.addTextChangedListener(goalWatcher);

        TextView historyTitle = label("Kilo geçmişim 📈");
        historyTitle.setTypeface(null, Typeface.BOLD);
        historyTitle.setTextSize(17);
        panel.addView(historyTitle);
        TextView explanation = label("Her ölçüm eklediğinde tarih ve kilon burada tabloya kaydedilir.");
        explanation.setTextSize(12);
        panel.addView(explanation);
        LinearLayout table = new LinearLayout(this);
        table.setOrientation(LinearLayout.VERTICAL);
        panel.addView(table);
        populateWeightTable(table, prefs.getString("weight_history", ""));

        Button addWeight = button("Bugünkü kilomu kaydet");
        addWeight.setOnClickListener(v -> {
            String value = prefs.getString("profile_weight", "").trim().replace(',', '.');
            String hValue = prefs.getString("profile_height", "").trim();
            try {
                double kg = Double.parseDouble(value);
                int cm = Integer.parseInt(hValue);
                if (kg < 25 || kg > 300 || cm < 100 || cm > 230) throw new NumberFormatException();
                String date = new SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(new Date());
                double bmi = kg / Math.pow(cm / 100.0, 2);
                String old = prefs.getString("weight_history", "");
                String record = date + "|" + kg + "|" + cm + "|" + String.format(Locale.US, "%.1f", bmi);
                String updated = old.isEmpty() ? record : record + "\n" + old;
                prefs.edit().putString("weight_history", updated).apply();
                populateWeightTable(table, updated);
                avatar.setBmi(bmi);
                Toast.makeText(this, "Kilon geçmiş tablosuna eklendi 🌷", Toast.LENGTH_SHORT).show();
            } catch (Exception ex) {
                Toast.makeText(this, "Önce Ayarlar bölümünden boyunu ve güncel kilonu kaydet.", Toast.LENGTH_SHORT).show();
            }
        });
        panel.addView(addWeight);

        Button saveGoal = button("Hedefimi kaydet");
        saveGoal.setOnClickListener(v -> {
            String t = target.getText().toString().trim().replace(',', '.');
            try {
                if (!t.isEmpty()) {
                    double val = Double.parseDouble(t);
                    if (val < 25 || val > 300) throw new NumberFormatException();
                    if (!prefs.contains("goal_start_weight")) prefs.edit().putString("goal_start_weight", prefs.getString("profile_weight", "")).apply();
                } else prefs.edit().remove("goal_start_weight").apply();
                prefs.edit().putString("profile_target_weight", t).apply();
                goalInfo.setText(buildGoalText(prefs.getString("profile_weight", ""), t));
                Toast.makeText(this, "Kilo hedefin kaydedildi 💗", Toast.LENGTH_SHORT).show();
            } catch (Exception ex) {
                Toast.makeText(this, "Hedef kilonu kontrol et.", Toast.LENGTH_SHORT).show();
            }
        });
        panel.addView(saveGoal);

        TextView note = label("Avatar görünümü sembolik bir çizimdir; gerçek vücut şeklini veya sağlık durumunu ölçmez.");
        note.setTextSize(12);
        panel.addView(note);
        new android.app.AlertDialog.Builder(this).setTitle("Avatarım 🌸")
                .setView(scroller).setPositiveButton("Kapat", null).show();
    }

    private void populateWeightTable(LinearLayout table, String history) {
        table.removeAllViews();
        LinearLayout header = new LinearLayout(this);
        header.setPadding(dp(8), dp(8), dp(8), dp(8));
        header.setBackgroundColor(0xFFFFE6EF);
        String[] heads = {"Tarih", "Kilo", "VKİ"};
        for (String h : heads) {
            TextView cell = label(h);
            cell.setTypeface(null, Typeface.BOLD);
            header.addView(cell, new LinearLayout.LayoutParams(0, -2, 1));
        }
        table.addView(header);
        if (history == null || history.trim().isEmpty()) {
            TextView empty = label("Henüz kilo kaydı yok. İlk ölçümünü ekleyebilirsin.");
            empty.setPadding(dp(8), dp(10), dp(8), dp(10));
            table.addView(empty);
            return;
        }
        for (String line : history.split("\\n")) {
            String[] parts = line.split("\\|");
            if (parts.length < 4) continue;
            LinearLayout row = new LinearLayout(this);
            row.setPadding(dp(8), dp(8), dp(8), dp(8));
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackgroundColor(Color.WHITE);
            String[] values = {parts[0], parts[1] + " kg", parts[3]};
            for (String value : values) {
                TextView cell = label(value);
                cell.setTextSize(12);
                row.addView(cell, new LinearLayout.LayoutParams(0, -2, 1));
            }
            table.addView(row);
        }
    }

    private double bmiFor(String weightText, String heightText) {
        try {
            double kg = Double.parseDouble(weightText.trim().replace(',', '.'));
            double cm = Double.parseDouble(heightText.trim().replace(',', '.'));
            if (kg <= 0 || cm <= 0) return -1;
            return kg / Math.pow(cm / 100.0, 2);
        } catch (Exception e) { return -1; }
    }

    private String bmiDescription(String weightText, String heightText) {
        double bmi = bmiFor(weightText, heightText);
        if (bmi < 0) return "Görünümü görmek için boy ve kilo bilgilerini gir.";
        String category = bmi < 18.5 ? "18,5 altı" : (bmi < 25 ? "18,5–24,9" : (bmi < 30 ? "25–29,9" : "30 ve üzeri"));
        return "Hesaplanan VKİ: " + String.format(Locale.getDefault(), "%.1f", bmi)
                + " · Yetişkin VKİ aralığı: " + category;
    }

    private String buildGoalText(String weightText, String targetText) {
        try {
            double current = Double.parseDouble(weightText.trim().replace(',', '.'));
            double target = Double.parseDouble(targetText.trim().replace(',', '.'));
            double diff = Math.abs(target - current);
            if (diff < 0.05) return "Hedef kilona ulaştın olarak görünüyor. 🌷";
            return "Hedefin: " + target + " kg · Hedefe kalan fark: " + String.format(Locale.getDefault(), "%.1f", diff) + " kg";
        } catch (Exception e) {
            return "İstersen bir kilo hedefi ekleyebilirsin; hedef belirlemek zorunlu değil.";
        }
    }

    private void populateWeightHistory(LinearLayout container, String history) {
        container.removeAllViews();
        if (history == null || history.trim().isEmpty()) {
            container.addView(label("Henüz ölçüm eklemedin."));
            return;
        }
        for (String line : history.split("\\n")) {
            String[] parts = line.split("\\|");
            if (parts.length >= 4) {
                LinearLayout row = new LinearLayout(this);
                row.setGravity(Gravity.CENTER_VERTICAL);
                AvatarView oldAvatar;
                try { oldAvatar = new AvatarView(this, Double.parseDouble(parts[3].replace(',', '.'))); }
                catch (Exception e) { oldAvatar = new AvatarView(this, -1); }
                row.addView(oldAvatar, new LinearLayout.LayoutParams(dp(48), dp(66)));
                TextView details = label(parts[0] + "\\n" + parts[1] + " kg · VKİ " + parts[3]);
                details.setTextSize(13);
                row.addView(details);
                container.addView(row);
            } else {
                TextView legacy = label(line);
                legacy.setTextSize(13);
                container.addView(legacy);
            }
        }
    }

    private String buildWeightHistory(String history) {
        if (history == null || history.trim().isEmpty()) return "Henüz ölçüm eklemedin.";
        StringBuilder out = new StringBuilder();
        for (String line : history.split("\n")) {
            String[] parts = line.split("\\|");
            if (parts.length >= 4) {
                out.append(parts[0]).append(" — ").append(parts[1]).append(" kg · VKİ ").append(parts[3]).append("\n");
            } else {
                out.append(line).append("\n");
            }
        }
        return out.toString().trim();
    }

    private class AvatarView extends View {
        private final android.graphics.Paint p=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private double bmi; private int skin,hair,style,outfit; private float pulse;
        private android.animation.ValueAnimator idle;
        private final int[] skins={0xFFFFDCCB,0xFFE8B58F,0xFFB97850,0xFF75452F};
        private final int[] hairs={0xFF684331,0xFF292126,0xFFE7BD55,0xFFB94F37,0xFFD77DA6};
        private final int[] outfits={0xFFC66C94,0xFF9A83C7,0xFF76A9D2,0xFF78A98A,0xFF514653};
        AvatarView(Context c,double v){super(c);bmi=v;skin=prefs.getInt("avatar_skin",0);hair=prefs.getInt("avatar_hair",0);style=prefs.getInt("avatar_style",0);outfit=prefs.getInt("avatar_outfit",0);setLayerType(View.LAYER_TYPE_SOFTWARE,null);}
        void setBmi(double v){bmi=v;animate().scaleX(.92f).scaleY(.92f).setDuration(120).withEndAction(()->animate().scaleX(1).scaleY(1).setDuration(400).setInterpolator(new android.view.animation.OvershootInterpolator()).start()).start();invalidate();}
        void setLook(int w,int v){if(w==0)skin=v;if(w==1)hair=v;if(w==2)style=v;if(w==3)outfit=v;animate().rotationY(15).setDuration(130).withEndAction(()->animate().rotationY(0).setDuration(280).start()).start();invalidate();}
        private void fill(int color){p.setShader(null);p.clearShadowLayer();p.setStyle(android.graphics.Paint.Style.FILL);p.setColor(color);}
        private void grad(float y1,float y2,int c1,int c2){p.setStyle(android.graphics.Paint.Style.FILL);p.setShader(new android.graphics.LinearGradient(0,y1,0,y2,c1,c2,android.graphics.Shader.TileMode.CLAMP));}
        private int shade(int c,float k){return Color.rgb(Math.min(255,(int)(Color.red(c)*k)),Math.min(255,(int)(Color.green(c)*k)),Math.min(255,(int)(Color.blue(c)*k)));}
        @Override protected void onAttachedToWindow(){super.onAttachedToWindow();if(idle==null){idle=android.animation.ValueAnimator.ofFloat(-1,1);idle.setDuration(1800);idle.setRepeatCount(-1);idle.setRepeatMode(android.animation.ValueAnimator.REVERSE);idle.addUpdateListener(v->{pulse=(float)v.getAnimatedValue();invalidate();});idle.start();}}
        @Override protected void onDetachedFromWindow(){if(idle!=null){idle.cancel();idle=null;}super.onDetachedFromWindow();}
        @Override protected void onDraw(android.graphics.Canvas c){
            super.onDraw(c);c.save();c.scale(getWidth()/190f,getHeight()/250f);c.translate(0,pulse*1.5f);
            int sk=skins[Math.max(0,Math.min(3,skin))],hc=hairs[Math.max(0,Math.min(4,hair))],cl=outfits[Math.max(0,Math.min(4,outfit))];
            float w=bmi<0?1f:(bmi<18.5?.88f:(bmi<25?1f:(bmi<30?1.10f:1.18f)));
            fill(0xFFFFEAF2);c.drawCircle(95,121,91,p);
            fill(0x338C526D);p.setShadowLayer(10,0,5,0x448C526D);c.drawOval(48,226,145,241,p);p.clearShadowLayer();
            grad(160,226,shade(sk,1.08f),shade(sk,.78f));c.drawRoundRect(70,158,92,226,11,11,p);c.drawRoundRect(99,158,121,226,11,11,p);p.setShader(null);
            grad(217,237,0xFFAD8195,0xFF594052);c.drawRoundRect(61,217,94,237,10,10,p);c.drawRoundRect(96,217,129,237,10,10,p);p.setShader(null);
            fill(0xFFFFDCE8);c.drawRoundRect(66,220,89,224,2,2,p);c.drawRoundRect(101,220,124,224,2,2,p);
            c.save();c.rotate(-8,62,137);grad(110,182,shade(sk,.8f),sk);c.drawRoundRect(43,108,69,181,13,13,p);c.restore();
            c.save();c.rotate(8,128,137);grad(110,182,sk,shade(sk,.8f));c.drawRoundRect(121,108,147,181,13,13,p);c.restore();
            float half=31*w;grad(101,185,shade(cl,1.32f),shade(cl,.67f));c.drawRoundRect(95-half,101,95+half,181,25,25,p);p.setShader(null);
            fill(0x55FFFFFF);c.drawRoundRect(95-half+7,112,95-half+13,164,4,4,p);fill(shade(cl,.82f));c.drawArc(95-half+2,145,95+half-2,191,0,180,false,p);
            grad(84,120,shade(sk,1.06f),shade(sk,.78f));c.drawRoundRect(82,82,108,120,8,8,p);p.setShader(null);
            fill(sk);c.drawOval(57,55,73,79,p);c.drawOval(117,55,133,79,p);fill(shade(hc,.72f));c.drawRoundRect(53,20,137,116,36,36,p);
            p.setShader(new android.graphics.RadialGradient(82,48,72,new int[]{shade(sk,1.16f),sk,shade(sk,.78f)},new float[]{0,.68f,1},android.graphics.Shader.TileMode.CLAMP));c.drawOval(64,27,126,106,p);p.setShader(null);
            grad(18,78,shade(hc,1.35f),shade(hc,.68f));c.drawArc(60,17,130,88,180,180,true,p);p.setShader(null);
            if(style==0){fill(hc);c.drawRoundRect(54,48,70,127,8,8,p);c.drawRoundRect(120,48,136,127,8,8,p);}else if(style==1){fill(hc);c.drawArc(60,18,130,75,180,180,true,p);}else if(style==2){fill(hc);c.drawCircle(140,53,14,p);c.drawRoundRect(121,32,133,96,7,7,p);}else{fill(hc);c.drawCircle(69,37,15,p);c.drawCircle(85,23,16,p);c.drawCircle(105,28,16,p);c.drawCircle(121,43,14,p);}
            fill(0x55FFFFFF);c.drawArc(68,23,111,62,195,90,false,p);
            fill(0xFF553B43);c.drawOval(81,63,86,70,p);c.drawOval(104,63,109,70,p);fill(Color.WHITE);c.drawCircle(82,64,1.4f,p);c.drawCircle(105,64,1.4f,p);
            fill(0x55F0789E);c.drawOval(70,74,82,81,p);c.drawOval(108,74,120,81,p);p.setColor(0xFFAD6575);p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(2.3f);c.drawArc(88,72,103,87,15,150,false,p);p.setStyle(android.graphics.Paint.Style.FILL);
            fill(0xFFFFD56F);c.drawCircle(130,95,4,p);fill(Color.WHITE);c.drawCircle(43,79,3,p);c.drawCircle(148,139,3,p);c.restore();
        }
    }

    private void addAvatarChoice(LinearLayout panel, String title, String[] options, String key, AvatarView avatar, int which) {
        TextView caption = label(title);
        caption.setTypeface(null, Typeface.BOLD);
        panel.addView(caption);
        Spinner spinner = new Spinner(this);
        setSpinner(spinner, options);
        spinner.setSelection(Math.max(0, Math.min(options.length-1, prefs.getInt(key, 0))));
        spinner.setOnItemSelectedListener(new SimpleItemListener(pos -> {
            prefs.edit().putInt(key, pos).apply();
            avatar.setLook(which, pos);
        }));
        panel.addView(spinner);
    }

    private void scheduleDailyReminder(String key, int hour, int minute, String message) {
        java.util.Calendar when = java.util.Calendar.getInstance();
        when.set(java.util.Calendar.HOUR_OF_DAY, hour);
        when.set(java.util.Calendar.MINUTE, minute);
        when.set(java.util.Calendar.SECOND, 0);
        when.set(java.util.Calendar.MILLISECOND, 0);
        if (when.getTimeInMillis() <= System.currentTimeMillis()) when.add(java.util.Calendar.DAY_OF_YEAR, 1);
        Intent intent = new Intent(this, ReminderReceiver.class);
        intent.putExtra("message", message);
        intent.putExtra("key", key);
        int request = key.hashCode();
        PendingIntent pi = PendingIntent.getBroadcast(this, request, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));
        AlarmManager alarm = (AlarmManager) getSystemService(ALARM_SERVICE);
        if (alarm != null) alarm.setInexactRepeating(AlarmManager.RTC_WAKEUP, when.getTimeInMillis(), AlarmManager.INTERVAL_DAY, pi);
    }

    private void cancelReminder(String key) {
        Intent intent = new Intent(this, ReminderReceiver.class);
        PendingIntent pi = PendingIntent.getBroadcast(this, key.hashCode(), intent,
                PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));
        AlarmManager alarm = (AlarmManager) getSystemService(ALARM_SERVICE);
        if (alarm != null) alarm.cancel(pi);
        pi.cancel();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel("mimoza_reminders", "Mimoza hatırlatıcıları", NotificationManager.IMPORTANCE_DEFAULT);
            channel.setDescription("Yemek, su ve ilaç hatırlatmaları");
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) manager.createNotificationChannel(channel);
        }
    }

    private void searchFoodCalories(String query, TextView status, LinearLayout results,
                                    TextView totalView, ProgressBar progress, TextView reference,
                                    TextView entriesView, Button searchButton) {
        int estimated = estimateMealCalories(query);
        if (estimated > 0) {
            addEstimatedMeal(query, estimated, status, results, totalView, progress, reference, entriesView, searchButton);
            return;
        }
        new Thread(() -> {
            java.net.HttpURLConnection connection = null;
            try {
                String urlText = "https://world.openfoodfacts.org/cgi/search.pl?search_terms="
                        + java.net.URLEncoder.encode(query, "UTF-8")
                        + "&search_simple=1&action=process&json=1&page_size=12"
                        + "&fields=product_name,nutriments,serving_size";
                java.net.URL url = new java.net.URL(urlText);
                connection = (java.net.HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(12000);
                connection.setReadTimeout(12000);
                connection.setRequestProperty("User-Agent", "MimozaAndroid/1.0 (food calorie lookup)");
                java.io.BufferedReader reader = new java.io.BufferedReader(
                        new java.io.InputStreamReader(connection.getInputStream(), "UTF-8"));
                StringBuilder responseText = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) responseText.append(line);
                reader.close();
                org.json.JSONObject response = new org.json.JSONObject(responseText.toString());
                org.json.JSONArray products = response.optJSONArray("products");
                java.util.ArrayList<String> names = new java.util.ArrayList<>();
                java.util.ArrayList<Integer> calories = new java.util.ArrayList<>();
                if (products != null) {
                    for (int i = 0; i < products.length(); i++) {
                        org.json.JSONObject product = products.optJSONObject(i);
                        if (product == null) continue;
                        String name = product.optString("product_name", "").trim();
                        org.json.JSONObject nutrients = product.optJSONObject("nutriments");
                        if (name.isEmpty() || nutrients == null) continue;
                        double kcal = nutrients.optDouble("energy-kcal_100g", Double.NaN);
                        if (Double.isNaN(kcal)) {
                            double kj = nutrients.optDouble("energy_100g", Double.NaN);
                            if (!Double.isNaN(kj)) kcal = kj / 4.184;
                        }
                        if (Double.isNaN(kcal) || kcal <= 0 || kcal > 900) continue;
                        names.add(name);
                        calories.add((int)Math.round(kcal));
                        if (names.size() >= 8) break;
                    }
                }
                runOnUiThread(() -> {
                    searchButton.setEnabled(true);
                    results.removeAllViews();
                    if (names.isEmpty()) {
                        status.setText("Hazır ürün veri tabanında bulamadım. Ev yapımı yemeklerde malzemeleri ayrı ayrı hesaplayabilirsin; örneğin tost için adında tost, kaşar, salam ve tereyağı geçsin.");
                        return;
                    }
                    int servingGrams = defaultFoodGrams(query);
                    int kcal = (int)Math.round(calories.get(0) * servingGrams / 100.0);
                    addEstimatedMeal(query, kcal, status, results, totalView, progress, reference, entriesView, searchButton);
                    status.setText("Veri tabanında eşleşen ürün bulundu. Yaklaşık " + kcal
                            + " kcal günlük toplamına eklendi (varsayılan porsiyon: " + servingGrams + " g).");
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    searchButton.setEnabled(true);
                    status.setText("İnternet bağlantısı veya veri tabanı hatası. Bağlantını kontrol edip tekrar dene.");
                });
            } finally {
                if (connection != null) connection.disconnect();
            }
        }).start();
    }


    private String normalizeFoodText(String value) {
        return java.text.Normalizer.normalize(value.toLowerCase(new Locale("tr", "TR")), java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                .replace('ı', 'i').replaceAll("[^a-z0-9 ]", " ").replaceAll("\\s+", " ").trim();
    }

    // Yaygın yiyecekler için çevrimdışı, standart porsiyon bazlı yaklaşık kalori verileri.
    private int estimateMealCalories(String query) {
        String q = normalizeFoodText(query);
        String[][] foods = {
            {"kasarli salamli tereyagli tost","436"},{"salamli kasarli tost","400"},{"kasarli tost","360"},{"sucuklu kasarli tost","480"},{"tost","350"},
            {"mercimek corbasi","160"},{"ezogelin corbasi","170"},{"domates corbasi","130"},{"tavuk corbasi","180"},{"yayla corbasi","150"},{"tarhana corbasi","160"},{"corba","150"},
            {"sahanda yumurta","220"},{"haslanmis yumurta","78"},{"peynirli omlet","300"},{"omlet","250"},{"menemen","250"},
            {"kuru fasulye","330"},{"nohut yemegi","320"},{"taze fasulye","180"},{"ispanak yemegi","170"},{"kiymali patates","300"},{"patates yemegi","230"},{"imam bayildi","220"},{"karniyarik","350"},{"yaprak sarma","250"},{"dolma","280"},{"kabak yemegi","180"},
            {"tavuk sote","320"},{"tavuk izgara","260"},{"kizarmis tavuk","380"},{"tavuk doner","450"},{"et doner","500"},{"iskender","750"},{"izgara kofte","320"},{"kofte","330"},{"ton balikli salata","300"},{"somon","350"},{"balik","280"},
            {"kiymali makarna","520"},{"peynirli makarna","470"},{"pirinc pilavi","330"},{"bulgur pilavi","280"},{"spagetti","380"},{"makarna","380"},{"manti","450"},{"lahmacun","280"},{"kiymali pide","550"},{"kasarli pide","520"},{"pide","450"},{"pizza","285"},{"hamburger","550"},{"patates kizartmasi","420"},{"doner","450"},
            {"mercimek koftesi","260"},{"cig kofte","300"},{"kisir","250"},{"cacik","120"},{"haydari","180"},
            {"sutlac","250"},{"kazandibi","280"},{"baklava","330"},{"kunefe","450"},{"revani","300"},{"kurabiye","160"},{"dondurma","210"},{"pasta","380"},{"kek","350"},
            {"tam yagli sut","150"},{"meyveli yogurt","180"},{"yogurt","150"},{"ayran","75"},{"kefir","130"},{"sut","125"},{"beyaz peynir","100"},{"kasar peyniri","120"},{"zeytin","60"},
            {"muz","105"},{"elma","95"},{"portakal","75"},{"mandalina","45"},{"armut","100"},{"cilek","50"},{"uzum","105"},{"avokado","240"},
            {"simit","320"},{"pogaca","300"},{"acma","350"},{"sandvic","350"},{"ekmek","80"}
        };
        int base = -1;
        for (String[] food : foods) {
            String key = normalizeFoodText(food[0]);
            if (q.contains(key)) { base = Integer.parseInt(food[1]); break; }
        }
        if (base < 0) return -1;
        int count = 1;
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("^(\\d+)").matcher(q);
        if (m.find()) {
            try { count = Math.max(1, Math.min(10, Integer.parseInt(m.group(1)))); }
            catch (Exception ignored) { count = 1; }
        }
        double scale = q.contains("yarim") ? 0.5 : (q.contains("buyuk") ? 1.25 : (q.contains("kucuk") ? 0.75 : 1.0));
        return Math.max(1, (int)Math.round(base * count * scale));
    }

    private int defaultFoodGrams(String query) {
        String q = normalizeFoodText(query);
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("^(\\d+)").matcher(q);
        int count = 1;
        if (m.find()) {
            try { count = Math.max(1, Math.min(10, Integer.parseInt(m.group(1)))); }
            catch (Exception ignored) { count = 1; }
        }
        int grams = 100;
        if (q.contains("bardak") || q.contains("kase")) grams = 200;
        else if (q.contains("tabak") || q.contains("porsiyon")) grams = 250;
        else if (q.contains("dilim")) grams = 30;
        else if (q.contains("adet") || q.contains("tane")) grams = 100;
        else if (q.contains("muz")) grams = 120;
        else if (q.contains("elma")) grams = 180;
        return grams * count;
    }

    private void addEstimatedMeal(String query, int kcal, TextView status, LinearLayout results,
                                  TextView totalView, ProgressBar progress, TextView reference,
                                  TextView entriesView, Button searchButton) {
        searchButton.setEnabled(true);
        results.removeAllViews();
        int total = prefs.getInt(activeDay + "_calorie_total", 0) + kcal;
        String old = prefs.getString(activeDay + "_calorie_entries", "");
        String time = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
        String entry = time + " · " + query + " — yaklaşık " + kcal + " kcal";
        String updated = old.isEmpty() ? entry : old + "\n" + entry;
        prefs.edit().putInt(activeDay + "_calorie_total", total)
                .putString(activeDay + "_calorie_entries", updated).apply();
        appendTimeline(activeDay, time + " — " + query + " yedim");
        totalView.setText("Bugün aldığın: " + total + " kcal");
        progress.setProgress(Math.min(2000, total));
        reference.setText("Genel yetişkin referansı: 2000 kcal/gün. Kalan: "
                + Math.max(0, 2000 - total) + " kcal (kişisel hedef değildir).");
        entriesView.setText(updated);
        status.setText("Yemek tanındı; standart porsiyon için yaklaşık kalori hesaplandı ve eklendi. 🌸");
        TextView result = label(query + " · yaklaşık " + kcal + " kcal");
        result.setTextSize(17);
        result.setTypeface(null, Typeface.BOLD);
        results.addView(result);
        animatePop(result, 0);
        showActionAnimation("🍓", "Afiyet olsun! +" + kcal + " kcal");
        TextView note = label("Tarif ve standart porsiyon üzerinden tahmindir; malzeme ve porsiyon büyüklüğüne göre değişebilir.");
        note.setTextSize(13);
        results.addView(note);
    }

    private void addWaterChoice(int ml, String day, TextView totalView) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        CheckBox check = new CheckBox(this);
        check.setText(ml + " ml");
        check.setTextColor(DARK);
        check.setTextSize(15);
        check.setButtonTintList(android.content.res.ColorStateList.valueOf(PINK));
        TextView countView = label("0 kez");
        countView.setGravity(Gravity.CENTER);
        Button minus = button("−");
        Button plus = button("+");
        Button twice = button("2x");
        Button thrice = button("3x");
        LinearLayout.LayoutParams control = new LinearLayout.LayoutParams(dp(42), dp(42));
        control.leftMargin = dp(3);
        LinearLayout.LayoutParams countParams = new LinearLayout.LayoutParams(dp(52), -2);
        countParams.leftMargin = dp(3);
        row.addView(check, new LinearLayout.LayoutParams(0, -2, 1));
        row.addView(minus, control);
        row.addView(countView, countParams);
        row.addView(plus, control);
        row.addView(twice, control);
        row.addView(thrice, control);
        addCard(row);
        String countKey = day + "_water_count_" + ml;
        final int[] count = {Math.max(0, prefs.getInt(countKey, 0))};
        final boolean[] updating = {false};
        Runnable refresh = () -> {
            countView.setText(count[0] + " kez");
            updating[0] = true;
            check.setChecked(count[0] > 0);
            updating[0] = false;
            int currentWater = prefs.getInt(day + "_water", 0);
            totalView.setText("Bugün kaydedilen: " + currentWater + " ml");
            animatePop(totalView, 0);
        };
        refresh.run();
        java.util.function.IntConsumer changeCount = amount -> {
            int next = Math.max(0, count[0] + amount);
            int difference = next - count[0];
            count[0] = next;
            if (difference > 0) {
                String time = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
                for (int j = 0; j < difference; j++) appendTimeline(day, time + " — " + ml + " ml su içtim");
            }
            prefs.edit().putInt(countKey, count[0])
                    .putInt(day + "_water", Math.max(0, prefs.getInt(day + "_water", 0) + difference * ml)).apply();
            refresh.run();
            if (difference > 0) showActionAnimation("💧", "Harika! " + (difference * ml) + " ml su içtin!");
            else if (difference < 0) showActionAnimation("↩️", "Su kaydı güncellendi");
        };
        check.setOnCheckedChangeListener((button, checked) -> {
            if (updating[0]) return;
            changeCount.accept(checked ? (count[0] == 0 ? 1 : 0) : -count[0]);
        });
        plus.setOnClickListener(v -> { animatePop(countView, 0); changeCount.accept(1); });
        minus.setOnClickListener(v -> changeCount.accept(-1));
        twice.setOnClickListener(v -> { animatePop(countView, 0); changeCount.accept(2); });
        thrice.setOnClickListener(v -> { animatePop(countView, 0); changeCount.accept(3); });
    }

    private GradientDrawable roundedBackground(int color, int radiusDp, int strokeColor) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(radiusDp));
        if (strokeColor != 0) shape.setStroke(dp(1), strokeColor);
        return shape;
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
        card.setAlpha(0f);
        card.setTranslationY(dp(12));
        card.animate().alpha(1f).translationY(0).setDuration(280).start();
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
        b.setOnTouchListener((view, event) -> {
            if (event.getAction() == android.view.MotionEvent.ACTION_DOWN) {
                view.animate().scaleX(.96f).scaleY(.96f).setDuration(80).start();
            } else if (event.getAction() == android.view.MotionEvent.ACTION_UP || event.getAction() == android.view.MotionEvent.ACTION_CANCEL) {
                view.animate().scaleX(1f).scaleY(1f).setDuration(180).setInterpolator(new android.view.animation.OvershootInterpolator(2f)).start();
            }
            return false;
        });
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

    @Override protected void onResume() {
        super.onResume();
        if (stepSensor != null && (android.os.Build.VERSION.SDK_INT < 29 || checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED)) {
            sensorManager.registerListener(this, stepSensor, SensorManager.SENSOR_DELAY_NORMAL);
        }
    }

    @Override protected void onPause() {
        super.onPause();
        if (sensorManager != null) sensorManager.unregisterListener(this);
    }

    @Override public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() != Sensor.TYPE_STEP_COUNTER || event.values.length == 0) return;
        String day = new SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(new Date());
        float totalSinceBoot = event.values[0];
        String baselineKey = day + "_step_baseline";
        if (!prefs.contains(baselineKey)) prefs.edit().putFloat(baselineKey, totalSinceBoot).apply();
        int steps = Math.max(0, (int)(totalSinceBoot - prefs.getFloat(baselineKey, totalSinceBoot)));
        prefs.edit().putInt(day + "_steps", steps).apply();
        if (stepsValue != null && day.equals(activeDay)) stepsValue.setText("Bugünkü adım: " + steps);
    }

    @Override public void onAccuracyChanged(Sensor sensor, int accuracy) {}

    private void animatePop(View view, long delay) {
        if (view == null) return;
        view.setAlpha(0f);
        view.setScaleX(0.88f);
        view.setScaleY(0.88f);
        view.animate().alpha(1f).scaleX(1f).scaleY(1f)
                .setStartDelay(delay).setDuration(320)
                .setInterpolator(new android.view.animation.OvershootInterpolator(1.2f))
                .start();
    }

    private void animateTap(View view) {
        if (view == null) return;
        view.animate().cancel();
        view.setScaleX(0.94f);
        view.setScaleY(0.94f);
        view.animate().scaleX(1f).scaleY(1f).setDuration(160)
                .setInterpolator(new android.view.animation.OvershootInterpolator(2f)).start();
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
