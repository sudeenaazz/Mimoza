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
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 42);
        }
        if (android.os.Build.VERSION.SDK_INT >= 29 && checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACTIVITY_RECOGNITION}, 41);
        }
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

        addSection("Kişisel profilim 🌷");
        EditText ageInput = new EditText(this);
        ageInput.setHint("Yaşın");
        ageInput.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        ageInput.setText(prefs.getString("profile_age", ""));
        addCard(ageInput);
        EditText heightInput = new EditText(this);
        heightInput.setHint("Boyun (cm) — örn. 170");
        heightInput.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        heightInput.setText(prefs.getString("profile_height", ""));
        addCard(heightInput);
        EditText weightInput = new EditText(this);
        weightInput.setHint("Kilon (kg) — örn. 55 veya 55,5");
        weightInput.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        weightInput.setText(prefs.getString("profile_weight", ""));
        addCard(weightInput);
        TextView profileStatus = label("Boy, kilo ve yaş bilgilerini girip kaydet. İstediğinde güncelleyebilirsin.");
        addCard(profileStatus);
        Button saveProfile = button("Bilgilerimi kaydet");
        saveProfile.setOnClickListener(v -> {
            String age = ageInput.getText().toString().trim();
            String height = heightInput.getText().toString().trim();
            String weight = weightInput.getText().toString().trim().replace(',', '.');
            if (age.isEmpty() || height.isEmpty() || weight.isEmpty()) {
                profileStatus.setText("Lütfen yaş, boy ve kilo alanlarının üçünü de doldur.");
                return;
            }
            try {
                int ageValue = Integer.parseInt(age);
                int heightValue = Integer.parseInt(height);
                double weightValue = Double.parseDouble(weight);
                if (ageValue < 13 || ageValue > 100 || heightValue < 100 || heightValue > 230 || weightValue < 25 || weightValue > 300) {
                    profileStatus.setText("Bilgileri kontrol et. Yaş, boy veya kilo aralık dışında görünüyor.");
                    return;
                }
                prefs.edit().putString("profile_age", age)
                        .putString("profile_height", height)
                        .putString("profile_weight", weight).apply();
                profileStatus.setText("Kaydedildi 🌸 Yaş: " + age + ", boy: " + height + " cm, kilo: " + weight + " kg");
                Toast.makeText(this, "Profilin kaydedildi.", Toast.LENGTH_SHORT).show();
            } catch (NumberFormatException ex) {
                profileStatus.setText("Lütfen sayısal ve geçerli değerler gir.");
            }
        });
        addCard(saveProfile);
        addTextCard("Bilgilerin yalnızca uygulamadaki önerileri düzenlemek için kullanılır. Kilo alma planı sağlık durumuna ve kişisel ihtiyaçlara göre değişebileceğinden Mimoza'nın menüsü genel öneridir; kesin diyet reçetesi değildir.");

        addSection("Sana uygun örnek günlük menü 🍓");
        addTextCard("Kahvaltı: Yumurta, peynir, zeytin, ekmek ve yanında süt veya yoğurt.");
        addTextCard("Ara öğün: Muzlu süt veya yoğurt, yanında ceviz ya da fındık.");
        addTextCard("Öğle: Ev yemeği (kurubaklagil, tavuk veya et), pilav/bulgur ve cacık.");
        addTextCard("Ara öğün: Peynirli tost veya meyveyle birlikte yoğurt.");
        addTextCard("Akşam: Sebze yemeği veya protein kaynağı, yanında makarna/pilav ve yoğurt.");
        addTextCard("Gece acıkırsan: Süt, kefir veya küçük bir sandviç. Porsiyonları iştahına göre ayarla; sevmediğin yiyecekleri başka seçeneklerle değiştirebilirsin.");

        addSection("Bugünkü öğünlerim");
        String today = new SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(new Date());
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
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView timeLabel = label(title + ": " + prefs.getString(key, "Kapalı"));
        row.addView(timeLabel, new LinearLayout.LayoutParams(0, -2, 1));
        Button set = button("Saat seç");
        set.setOnClickListener(v -> {
            java.util.Calendar now = java.util.Calendar.getInstance();
            new TimePickerDialog(this, (picker, hour, minute) -> {
                String time = String.format(Locale.getDefault(), "%02d:%02d", hour, minute);
                prefs.edit().putString(key, time).apply();
                scheduleDailyReminder(key, hour, minute, message);
                timeLabel.setText(title + ": " + time);
                Toast.makeText(this, "Hatırlatıcı " + time + " olarak ayarlandı.", Toast.LENGTH_SHORT).show();
            }, now.get(java.util.Calendar.HOUR_OF_DAY), now.get(java.util.Calendar.MINUTE), true).show();
        });
        Button off = button("Kapat");
        off.setOnClickListener(v -> {
            cancelReminder(key);
            prefs.edit().remove(key).apply();
            timeLabel.setText(title + ": Kapalı");
        });
        row.addView(set);
        row.addView(off);
        addCard(row);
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
        String normalizedQuery = java.text.Normalizer.normalize(query.toLowerCase(new Locale("tr", "TR")), java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
        if (normalizedQuery.contains("tost") && normalizedQuery.contains("salam")
                && (normalizedQuery.contains("kasar") || normalizedQuery.contains("peynir"))
                && (normalizedQuery.contains("tereyag") || normalizedQuery.contains("yagli"))) {
            showToastIngredientCalculator(query, status, results, totalView, progress, reference, entriesView, searchButton);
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
                    status.setText("Porsiyonunu gramla değil, günlük ölçülerle seç. Kalori değerleri yaklaşık hesaplanır:");
                    String[] portionLabels = {
                            "Yarım tabak (yaklaşık 125 g)", "1 tabak (yaklaşık 250 g)",
                            "Yarım kase (yaklaşık 100 g)", "1 kase (yaklaşık 200 g)",
                            "1 tane (yaklaşık 100 g)", "2 tane (yaklaşık 200 g)",
                            "3 tane (yaklaşık 300 g)", "1 dilim (yaklaşık 30 g)",
                            "2 dilim (yaklaşık 60 g)", "1 bardak (yaklaşık 200 g)",
                            "1 kupa (yaklaşık 250 g)"
                    };
                    int[] portionGrams = {125, 250, 100, 200, 100, 200, 300, 30, 60, 200, 250};
                    Spinner portionSpinner = new Spinner(this);
                    setSpinner(portionSpinner, portionLabels);
                    results.addView(portionSpinner);
                    for (int i = 0; i < names.size(); i++) {
                        final String foodName = names.get(i);
                        final int kcalPer100g = calories.get(i);
                        Button choice = button(foodName + " — " + kcalPer100g + " kcal / 100 g");
                        choice.setOnClickListener(v -> {
                            int selected = portionSpinner.getSelectedItemPosition();
                            int servingGrams = portionGrams[selected];
                            int kcal = (int)Math.round(kcalPer100g * servingGrams / 100.0);
                            int total = prefs.getInt(activeDay + "_calorie_total", 0) + kcal;
                            String oldEntries = prefs.getString(activeDay + "_calorie_entries", "");
                            String time = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
                            String entry = time + " · " + foodName + " — " + portionLabels[selected] + ", yaklaşık " + kcal + " kcal";
                            appendTimeline(activeDay, time + " — " + foodName + " yedim");
                            String updated = oldEntries.isEmpty() ? entry : oldEntries + "\\n" + entry;
                            prefs.edit().putInt(activeDay + "_calorie_total", total)
                                    .putString(activeDay + "_calorie_entries", updated).apply();
                            totalView.setText("Bugün aldığın: " + total + " kcal");
                            progress.setProgress(Math.min(2000, total));
                            reference.setText("Genel yetişkin referansı: 2000 kcal/gün. Kalan: "
                                    + Math.max(0, 2000 - total) + " kcal (kişisel hedef değildir).");
                            entriesView.setText(updated);
                            status.setText("Porsiyon eklendi: " + portionLabels[selected] + ". Kalori yaklaşık değerdir.");
                            results.removeAllViews();
                        });
                        results.addView(choice);
                    }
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

    private void showToastIngredientCalculator(String query, TextView status, LinearLayout results,
                                               TextView totalView, ProgressBar progress, TextView reference,
                                               TextView entriesView, Button searchButton) {
        runOnUiThread(() -> {
            searchButton.setEnabled(true);
            results.removeAllViews();
            status.setText("Ev yapımı tostunu malzemelerine ayırdım. Gramları kendi tostuna göre değiştirebilirsin; değerler yaklaşık kcal/100 g üzerinden hesaplanır.");
            String[] ingredientNames = {"Ekmek (2 dilim)", "Kaşar peyniri", "Salam", "Tereyağı"};
            int[] kcalPer100g = {265, 353, 330, 717};
            int[] defaultGrams = {60, 30, 30, 10};
            EditText[] gramsInputs = new EditText[ingredientNames.length];
            TextView[] lineTotals = new TextView[ingredientNames.length];
            for (int i = 0; i < ingredientNames.length; i++) {
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                TextView name = label(ingredientNames[i] + " · " + kcalPer100g[i] + " kcal/100 g");
                row.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
                EditText grams = new EditText(this);
                grams.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
                grams.setSingleLine(true);
                grams.setHint("gram");
                grams.setText(String.valueOf(defaultGrams[i]));
                grams.setEms(4);
                row.addView(grams);
                TextView kcal = label("≈ " + Math.round(kcalPer100g[i] * defaultGrams[i] / 100.0) + " kcal");
                row.addView(kcal);
                results.addView(row);
                gramsInputs[i] = grams;
                lineTotals[i] = kcal;
            }
            TextView estimate = label("Bu tost: yaklaşık 436 kcal");
            estimate.setTextSize(18);
            estimate.setTypeface(null, Typeface.BOLD);
            results.addView(estimate);
            Button calculate = button("Malzemeleri hesapla ve ekle");
            calculate.setOnClickListener(v -> {
                int sum = 0;
                int[] entered = new int[ingredientNames.length];
                try {
                    for (int i = 0; i < ingredientNames.length; i++) {
                        String raw = gramsInputs[i].getText().toString().trim();
                        if (raw.isEmpty()) raw = "0";
                        entered[i] = Integer.parseInt(raw);
                        if (entered[i] < 0 || entered[i] > 1000) throw new NumberFormatException();
                        int line = (int)Math.round(kcalPer100g[i] * entered[i] / 100.0);
                        sum += line;
                        lineTotals[i].setText("≈ " + line + " kcal");
                    }
                } catch (NumberFormatException ex) {
                    Toast.makeText(this, "Gram alanlarına 0–1000 arasında sayı gir.", Toast.LENGTH_SHORT).show();
                    return;
                }
                estimate.setText("Bu tost: yaklaşık " + sum + " kcal");
                int total = prefs.getInt(activeDay + "_calorie_total", 0) + sum;
                String oldEntries = prefs.getString(activeDay + "_calorie_entries", "");
                String time = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
                StringBuilder detail = new StringBuilder();
                for (int i = 0; i < ingredientNames.length; i++) {
                    if (entered[i] > 0) {
                        if (detail.length() > 0) detail.append(", ");
                        detail.append(ingredientNames[i]).append(" ").append(entered[i]).append(" g");
                    }
                }
                String entry = time + " · " + query + " — " + detail + ", yaklaşık " + sum + " kcal";
                String updated = oldEntries.isEmpty() ? entry : oldEntries + "\\n" + entry;
                appendTimeline(activeDay, time + " — tost yedim");
                prefs.edit().putInt(activeDay + "_calorie_total", total)
                        .putString(activeDay + "_calorie_entries", updated).apply();
                totalView.setText("Bugün aldığın: " + total + " kcal");
                progress.setProgress(Math.min(2000, total));
                reference.setText("Genel yetişkin referansı: 2000 kcal/gün. Kalan: "
                        + Math.max(0, 2000 - total) + " kcal (kişisel hedef değildir).");
                entriesView.setText(updated);
                status.setText("Tostun malzemeleri ayrı ayrı toplandı ve günlüğüne eklendi 🌸");
                results.removeAllViews();
            });
            results.addView(calculate);
        });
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
            totalView.setText("Bugün kaydedilen: " + prefs.getInt(day + "_water", 0) + " ml");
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
        };
        check.setOnCheckedChangeListener((button, checked) -> {
            if (updating[0]) return;
            changeCount.accept(checked ? (count[0] == 0 ? 1 : 0) : -count[0]);
        });
        plus.setOnClickListener(v -> changeCount.accept(1));
        minus.setOnClickListener(v -> changeCount.accept(-1));
        twice.setOnClickListener(v -> changeCount.accept(2));
        thrice.setOnClickListener(v -> changeCount.accept(3));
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

    private int dp(int n) { return (int)(n * getResources().getDisplayMetrics().density + 0.5f); }

    private interface PositionAction { void run(int position); }
    private static class SimpleItemListener implements AdapterView.OnItemSelectedListener {
        private final PositionAction action;
        SimpleItemListener(PositionAction a) { action = a; }
        public void onItemSelected(AdapterView<?> p, View v, int pos, long id) { action.run(pos); }
        public void onNothingSelected(AdapterView<?> p) {}
    }
}
