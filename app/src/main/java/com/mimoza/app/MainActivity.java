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
import android.webkit.WebView;
import android.webkit.WebSettings;
import android.webkit.WebViewClient;
import androidx.webkit.WebViewAssetLoader;
import android.webkit.WebResourceRequest;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import android.os.Build;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.net.HttpURLConnection;
import java.net.URL;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;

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
    private final android.os.Handler waterAnimationHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private int pendingWaterAnimationMl = 0;
    private final Runnable waterAnimationTask = () -> {
        int amount = pendingWaterAnimationMl;
        pendingWaterAnimationMl = 0;
        if (amount > 0) showWaterPourAnimation(amount);
    };
    private final String[] meals = {"Kahvaltı", "Ara öğün 1", "Öğle yemeği", "Ara öğün 2", "Akşam yemeği"};
    private final ArrayList<JSONObject> assistantHistory = new ArrayList<>();
    private static final String GEMINI_MODEL = "gemini-3.5-flash-lite";

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("mimoza", MODE_PRIVATE);
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        stepSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
        createNotificationChannel();
        cancelSavedReminderGroup("meal_reminder");
        cancelSavedReminderGroup("water_reminder");
        cancelSavedReminderGroup("journal_reminder");
        scheduleRandomJournalReminderIfMissing();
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
        box.setBackgroundColor(Color.rgb(253, 193, 200));
        ImageView sparkle = new ImageView(this);
        sparkle.setImageResource(R.drawable.mimoza_sparkle);
        sparkle.setScaleType(ImageView.ScaleType.FIT_CENTER);
        box.addView(sparkle, new LinearLayout.LayoutParams(dp(250), dp(250)));
        splash.setContentView(box);
        splash.show();
        if (splash.getWindow() != null) {
            splash.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
            splash.getWindow().setLayout(-1, -1);
        }
        box.postDelayed(() -> { if (!isFinishing() && splash.isShowing()) splash.dismiss(); }, 1600);
    }

    private void addHeartBalloonAnimation(LinearLayout splashRoot) {
        splashRoot.post(() -> {
            if(isFinishing()||splashRoot.getWidth()==0||splashRoot.getHeight()==0)return;
            final android.view.ViewGroupOverlay overlay=splashRoot.getOverlay();
            final int w=splashRoot.getWidth(),h=splashRoot.getHeight();
            final int[] colors={0xFFFF7EAD,0xFFFFB4D0,0xFFE98AB8,0xFFD9A5F0,0xFFFFD0E1,0xFFEC6F9F,0xFFFFC1D8};
            for(int i=0;i<8;i++){
                final TextView balloon=new TextView(this);
                balloon.setText("♥");balloon.setTextColor(colors[i%colors.length]);
                balloon.setTextSize(36+i%3*7);balloon.setGravity(Gravity.CENTER);
                balloon.setShadowLayer(dp(8),0,dp(3),0x66C65B8B);
                balloon.setAlpha(0f);
                int size=dp(58);
                balloon.measure(View.MeasureSpec.makeMeasureSpec(size,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(size,View.MeasureSpec.EXACTLY));
                balloon.layout(0,0,size,size);
                float x=dp(8)+(w-size-dp(16))*(i/8f);
                x=Math.max(0,Math.min(w-size,dp(8)+(i*dp(43))%(Math.max(dp(1),w-size))));
                balloon.offsetLeftAndRight((int)x);
                balloon.offsetTopAndBottom(h+dp(8));
                balloon.setScaleX(.65f);balloon.setScaleY(.65f);
                overlay.add(balloon);
                final int index=i;
                balloon.animate().alpha(1f).translationY(-h-dp(100))
                    .translationX((i%2==0?1:-1)*dp(18+(i%3)*10))
                    .rotation((i%2==0?1:-1)*(10+i%4*5))
                    .scaleX(1f).scaleY(1f).setStartDelay(i*115L)
                    .setDuration(2850+i%3*120L)
                    .setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator())
                    .withEndAction(()->overlay.remove(balloon)).start();
            }
        });
    }

    private void showActionAnimation(String emoji, String message) {
        if(root==null||isFinishing()||root.getWidth()==0||root.getHeight()==0)return;
        final android.view.ViewGroupOverlay overlay=root.getOverlay();
        final String[] symbols={"🍓","🍒","🍑","🧁","🍰","♡","✦","✨","🌸","💗","🍓","🍒","❀","💕","⭐","🍇","🫐","✧","💖","🍬"};
        final int[] colors={0xFFE58BAE,0xFFBE698F,0xFFF2B7CF,0xFFD9A1C0,0xFFFFC9DC,0xFFCB82A5};
        int width=root.getWidth(),height=root.getHeight();
        float cx=width/2f,cy=height/2f;
        for(int i=0;i<symbols.length;i++){
            final TextView particle=new TextView(this);
            particle.setText(symbols[i]);particle.setTextColor(colors[i%colors.length]);
            particle.setTextSize(i<6?30:22+i%4*4);particle.setGravity(Gravity.CENTER);
            particle.setShadowLayer(dp(5),0,dp(2),0x66D77FA5);particle.setAlpha(0f);
            int size=dp(i<6?54:44);
            particle.measure(View.MeasureSpec.makeMeasureSpec(size,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(size,View.MeasureSpec.EXACTLY));
            particle.layout(0,0,size,size);
            particle.offsetLeftAndRight((int)(cx-size/2));particle.offsetTopAndBottom((int)(cy-size/2));
            particle.setScaleX(.15f);particle.setScaleY(.15f);overlay.add(particle);
            double angle=Math.PI*2*i/symbols.length;
            float radius=Math.max(dp(70+(i%4)*25),Math.min(width,height)*.34f);
            float dx=(float)Math.cos(angle)*radius,dy=(float)Math.sin(angle)*radius;
            particle.animate().alpha(1f).scaleX(1f).scaleY(1f).translationX(dx).translationY(dy)
                .rotation((i%2==0?1:-1)*(95+i*9)).setStartDelay(i*20L).setDuration(850)
                .setInterpolator(new android.view.animation.OvershootInterpolator(1.15f))
                .withEndAction(()->particle.animate().alpha(0f).scaleX(.5f).scaleY(.5f)
                    .translationYBy(-dp(25)).setStartDelay(1850).setDuration(650)
                    .withEndAction(()->overlay.remove(particle)).start()).start();
        }
    }

    private void showChoiceBalloonAnimation(String emoji) {
        if (root == null || isFinishing() || root.getWidth() == 0 || root.getHeight() == 0) return;
        final android.view.ViewGroupOverlay overlay = root.getOverlay();
        final int w = root.getWidth(), h = root.getHeight();
        final String[] decorations = {emoji, emoji, emoji, emoji, "♡", "♡", "✦", "✧", "🌸", "✨", emoji, "♡", emoji, "✧"};
        final android.view.animation.Interpolator ease = new android.view.animation.AccelerateDecelerateInterpolator();
        for (int i = 0; i < decorations.length; i++) {
            final int size = dp(i % 4 == 0 ? 62 : (i % 3 == 0 ? 52 : 46));
            final TextView balloon = new TextView(this);
            balloon.setText(decorations[i]);
            balloon.setTextSize(decorations[i].equals(emoji) ? 27 : 22);
            balloon.setGravity(Gravity.CENTER);
            balloon.setBackground(roundedBackground(i % 3 == 0 ? 0xFFFFDCEB : 0xFFFFEFF5, 40, 0xFFE9A9C3));
            balloon.setElevation(dp(7));
            balloon.setAlpha(0f);
            balloon.setScaleX(.45f);
            balloon.setScaleY(.45f);
            balloon.measure(View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.EXACTLY));
            balloon.layout(0, 0, size, size);
            int left = Math.max(0, Math.min(w - size, (int)((i + .5f) * w / decorations.length) - size / 2));
            balloon.offsetLeftAndRight(left);
            balloon.offsetTopAndBottom(h - dp(8) + (i % 3) * dp(16));
            overlay.add(balloon);

            final TextView string = new TextView(this);
            string.setText("〰");
            string.setTextColor(0xFFDB91B0);
            string.setTextSize(15);
            string.setGravity(Gravity.CENTER);
            string.setAlpha(0f);
            int sw = dp(22), sh = dp(24);
            string.measure(View.MeasureSpec.makeMeasureSpec(sw, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(sh, View.MeasureSpec.EXACTLY));
            string.layout(0, 0, sw, sh);
            string.offsetLeftAndRight(left + size / 2 - sw / 2);
            string.offsetTopAndBottom(h + dp(42) + (i % 3) * dp(16));
            overlay.add(string);

            long delay = i * 65L;
            float drift = dp((i % 2 == 0 ? 1 : -1) * (12 + (i % 4) * 9));
            balloon.animate().alpha(1f).scaleX(1f).scaleY(1f)
                    .translationY(-h * (.70f + (i % 4) * .045f))
                    .translationX(drift).rotation((i % 2 == 0 ? 1 : -1) * (7 + i % 5))
                    .setStartDelay(delay).setDuration(3000 + (i % 3) * 250)
                    .setInterpolator(ease).withEndAction(() -> overlay.remove(balloon)).start();
            string.animate().alpha(.85f).translationY(-h * (.70f + (i % 4) * .045f))
                    .setStartDelay(delay).setDuration(3000 + (i % 3) * 250)
                    .setInterpolator(ease).withEndAction(() -> overlay.remove(string)).start();
        }
    }

    private void showFoodSparkleAnimation() {
        if(root==null||isFinishing()||root.getWidth()==0||root.getHeight()==0)return;
        final android.view.ViewGroupOverlay overlay=root.getOverlay();
        final String[] symbols={"✦","✧","✨","⋆","✦","♡","✧","✨","⋆","✦","✧","♡","✨","✦","⋆","✧"};
        final int[] colors={0xFFFFC4DC,0xFFE78DB5,0xFFFFE5A8,0xFFD9B4F0,0xFFFFFFFF};
        int w=root.getWidth(),h=root.getHeight();
        for(int i=0;i<symbols.length;i++){
            final TextView spark=new TextView(this);
            spark.setText(symbols[i]);spark.setTextColor(colors[i%colors.length]);
            spark.setTextSize(19+i%3*7);spark.setGravity(Gravity.CENTER);
            spark.setShadowLayer(dp(8),0,0,0x99E78DB5);spark.setAlpha(0f);
            int size=dp(38);
            spark.measure(View.MeasureSpec.makeMeasureSpec(size,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(size,View.MeasureSpec.EXACTLY));
            spark.layout(0,0,size,size);
            boolean horizontal=i%4<2;
            float x=horizontal?(i%2==0?dp(4):w-dp(42)):(i%2==0?w*.22f:w*.72f);
            float y=horizontal?(i%2==0?h*(.16f+(i%5)*.15f):h*(.12f+(i%5)*.16f)):(i%2==0?dp(8):h-dp(48));
            spark.offsetLeftAndRight((int)x);spark.offsetTopAndBottom((int)y);
            spark.setScaleX(.2f);spark.setScaleY(.2f);overlay.add(spark);
            float dx=(w/2f-x)*.10f,dy=(h/2f-y)*.10f;
            spark.animate().alpha(1f).scaleX(1.15f).scaleY(1.15f).translationX(dx).translationY(dy)
                .rotation((i%2==0?1:-1)*35).setStartDelay(i*28L).setDuration(520)
                .withEndAction(()->spark.animate().alpha(0f).scaleX(.45f).scaleY(.45f)
                    .setStartDelay(250).setDuration(520).withEndAction(()->overlay.remove(spark)).start()).start();
        }
    }

    private void queueWaterPourAnimation(int ml) {
        if (ml <= 0) return;
        pendingWaterAnimationMl += ml;
        waterAnimationHandler.removeCallbacks(waterAnimationTask);
        waterAnimationHandler.postDelayed(waterAnimationTask, 1000);
    }

    private void showWaterPourAnimation(int ml) {
        if(isFinishing()||getWindow()==null||ml<=0)return;
        final View decor=getWindow().getDecorView();
        decor.post(()->{
            if(isFinishing()||!(decor instanceof android.view.ViewGroup))return;
            final android.view.ViewGroup host=(android.view.ViewGroup)decor;
            final WaterPourView water=new WaterPourView(this,ml);
            android.widget.FrameLayout.LayoutParams lp=new android.widget.FrameLayout.LayoutParams(-1,dp(292),Gravity.BOTTOM);
            lp.leftMargin=dp(8);lp.rightMargin=dp(8);lp.bottomMargin=dp(10);
            host.addView(water,lp);
            water.bringToFront();
            water.start(()->{if(water.getParent() instanceof android.view.ViewGroup)((android.view.ViewGroup)water.getParent()).removeView(water);});
        });
    }

    private class WaterPourView extends View {
        private final android.graphics.Paint p=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final int amount;
        private float progress=0f;
        private android.animation.ValueAnimator animator;
        WaterPourView(Context c,int ml){super(c);amount=ml;setLayerType(View.LAYER_TYPE_HARDWARE,null);setClickable(false);}
        void start(Runnable done){
            animator=android.animation.ValueAnimator.ofFloat(0f,1f);
            animator.setDuration(Math.max(2800,Math.min(5400,amount*7L)));
            animator.setInterpolator(new android.view.animation.LinearInterpolator());
            animator.addUpdateListener(v->{progress=(float)v.getAnimatedValue();invalidate();});
            animator.addListener(new android.animation.AnimatorListenerAdapter(){
                @Override public void onAnimationEnd(android.animation.Animator a){postDelayed(done,450);}
            });
            animator.start();
        }
        private void paint(int color){p.setStyle(android.graphics.Paint.Style.FILL);p.setColor(color);p.setShader(null);p.setStrokeCap(android.graphics.Paint.Cap.ROUND);p.setStrokeJoin(android.graphics.Paint.Join.ROUND);}
        @Override protected void onDraw(android.graphics.Canvas c){
            super.onDraw(c);
            float w=getWidth(),h=getHeight();
            c.save();
            android.graphics.RectF card=new android.graphics.RectF(dp(2),dp(2),w-dp(2),h-dp(2));
            p.setShader(new android.graphics.LinearGradient(0,0,w,h,0xFFFFFCFE,0xFFFFEAF3,android.graphics.Shader.TileMode.CLAMP));
            c.drawRoundRect(card,dp(26),dp(26),p);p.setShader(null);
            p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(dp(1));p.setColor(0xFFF1D0DF);
            c.drawRoundRect(card,dp(26),dp(26),p);
            p.setStyle(android.graphics.Paint.Style.FILL);p.setTextAlign(android.graphics.Paint.Align.CENTER);
            p.setTypeface(android.graphics.Typeface.create("sans-serif-rounded",android.graphics.Typeface.BOLD));
            p.setTextSize(dp(17));p.setColor(0xFFB65F89);c.drawText("SÜRAHİDEN BARDAĞA",w/2f,dp(29),p);
            p.setTypeface(android.graphics.Typeface.create("sans-serif",android.graphics.Typeface.NORMAL));
            p.setTextSize(dp(12));p.setColor(0xFF91677D);c.drawText("+"+amount+" ml su ekleniyor",w/2f,dp(49),p);

            // Cartoon pitcher on the LEFT, angled toward the glass.
            float jugCx=w*.285f,jugCy=h*.57f;
            c.save();c.rotate(-13,jugCx,jugCy);
            android.graphics.RectF body=new android.graphics.RectF(w*.13f,dp(104),w*.39f,dp(232));
            android.graphics.Path jug=new android.graphics.Path();
            jug.moveTo(body.left+dp(10),body.top+dp(5));jug.lineTo(body.right-dp(13),body.top+dp(5));
            jug.lineTo(body.right-dp(4),body.top+dp(22));jug.lineTo(body.right-dp(12),body.bottom-dp(10));
            jug.quadTo(body.centerX(),body.bottom+dp(2),body.left+dp(8),body.bottom-dp(10));
            jug.lineTo(body.left+dp(2),body.top+dp(22));jug.close();
            p.setShadowLayer(dp(5),0,dp(3),0x3372AFC8);
            p.setShader(new android.graphics.LinearGradient(body.left,body.top,body.right,body.bottom,
                new int[]{0xFFF9FEFF,0xFFD8F2FA,0xFFB6E2F0},null,android.graphics.Shader.TileMode.CLAMP));
            c.drawPath(jug,p);p.setShader(null);p.clearShadowLayer();
            p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(dp(3));p.setColor(0xFF8FC7DB);c.drawPath(jug,p);
            c.save();c.clipPath(jug);
            float jugWaterY=body.top+dp(62);
            p.setShader(new android.graphics.LinearGradient(0,jugWaterY,0,body.bottom,0xAA8BDCF4,0xFF55B7E1,android.graphics.Shader.TileMode.CLAMP));
            c.drawRect(body.left,jugWaterY,body.right,body.bottom,p);p.setShader(null);
            p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(dp(2));p.setColor(0xAAFFFFFF);
            c.drawLine(body.left+dp(8),jugWaterY,body.right-dp(9),jugWaterY,p);c.restore();
            p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(dp(8));p.setColor(0xFF9BCFE0);
            c.drawRoundRect(w*.34f,dp(103),w*.435f,dp(128),dp(7),dp(7),p);
            p.setStrokeWidth(dp(7));p.setColor(0xFF9BCFE0);
            c.drawRoundRect(w*.355f,dp(139),w*.475f,dp(205),dp(27),dp(27),p);
            p.setStrokeWidth(dp(3));p.setColor(0xFFEAF9FD);
            c.drawRoundRect(w*.37f,dp(145),w*.46f,dp(199),dp(22),dp(22),p);
            p.setStrokeWidth(dp(4));p.setColor(0xCCFFFFFF);
            c.drawLine(body.left+dp(15),body.top+dp(24),body.left+dp(19),body.bottom-dp(27),p);
            c.restore();

            // Transparent tumbler on the RIGHT; the liquid rises as the animation runs.
            float gx=w*.625f,gy=dp(99),gw=Math.min(dp(88),w*.245f),gh=dp(132);
            float gb=gy+gh,inner=dp(8),fraction=Math.min(1f,amount/500f);
            float poured=Math.max(0f,Math.min(1f,(progress-.12f)/.76f));
            float liquid=fraction*poured;
            android.graphics.Path glass=new android.graphics.Path();
            glass.moveTo(gx,gy);glass.lineTo(gx+gw,gy);glass.lineTo(gx+gw-dp(10),gb-dp(3));
            glass.quadTo(gx+gw/2,gb+dp(5),gx+dp(10),gb-dp(3));glass.close();
            p.setShadowLayer(dp(4),0,dp(2),0x2272AFC8);paint(0x66FFFFFF);c.drawPath(glass,p);p.clearShadowLayer();
            c.save();c.clipPath(glass);
            float waterY=gb-inner-(gh-dp(14))*liquid;
            p.setShader(new android.graphics.LinearGradient(gx,waterY,gx+gw,gb,0xFFD4F5FF,0xFF58BDE5,android.graphics.Shader.TileMode.CLAMP));
            c.drawRect(gx,waterY,gx+gw,gb+dp(5),p);p.setShader(null);
            p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(dp(2));p.setColor(0xDDFFFFFF);
            c.drawLine(gx+dp(7),waterY,gx+gw-dp(7),waterY,p);c.restore();
            p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(dp(3));p.setColor(0xFF8FC7DB);c.drawPath(glass,p);
            p.setStrokeWidth(dp(2));p.setColor(0xAAFFFFFF);c.drawLine(gx+dp(9),gy+dp(12),gx+dp(13),gb-dp(18),p);
            p.setStrokeWidth(dp(2));p.setColor(0xFF9CCFE0);
            for(int mark=100;mark<=500;mark+=100){float yy=gb-inner-(gh-dp(14))*(mark/500f);c.drawLine(gx+gw-dp(15),yy,gx+gw-dp(8),yy,p);}

            // A curved stream and small droplets visibly travel from pitcher to glass.
            if(progress>.08f&&progress<.94f){
                float sx=w*.405f,sy=dp(120),ex=gx+gw*.50f,ey=Math.max(gy+dp(8),waterY);
                float sway=(float)Math.sin(progress*18)*dp(3);
                android.graphics.Path stream=new android.graphics.Path();
                stream.moveTo(sx,sy);stream.cubicTo(sx+dp(13),sy+dp(20),ex-dp(12)+sway,ey-dp(17),ex,ey);
                p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeCap(android.graphics.Paint.Cap.ROUND);
                p.setStrokeWidth(dp(7));p.setColor(0xFF69C7EA);c.drawPath(stream,p);
                p.setStrokeWidth(dp(2));p.setColor(0xCCFFFFFF);c.drawPath(stream,p);
                for(int i=0;i<3;i++){
                    float t=(progress*2.8f+i*.31f)%1f,dx=sx+(ex-sx)*t;
                    float dy=sy+(ey-sy)*t+dp(12)*(float)Math.sin(t*Math.PI);
                    paint(0xFF79CDEB);c.drawCircle(dx,dy,dp(2),p);
                }
            }
            p.setStyle(android.graphics.Paint.Style.FILL);p.setTextAlign(android.graphics.Paint.Align.CENTER);
            p.setTypeface(android.graphics.Typeface.create("sans-serif-rounded",android.graphics.Typeface.BOLD));
            p.setTextSize(dp(14));p.setColor(0xFFB65F89);
            c.drawText(progress>=.94f?"Tamamlandı! ✨":"Bardağa doluyor…",w/2f,h-dp(22),p);
            c.restore();
        }
        @Override protected void onDetachedFromWindow(){if(animator!=null)animator.cancel();super.onDetachedFromWindow();}
    }

    private void addSplashSparkles(LinearLayout box) {
        final String[] symbols = {"♡","✦","✧","♥","✨","❀","✿","⋆","🌸","💕","⭐","🦋","💗","🌷","✧","♥","♡","✿","✨","⋆","🩷","❁","💫","🌼","🫧","💖"};
        final int[] colors = {0xFFE99AB9,0xFFCB79A0,0xFFF0B8CF,0xFFE7A2BD,0xFFBE698F};
        box.post(() -> {
            int width=box.getWidth(),height=box.getHeight();
            if(width<=0||height<=0)return;
            float cx=width/2f,cy=height/2f;
            for(int i=0;i<symbols.length;i++){
                final TextView star=new TextView(this);
                star.setText(symbols[i]);star.setTextColor(colors[i%colors.length]);
                star.setTextSize(i%4==0?31:22+i%3*4);star.setGravity(Gravity.CENTER);
                star.setShadowLayer(dp(6),0,dp(2),0x66D77FA5);star.setAlpha(0f);
                int size=dp(46);
                star.measure(View.MeasureSpec.makeMeasureSpec(size,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(size,View.MeasureSpec.EXACTLY));
                star.layout(0,0,size,size);
                star.offsetLeftAndRight((int)(cx-size/2));star.offsetTopAndBottom((int)(cy-size/2));
                star.setScaleX(.15f);star.setScaleY(.15f);box.getOverlay().add(star);
                double angle=Math.PI*2*i/symbols.length;
                float radius=Math.max(dp(65+(i%5)*23),Math.min(width,height)*.37f);
                float tx=(float)Math.cos(angle)*radius,ty=(float)Math.sin(angle)*radius;
                star.animate().alpha(1f).scaleX(1f+(i%3)*.12f).scaleY(1f+(i%3)*.12f)
                    .translationX(tx).translationY(ty).rotation((i%2==0?1:-1)*(100+i*11))
                    .setStartDelay(i*24L).setDuration(1050+(i%4)*130L)
                    .setInterpolator(new android.view.animation.OvershootInterpolator(1.05f))
                    .withEndAction(()->star.animate().translationYBy(dp(24)).alpha(0f)
                        .setStartDelay(2300).setDuration(850)
                        .withEndAction(()->box.getOverlay().remove(star)).start()).start();
            }
        });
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
        Button progressTab = button("↗\\nİlerlemem");
        homeTab.setTextSize(11); progressTab.setTextSize(11);
        homeTab.setOnClickListener(v -> scroll.smoothScrollTo(0, 0));
        progressTab.setOnClickListener(v -> openProgress());
        bottomNav.addView(homeTab, new LinearLayout.LayoutParams(0, dp(58), 1));
        bottomNav.addView(progressTab, new LinearLayout.LayoutParams(0, dp(58), 1));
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
        calorieProgress.setProgressDrawable(createCuteCalorieBar());
        calorieProgress.setMinimumHeight(dp(18));
        calorieProgress.setPadding(0, dp(3), 0, dp(3));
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
        addTextCard("Yalnızca belirlediğin ilaç saatlerinde bildirim alırsın. 💊");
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
        String[] appetiteOptions = {"Seç", "İyiydi 🍓", "Orta düzeydeydi 🍽️", "Azdı 🥣", "Değişkendi 🎢"};
        String[] appetiteEmojis = {"", "🍓", "🍽️", "🥣", "🎢"};
        setSpinner(appetite, appetiteOptions);
        appetite.setSelection(prefs.getInt(today + "_appetite", 0));
        final boolean[] appetiteTouched = {false};
        appetite.setOnTouchListener((v, event) -> {
            if (event.getAction() == android.view.MotionEvent.ACTION_DOWN) appetiteTouched[0] = true;
            return false;
        });
        appetite.setOnItemSelectedListener(new SimpleItemListener(pos -> {
            prefs.edit().putInt(today + "_appetite", pos).apply();
            if (appetiteTouched[0] && pos > 0 && pos < appetiteEmojis.length) showChoiceBalloonAnimation(appetiteEmojis[pos]);
            appetiteTouched[0] = false;
        }));
        addCard(appetite);

        TextView moodLabel = label("Enerjim / ruh hâlim");
        addCard(moodLabel);
        Spinner mood = new Spinner(this);
        String[] moodOptions = {"Seç", "İyiydi 😄", "Normaldi 🙂", "Yorgundum 😴", "Zor bir gündü 🥺"};
        String[] moodEmojis = {"", "😄", "🙂", "😴", "🥺"};
        setSpinner(mood, moodOptions);
        mood.setSelection(prefs.getInt(today + "_mood", 0));
        final boolean[] moodTouched = {false};
        mood.setOnTouchListener((v, event) -> {
            if (event.getAction() == android.view.MotionEvent.ACTION_DOWN) moodTouched[0] = true;
            return false;
        });
        mood.setOnItemSelectedListener(new SimpleItemListener(pos -> {
            prefs.edit().putInt(today + "_mood", pos).apply();
            if (moodTouched[0] && pos > 0 && pos < moodEmojis.length) showChoiceBalloonAnimation(moodEmojis[pos]);
            moodTouched[0] = false;
        }));
        addCard(mood);

        addSection("Günlük özetim ve önerilerim 🌷");
        addTextCard("Gün sonunda butona basarak yediklerini, su tüketimini, öğünlerini ve gün içindeki durumunu özetleyebilirsin. Öneriler genel bilgilendirmedir.");
        TextView dailySummary = label("Henüz özet oluşturmadın. Gün içindeki kayıtlarını tamamladıktan sonra özetini oluşturabilirsin.");
        dailySummary.setTextSize(14);
        addCard(dailySummary);
        Button createSummary = button("Bugünün özetini oluştur ✨");
        createSummary.setOnClickListener(v -> dailySummary.setText(cleanDisplayText(buildDailySummary(today))));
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
        addMimozaPlusFeatures(today);
        setContentView(root);
        addAssistantBubble();
    }



    private android.graphics.drawable.Drawable createCuteCalorieBar() {
        android.graphics.drawable.GradientDrawable track = new android.graphics.drawable.GradientDrawable();
        track.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
        track.setColor(0xFFFFE5EF);
        track.setCornerRadius(dp(30));
        android.graphics.drawable.GradientDrawable fill = new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{0xFFF5A9C7, 0xFFE982AF, 0xFFC96D99});
        fill.setCornerRadius(dp(30));
        android.graphics.drawable.ClipDrawable clipped = new android.graphics.drawable.ClipDrawable(
                fill, Gravity.LEFT, android.view.Gravity.HORIZONTAL_GRAVITY_MASK);
        android.graphics.drawable.LayerDrawable layers = new android.graphics.drawable.LayerDrawable(
                new android.graphics.drawable.Drawable[]{track, clipped});
        layers.setId(0, android.R.id.background);
        layers.setId(1, android.R.id.progress);
        return layers;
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
        out.append("\\n\\n💗 BUGÜNÜN KÜÇÜK KAZANIMI");
        if (eatenMeals > 0) out.append("\\nÖğünlerinden ").append(eatenMeals).append(" tanesini kaydetmişsin. Kendine düzenli bakmak için attığın bu küçük adım değerli!");
        else out.append("\\nBugün henüz öğün kaydı yok. Kayıt tutamadıysan sorun değil; yarın yeniden başlayabilirsin.");
        if (water > 0) out.append("\\nSu takibini de yapmışsın; harika. Su içmeyi gün içine yayman yeterli.");
        if (steps > 0) out.append("\\nHareket kaydın da var: ").append(steps).append(" adım. Hareketin yalnızca sayıdan ibaret değil, iyi hissetmen de önemli.");
        if (!foodLog.isEmpty()) out.append("\\nYemeklerini kaydetmen, kendi alışkanlıklarını fark etmene yardımcı olabilir.");

        out.append("\\n\\n🌷 YARIN İÇİN SANA MİNİK ÖNERİLER");
        if (eatenMeals < meals.length) out.append("\\n• ").append(missing).append(" kaydı eksik görünüyor. Yarın öğünlerini hatırladıkça işaretleyebilir, acıktığında kendine uygun bir öğün veya ara öğün hazırlayabilirsin.");
        else out.append("\\n• Öğünlerini düzenli kaydetmişsin. Yarın da açlık-tokluk sinyallerini dinleyerek esnek bir düzen sürdür.");
        if (water < 500) out.append("\\n• Su kaydın az görünüyor. Yarın yanında sevdiğin bir matara bulundurup gün içinde ara ara su içmeyi deneyebilirsin.");
        else out.append("\\n• Su içmeyi tek seferde tamamlamaya çalışma; gün içine yaymak daha rahat olabilir.");
        if (appetite == 3 || appetite == 4) out.append("\\n• İştahın bugün az veya değişkendi. Yarın daha kolay tüketebileceğin küçük, sevdiğin seçenekleri hazır bulundurabilirsin. Bu durum sürerse sağlık uzmanına danış.");
        else if (appetite == 1) out.append("\\n• İştahının iyi olduğunu belirtmişsin. Yarın da çeşitli ve keyif aldığın yiyeceklere yer verebilirsin.");
        if (mood == 3 || mood == 4) out.append("\\n• Bugün yorucu geçmiş olabilir. Yarın kendine kısa bir mola, sevdiğin bir aktivite ve yeterli dinlenme zamanı ayır.");
        else out.append("\\n• Yarın kendine iyi gelecek küçük bir şey planla: kısa bir yürüyüş, sevdiğin müzik veya sakin bir mola.");
        if (steps == 0) out.append("\\n• Adım kaydı görünmüyor; sensör veya izin kaynaklı olabilir. İstersen yarın keyif aldığın hafif bir hareket seçebilirsin, adım hedefi koymak zorunda değilsin.");
        if (calories > 0) out.append("\\n• Kalori toplamı yalnızca eklediğin yiyecekleri gösterir; eksik kayıtlar olabilir. 2000 kcal genel bir referanstır, kişisel hedef veya ulaşılması gereken bir sayı değildir.");
        else out.append("\\n• Kalori kaydı tutmak zorunda değilsin. İstersen yarın yalnızca yediklerini not ederek başlayabilirsin.");
        out.append("\\n\\n✨ Yarın için küçük görev: Kendine iyi gelecek tek bir alışkanlık seç ve bunu yapabildiğinde kendini takdir et.");
        out.append("\\n\\nNot: Öneriler yalnızca uygulamaya girdiğin kayıtlara dayalı genel fikirlerdir; tıbbi değerlendirme veya kişiye özel diyet planı değildir.");
        return out.toString();
    }

    private void appendTimeline(String day, String entry) {
        String key = day + "_timeline";
        String old = prefs.getString(key, "");
        String updated = old.isEmpty() ? entry : old + "\n" + entry;
        prefs.edit().putString(key, updated).apply();
        if (timelineView != null && day.equals(activeDay)) timelineView.setText(cleanDisplayText(updated));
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
            showMimozaTimePicker(now, (hour, minute) -> {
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
            });
        });
        holder.addView(add);
        refresh[0].run();
        addCard(holder);
    }


    private interface MimozaTimeAction { void onTime(int hour, int minute); }

    private void showMimozaTimePicker(java.util.Calendar initial, MimozaTimeAction action) {
        final android.app.Dialog dialog=new android.app.Dialog(this);
        LinearLayout panel=new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(22),dp(20),dp(22),dp(18));
        GradientDrawable bg=new GradientDrawable();
        bg.setColor(0xFFFFF7FA);bg.setCornerRadius(dp(28));bg.setStroke(dp(1),0xFFF1D5E1);
        panel.setBackground(bg);
        TextView title=label("🌸 Hatırlatma saati");
        title.setTextSize(20);title.setTypeface(null,Typeface.BOLD);title.setTextColor(PINK);
        title.setGravity(Gravity.CENTER);panel.addView(title);
        TextView hint=label("Saatini seç, Mimoza hatırlatsın ✨");
        hint.setTextSize(13);hint.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(-1,-2);hp.topMargin=dp(6);hp.bottomMargin=dp(12);panel.addView(hint,hp);
        LinearLayout wheels=new LinearLayout(this);wheels.setGravity(Gravity.CENTER);
        NumberPicker hours=new NumberPicker(this);hours.setMinValue(0);hours.setMaxValue(23);hours.setFormatter(v->String.format(Locale.getDefault(),"%02d",v));hours.setValue(initial.get(java.util.Calendar.HOUR_OF_DAY));hours.setWrapSelectorWheel(true);
        NumberPicker minutes=new NumberPicker(this);minutes.setMinValue(0);minutes.setMaxValue(59);minutes.setFormatter(v->String.format(Locale.getDefault(),"%02d",v));minutes.setValue(initial.get(java.util.Calendar.MINUTE));minutes.setWrapSelectorWheel(true);
        wheels.addView(hours,new LinearLayout.LayoutParams(dp(90),dp(150)));
        TextView colon=label(":");colon.setTextSize(26);colon.setTextColor(PINK);wheels.addView(colon);
        wheels.addView(minutes,new LinearLayout.LayoutParams(dp(90),dp(150)));
        panel.addView(wheels);
        LinearLayout actions=new LinearLayout(this);actions.setGravity(Gravity.CENTER);actions.setOrientation(LinearLayout.HORIZONTAL);
        Button cancel=button("Vazgeç");Button ok=button("Saati seç");
        LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(0,dp(48),1);bp.setMargins(dp(4),dp(10),dp(4),0);
        actions.addView(cancel,new LinearLayout.LayoutParams(bp));actions.addView(ok,new LinearLayout.LayoutParams(bp));
        panel.addView(actions);
        cancel.setOnClickListener(v->dialog.dismiss());
        ok.setOnClickListener(v->{action.onTime(hours.getValue(),minutes.getValue());dialog.dismiss();});
        dialog.setContentView(panel);
        if(dialog.getWindow()!=null)dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        dialog.show();
        if(dialog.getWindow()!=null)dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        dialog.getWindow().setLayout(Math.min(getResources().getDisplayMetrics().widthPixels-dp(40),dp(360)),-2);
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
        final int[] menuVariant = {Math.floorMod(prefs.getInt(today + "_menu_variant", 0), weekly.length)};
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        Runnable renderDailyMenu = () -> {
            list.removeAllViews();
            int dayIndex = (int)(java.util.concurrent.TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis()) % weekly.length);
            dayIndex = (dayIndex + menuVariant[0]) % weekly.length;
            for (int i = 0; i < weekly[dayIndex].length; i++) {
                String item = weekly[dayIndex][i][0] + ": " + weekly[dayIndex][i][1];
                addPlanCheck(list, today, "sample_v" + menuVariant[0] + "_" + i, item);
            }
        };
        renderDailyMenu.run();
        addCard(list);
        Button refreshMenu = button("↻ Diyet listesini yenile");
        refreshMenu.setOnClickListener(v -> {
            menuVariant[0] = (menuVariant[0] + 1) % weekly.length;
            prefs.edit().putInt(today + "_menu_variant", menuVariant[0]).apply();
            renderDailyMenu.run();
            animatePop(list, 0);
            Toast.makeText(this, "Yeni örnek liste hazır 🌷", Toast.LENGTH_SHORT).show();
        });
        addCard(refreshMenu);

        addSection("Evdeki malzemelerimle menü 🍓");
        addTextCard("Evde bulunan malzemeleri virgülle ayırarak yaz. Mimoza, elindeki malzemelere uyan kahvaltı, öğle, akşam ve ara öğün fikirleri oluştursun. İnternetsiz de çalışır.");
        EditText pantryInput = new EditText(this);
        pantryInput.setHint("Örn. yumurta, yoğurt, patates, makarna, muz");
        pantryInput.setMinLines(2);
        pantryInput.setGravity(Gravity.TOP);
        pantryInput.setText(prefs.getString("pantry_ingredients", ""));
        addCard(pantryInput);
        LinearLayout pantryResults = new LinearLayout(this);
        pantryResults.setOrientation(LinearLayout.VERTICAL);
        String savedPantryPlan = prefs.getString(today + "_pantry_plan", "");
        if (!savedPantryPlan.isEmpty()) addTextCard(savedPantryPlan);
        Button makePantryPlan = button("Malzemelerimle menü oluştur ✨");
        makePantryPlan.setOnClickListener(v -> {
            String ingredients = pantryInput.getText().toString().trim();
            if (ingredients.isEmpty()) {
                Toast.makeText(this, "Önce evdeki malzemeleri yaz 🌸", Toast.LENGTH_SHORT).show();
                return;
            }
            prefs.edit().putString("pantry_ingredients", ingredients).apply();
            String plan = buildPantryPlan(ingredients);
            prefs.edit().putString(today + "_pantry_plan", plan).apply();
            pantryResults.removeAllViews();
            TextView result = label(plan);
            result.setTextSize(14);
            pantryResults.addView(result);
            animatePop(result, 0);
        });
        addCard(makePantryPlan);
        addCard(pantryResults);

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
            final android.app.Dialog editor = new android.app.Dialog(this);
            LinearLayout panel = new LinearLayout(this);
            panel.setOrientation(LinearLayout.VERTICAL);
            panel.setPadding(dp(22), dp(22), dp(22), dp(18));
            panel.setBackground(roundedBackground(0xFFFFF8FB, 28, 0xFFF0C9DA));

            TextView heading = label("Minik menüm 💗");
            heading.setTextSize(23); heading.setTypeface(null, Typeface.BOLD); heading.setTextColor(PINK);
            panel.addView(heading);
            TextView helper = label("Kendi öğün planını buraya yaz. Her satıra ayrı bir öğün veya yiyecek ekleyebilirsin. 🌷");
            helper.setTextSize(14);
            LinearLayout.LayoutParams helperParams = new LinearLayout.LayoutParams(-1, -2);
            helperParams.topMargin = dp(7); helperParams.bottomMargin = dp(14);
            panel.addView(helper, helperParams);

            LinearLayout inputCard = new LinearLayout(this);
            inputCard.setPadding(dp(12), dp(8), dp(12), dp(8));
            inputCard.setBackground(roundedBackground(Color.WHITE, 20, 0xFFF1D5E1));
            EditText input = new EditText(this);
            input.setHint("Kahvaltı: yumurta, peynir...\\nAra öğün: yoğurt ve meyve...");
            input.setHintTextColor(0xFFB99AA9);
            input.setTextColor(DARK);
            input.setTextSize(15);
            input.setMinLines(5);
            input.setMaxLines(9);
            input.setGravity(Gravity.TOP | Gravity.START);
            input.setBackgroundColor(Color.TRANSPARENT);
            input.setText(prefs.getString("custom_diet_items", ""));
            inputCard.addView(input, new LinearLayout.LayoutParams(-1, -2));
            panel.addView(inputCard);

            TextView tip = label("♡ İstediğin zaman düzenleyebilirsin. Bu alan kendi notların içindir; sağlık uzmanının verdiği planı esas al.");
            tip.setTextSize(12); tip.setTextColor(0xFF987487);
            LinearLayout.LayoutParams tipParams = new LinearLayout.LayoutParams(-1, -2);
            tipParams.topMargin = dp(10); panel.addView(tip, tipParams);

            LinearLayout actions = new LinearLayout(this);
            actions.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
            actions.setPadding(0, dp(16), 0, 0);
            Button cancel = button("Vazgeç");
            cancel.setTextColor(PINK); cancel.setBackground(roundedBackground(0xFFFFEAF2, 20, 0xFFF0C9DA));
            Button save = button("Kaydet ✨");
            LinearLayout.LayoutParams saveParams = new LinearLayout.LayoutParams(-2, -2);
            saveParams.leftMargin = dp(8);
            actions.addView(cancel); actions.addView(save, saveParams);
            panel.addView(actions);
            cancel.setOnClickListener(x -> editor.dismiss());
            save.setOnClickListener(x -> {
                String value = input.getText().toString().trim();
                prefs.edit().putString("custom_diet_items", value).apply();
                editor.dismiss();
                Toast.makeText(this, "Minik menün kaydedildi 🌸", Toast.LENGTH_SHORT).show();
                buildScreen();
            });
            editor.setContentView(panel);
            editor.show();
            if (editor.getWindow() != null) {
                editor.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
                editor.getWindow().setLayout((int)(getResources().getDisplayMetrics().widthPixels * .90f), -2);
            }
        });
        addCard(addCustom);
    }

    private String buildPantryPlan(String rawIngredients) {
        String normalized = normalizeFoodText(rawIngredients);
        String[][] recipes = {
            {"Kahvaltı","Yumurtalı peynirli omlet","yumurta peynir süt"},
            {"Kahvaltı","Menemen","yumurta domates biber"},
            {"Kahvaltı","Yoğurtlu muz ve yulaf kasesi","yogurt muz yulaf sut"},
            {"Kahvaltı","Peynirli tost","ekmek peynir kasar"},
            {"Ara öğün","Muzlu süt","muz sut"},
            {"Ara öğün","Yoğurt ve meyve kasesi","yogurt elma muz cilek"},
            {"Ara öğün","Peynirli ekmek","ekmek peynir"},
            {"Öğle","Patatesli yumurta","patates yumurta sogan"},
            {"Öğle","Domatesli makarna","makarna domates peynir"},
            {"Öğle","Yoğurtlu makarna","makarna yogurt"},
            {"Öğle","Mercimek yemeği","mercimek sogan salca"},
            {"Öğle","Pirinç pilavı ve yoğurt","pirinc yogurt"},
            {"Akşam","Sebzeli omlet","yumurta kabak biber domates"},
            {"Akşam","Nohut yemeği","nohut sogan salca"},
            {"Akşam","Tavuklu patates","tavuk patates havuc"},
            {"Akşam","Peynirli fırın patates","patates peynir yogurt"},
            {"Akşam","Sebzeli bulgur pilavı","bulgur domates biber sogan"}
        };
        String[] slots = {"Kahvaltı","Ara öğün","Öğle","Akşam"};
        StringBuilder out = new StringBuilder("🌷 EVDEKİ MALZEMELERİNE GÖRE ÖRNEK MENÜ\n");
        java.util.HashSet<String> used = new java.util.HashSet<>();
        int matched = 0;
        for (String slot : slots) {
            int best = -1, bestScore = 0;
            for (int i = 0; i < recipes.length; i++) {
                if (!slot.equals(recipes[i][0]) || used.contains(recipes[i][1])) continue;
                int score = 0;
                for (String ingredient : recipes[i][2].split(" ")) {
                    if (normalized.contains(ingredient)) score++;
                }
                if (score > bestScore) { bestScore = score; best = i; }
            }
            if (best >= 0 && bestScore > 0) {
                out.append("\n").append(slot).append(": ").append(recipes[best][1])
                        .append(" (eşleşen malzeme: ").append(bestScore).append(")\n");
                used.add(recipes[best][1]); matched++;
            } else {
                out.append("\n").append(slot).append(": Bu öğün için yazdığın malzemelerle net bir eşleşme bulamadım; eksik malzemeyi ayrıca kontrol et.\n");
            }
        }
        out.append("\nAra öğün fikri: Elindeki meyve, süt, yoğurt veya peynirden uygun olanı kullanabilirsin.");
        if (matched == 0) out.append("\nMalzemeleri tek tek ve virgülle ayırarak tekrar yazmayı deneyebilirsin.");
        out.append("\n\nBu liste, yazdığın malzemelerle eşleşen pratik yemek fikirleridir; tıbbi/kişiye özel diyet değildir. Porsiyonları iştahına, alerjilerine ve doktor/diyetisyen önerilerine göre ayarla. Beyin ve kelle içeren yemek önerilmez.");
        return out.toString();
    }

    private void addPlanCheck(LinearLayout parent, String day, String id, String text) {
        CheckBox check = new CheckBox(this);
        check.setText(cleanDisplayText(text));
        check.setTextColor(DARK);
        check.setTextSize(14);
        check.setButtonTintList(android.content.res.ColorStateList.valueOf(PINK));
        String key = day + "_diet_done_" + id;
        check.setChecked(prefs.getBoolean(key, false));
        check.setOnCheckedChangeListener((button, checked) -> prefs.edit().putBoolean(key, checked).apply());
        parent.addView(check);
    }

    private void openSettings() {
        android.app.Dialog dialog = new android.app.Dialog(this);
        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setPadding(dp(18), dp(16), dp(18), dp(16));
        outer.setBackground(roundedBackground(0xFFFFF8FB, 26, 0xFFF2D5E1));

        LinearLayout heading = new LinearLayout(this);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        TextView title = label("Ayarlar");
        title.setTextSize(23); title.setTypeface(null, Typeface.BOLD); title.setTextColor(PINK);
        TextView subtitle = label("Profil bilgilerini burada düzenleyebilirsin.");
        subtitle.setTextSize(12); subtitle.setTextColor(0xFF9B7889);
        titles.addView(title); titles.addView(subtitle);
        heading.addView(titles, new LinearLayout.LayoutParams(0, -2, 1));
        TextView close = label("✕"); close.setTextSize(20); close.setTextColor(PINK);
        close.setGravity(Gravity.CENTER); close.setBackground(roundedBackground(0xFFFCEAF1, 30, 0));
        heading.addView(close, new LinearLayout.LayoutParams(dp(40), dp(40)));
        close.setOnClickListener(v -> dialog.dismiss());
        outer.addView(heading);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        card.setBackground(roundedBackground(Color.WHITE, 20, 0xFFF5E2EA));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, -2);
        cp.topMargin = dp(18); outer.addView(card, cp);

        TextView section = label("Kişisel bilgiler");
        section.setTextSize(15); section.setTypeface(null, Typeface.BOLD);
        card.addView(section);
        EditText age = settingsInput(card, "Yaş", "Örn. 18", android.text.InputType.TYPE_CLASS_NUMBER,
                prefs.getString("profile_age", ""));
        EditText height = settingsInput(card, "Boy (cm)", "Örn. 170", android.text.InputType.TYPE_CLASS_NUMBER,
                prefs.getString("profile_height", ""));
        EditText weight = settingsInput(card, "Güncel kilo (kg)", "Örn. 50,5",
                android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL,
                prefs.getString("profile_weight", ""));

        TextView hint = label("Bilgilerin yalnızca uygulamadaki profil ve takip ekranlarında kullanılır.");
        hint.setTextSize(11); hint.setTextColor(0xFF9B7889);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, -2);
        hp.topMargin = dp(10); outer.addView(hint, hp);

        Button save = button("Bilgileri kaydet");
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, dp(50));
        bp.topMargin = dp(16); outer.addView(save, bp);
        save.setOnClickListener(v -> {
            String avs = age.getText().toString().trim();
            String hvs = height.getText().toString().trim();
            String wvs = weight.getText().toString().trim().replace(',', '.');
            try {
                int av = Integer.parseInt(avs), hv = Integer.parseInt(hvs);
                double wv = Double.parseDouble(wvs);
                if (av < 13 || av > 100 || hv < 100 || hv > 230 || wv < 25 || wv > 300)
                    throw new NumberFormatException();
                prefs.edit().putString("profile_age", avs).putString("profile_height", hvs)
                        .putString("profile_weight", wvs).apply();
                Toast.makeText(this, "Profil bilgilerin kaydedildi.", Toast.LENGTH_SHORT).show();
                dialog.dismiss();
            } catch (Exception ex) {
                Toast.makeText(this, "Lütfen yaş, boy ve kilo değerlerini kontrol et.", Toast.LENGTH_SHORT).show();
            }
        });

        ScrollView settingsScroll = new ScrollView(this);
        settingsScroll.setFillViewport(true);
        settingsScroll.addView(outer);
        dialog.setContentView(settingsScroll);
        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0xFFFFF8FB));
            dialog.getWindow().setLayout(-1, -1);
        }
    }

    private EditText settingsInput(LinearLayout parent, String labelText, String hintText, int inputType, String value) {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        TextView caption = label(labelText);
        caption.setTextSize(12); caption.setTypeface(null, Typeface.BOLD);
        caption.setTextColor(0xFF8E6479);
        wrap.addView(caption);
        EditText field = new EditText(this);
        field.setSingleLine(true); field.setTextSize(15); field.setTextColor(DARK);
        field.setHint(cleanDisplayText(hintText)); field.setInputType(inputType); field.setText(cleanDisplayText(value));
        field.setPadding(dp(13), 0, dp(13), 0);
        field.setBackground(roundedBackground(0xFFFFF7FA, 13, 0xFFF0D6E1));
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(-1, dp(48));
        fp.topMargin = dp(5); wrap.addView(field, fp);
        LinearLayout.LayoutParams wp = new LinearLayout.LayoutParams(-1, -2);
        wp.topMargin = dp(10); parent.addView(wrap, wp);
        return field;
    }


    private void openAvatar() {
        final android.app.Dialog dialog = new android.app.Dialog(this);
        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setBackgroundColor(0xFFFFF6FA);

        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(16), dp(10), dp(12), dp(10));
        bar.setBackgroundColor(0xFFFFEAF2);
        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        TextView title = label("Mimoza · Avatar Atölyem ♡");
        title.setTextSize(19); title.setTypeface(null, Typeface.BOLD); title.setTextColor(PINK);
        TextView subtitle = label("Karakterini oluştur, tarzını keşfet");
        subtitle.setTextSize(11); subtitle.setTextColor(0xFF946C80);
        titles.addView(title); titles.addView(subtitle);
        bar.addView(titles, new LinearLayout.LayoutParams(0, -2, 1));
        TextView close = label("✕");
        close.setTextSize(21); close.setTextColor(PINK); close.setGravity(Gravity.CENTER);
        bar.addView(close, new LinearLayout.LayoutParams(dp(42), dp(42)));
        shell.addView(bar);

        Button builder = button("♡ Karakterim");
        Button style = button("♧ Stilim");

        final FrameLayout frame = new FrameLayout(this);
        final WebView web = new WebView(this);
        web.setBackgroundColor(0xFFFFF6FA);
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setAllowFileAccess(false);
        settings.setMediaPlaybackRequiresUserGesture(true);
        web.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        frame.addView(web, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout offline = new LinearLayout(this);
        offline.setOrientation(LinearLayout.VERTICAL);
        offline.setGravity(Gravity.CENTER);
        offline.setPadding(dp(24), dp(24), dp(24), dp(24));
        offline.setBackgroundColor(0xFFFFF6FA);
        TextView offlineTitle = label("3D atölyeye bağlanılamadı 🌸");
        offlineTitle.setTextSize(19); offlineTitle.setTypeface(null, Typeface.BOLD);
        offlineTitle.setGravity(Gravity.CENTER);
        TextView offlineInfo = label("İnternetini kontrol edip tekrar deneyebilir veya çevrimdışı avatarını açabilirsin.");
        offlineInfo.setGravity(Gravity.CENTER); offlineInfo.setTextSize(13);
        Button retry = button("Tekrar dene");
        Button basic = button("Çevrimdışı avatarı aç");
        offline.addView(offlineTitle); offline.addView(offlineInfo);
        offline.addView(retry); offline.addView(basic);
        offline.setVisibility(View.GONE);
        frame.addView(offline, new FrameLayout.LayoutParams(-1, -1));
        shell.addView(frame, new LinearLayout.LayoutParams(-1, 0, 1));

        final String builderUrl = "https://ara3dgen.com/app/#preset=The%20Female%20Executive";
        final String styleUrl = "https://ara3dgen.com/style/";
        close.setOnClickListener(v -> { web.onPause(); web.destroy(); dialog.dismiss(); });
        builder.setVisibility(View.GONE);
        style.setVisibility(View.GONE);
        retry.setOnClickListener(v -> { offline.setVisibility(View.GONE); web.setVisibility(View.VISIBLE); web.loadUrl(builderUrl); });
        basic.setOnClickListener(v -> { web.onPause(); web.destroy(); dialog.dismiss(); openLegacyAvatar(); });

        web.setWebViewClient(new WebViewClient() {
            @Override public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                if (url != null && (url.startsWith("https://ara3dgen.com/app/") || url.startsWith("https://ara3dgen.com/style/"))) {
                    view.evaluateJavascript(avatarStudioEnhancementScript(), null);
                }
            }
            @Override public void onReceivedError(WebView view, WebResourceRequest request, android.webkit.WebResourceError error) {
                super.onReceivedError(view, request, error);
                if (request != null && request.isForMainFrame()) {
                    view.setVisibility(View.GONE);
                    offline.setVisibility(View.VISIBLE);
                }
            }
        });
        dialog.setContentView(shell);
        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0xFFFFF6FA));
            dialog.getWindow().setLayout(-1, -1);
        }
        web.loadUrl(builderUrl);
        dialog.setOnDismissListener(d -> { web.onPause(); web.destroy(); });
    }

    private String mimozaAraStudioScript() {
        double height=170.0, weight=63.0;
        try { height=Double.parseDouble(prefs.getString("profile_height","170")); } catch(Exception ignored) {}
        try { weight=Double.parseDouble(prefs.getString("profile_weight","63").replace(',','.')); } catch(Exception ignored) {}
        final double bmi=weight/Math.pow(height/100.0,2.0);
        final double width=Math.max(0.82,Math.min(1.24,Math.sqrt(bmi/21.75)));
        final double tall=Math.max(0.88,Math.min(1.12,height/170.0));
        return "(function(){"
            + "const css=document.createElement('style');css.textContent=':root{color-scheme:light!important}body{background:#fff6fa!important;color:#56394a!important}header,nav,aside,main,section,[class*=panel],[class*=sidebar]{border-color:#f1cddd!important}button,[role=button]{border-radius:14px!important}input,select{accent-color:#c76d95!important;border-radius:10px!important}a{color:#b85f88!important}';document.head.appendChild(css);"
            + "document.title='Mimoza · Avatar Atölyem';"
            + "window.__mimozaBody={bmi:"+bmi+",width:"+width+",height:"+tall+"};"
            + "function apply(){const s=window.avatarStage;if(s&&s.character){s.character.scale.set("+width+","+tall+","+width+");s.character.updateMatrixWorld(true);return true;}return false;}"
            + "window.__mimozaApplyBody=apply;let tries=0;const timer=setInterval(()=>{tries++;if(apply()||tries>40)clearInterval(timer);},500);"
            + "})();";
    }

    private String avatarStudioEnhancementScript() {
        double heightCm=170.0, weightKg=63.0;
        try { heightCm=Double.parseDouble(prefs.getString("profile_height","170")); } catch(Exception ignored) {}
        try { weightKg=Double.parseDouble(prefs.getString("profile_weight","63").replace(',','.')); } catch(Exception ignored) {}
        final double bmi=weightKg/Math.pow(Math.max(1.0,heightCm)/100.0,2.0);
        final double bodyWidth=Math.max(0.88,Math.min(1.28,Math.sqrt(bmi/21.75)));
        final double bodyHeight=Math.max(0.90,Math.min(1.10,heightCm/170.0));
        return "(function(){"
            + "if(window.__mimozaFixedAvatar)return;window.__mimozaFixedAvatar=true;"
            + "document.documentElement.style.colorScheme='light';"
            + "const css=document.createElement('style');css.textContent='html,body{margin:0!important;width:100%!important;height:100%!important;overflow:hidden!important;background:#fff6fa!important}.layout{display:block!important;width:100%!important;height:100%!important}.viewport{width:100%!important;height:100%!important;min-height:100%!important;border:0!important;border-radius:0!important;background:radial-gradient(circle at 50% 38%,#fffafd,#f2d5e3)!important}.panel,.topbar,header,nav,aside,#options,#presets,#random,#share,.hint,.menu-note,.group-label,[class*=sidebar],[class*=panel]{display:none!important}button,input,select{display:none!important}canvas{touch-action:pan-y!important}';document.head.appendChild(css);"
            + "document.title='Mimoza · Avatarım';"
            + "function chooseOne(){const p=document.querySelector('#presets');if(p)p.style.display='none';return true;}"
            + "const original=new WeakMap();"
            + "function recolor(m,color){const mats=Array.isArray(m.material)?m.material:[m.material];mats.forEach(x=>{if(x&&x.color){x.color.set(color);x.needsUpdate=true;}});}"
            + "function applyFixedLook(st){if(!st||!st.character)return;st.character.traverse(o=>{if(!o.isMesh)return;const n=((o.name||'')+' '+(o.parent&&o.parent.name||'')).toLowerCase();if(/hair|hairstyle|brow/.test(n))recolor(o,'#30201c');else if(/skin|body|face|arm|leg|hand|neck/.test(n))recolor(o,'#f2d5c6');else if(/iris|pupil/.test(n))recolor(o,'#342017');});}"
            + "function applyBody(st){if(!st||!st.character)return;const ch=st.character;if(!ch.userData.mimozaBaseScale)ch.userData.mimozaBaseScale=ch.scale.clone();const base=ch.userData.mimozaBaseScale;ch.scale.set(base.x,base.y*"+bodyHeight+",base.z);ch.traverse(o=>{if(!o.isBone)return;const n=(o.name||'').toLowerCase();if(!original.has(o))original.set(o,o.scale.clone());const b=original.get(o);let factor=1;if(/hips|pelvis|spine|chest|torso/.test(n))factor=1+("+bodyWidth+"-1)*0.48;else if(/upperleg|thigh|upleg/.test(n))factor=1+("+bodyWidth+"-1)*0.36;else if(/shoulder|upperarm/.test(n))factor=1+("+bodyWidth+"-1)*0.16;o.scale.set(b.x*factor,b.y,b.z*factor);});ch.updateMatrixWorld(true);}"
            + "function patch(){const st=window.avatarStage;if(!st||!st.character){setTimeout(patch,500);return;}if(!st.__mimozaFixedPatch){const old=st.load&&st.load.bind(st);if(old)st.load=async function(url,onProgress){const g=await old(url,onProgress);setTimeout(()=>{applyFixedLook(st);applyBody(st);},80);return g;};st.__mimozaFixedPatch=true;}chooseOne();applyFixedLook(st);applyBody(st);}"
            + "let tries=0;const timer=setInterval(()=>{tries++;chooseOne();patch();if(window.avatarStage&&window.avatarStage.character||tries>100)clearInterval(timer);},350);"
            + "new MutationObserver(()=>{chooseOne();}).observe(document.body,{childList:true,subtree:true});"
            + "})();";
    }

    private void openLegacyAvatar() {
        final android.app.Dialog dialog = new android.app.Dialog(this);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(12), dp(10), dp(12), dp(10));
        page.setBackgroundColor(0xFFFFF6FA);

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = label("Mimoza · Avatarım ♡");
        title.setTextSize(21); title.setTypeface(null, Typeface.BOLD); title.setTextColor(PINK);
        top.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        TextView close = label("✕");
        close.setTextSize(21); close.setTextColor(PINK); close.setGravity(Gravity.CENTER);
        close.setOnClickListener(v -> dialog.dismiss());
        top.addView(close, new LinearLayout.LayoutParams(dp(42), dp(42)));
        page.addView(top);

        String weight = prefs.getString("profile_weight", "");
        String height = prefs.getString("profile_height", "");
        double bmi = bmiFor(weight, height);
        TextView caption = label("Gerçekçi 3D karakter · Boy ve kilo bilgine göre otomatik görünüm");
        caption.setTextSize(12); caption.setTextColor(0xFF987487);
        page.addView(caption);

        android.webkit.WebView avatar = new android.webkit.WebView(this);
        avatar.setBackgroundColor(0xFFFFEAF2);
        avatar.getSettings().setJavaScriptEnabled(true);
        avatar.getSettings().setDomStorageEnabled(true);
        avatar.getSettings().setLoadsImagesAutomatically(true);
        avatar.setWebChromeClient(new android.webkit.WebChromeClient());
        avatar.setWebViewClient(new android.webkit.WebViewClient());
        LinearLayout.LayoutParams stage = new LinearLayout.LayoutParams(-1, 0, 1);
        stage.topMargin = dp(8); stage.bottomMargin = dp(8);
        page.addView(avatar, stage);

        TextView info = label((weight.isEmpty() || height.isEmpty())
                ? "Boyunu ve kilonu Ayarlar bölümünden kaydet."
                : String.format(Locale.getDefault(), "Boy: %s cm  ·  Kilo: %s kg", height, weight));
        info.setGravity(Gravity.CENTER); info.setTextSize(13); info.setTextColor(DARK);
        page.addView(info);
        dialog.setContentView(page);
        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0xFFFFF6FA));
            dialog.getWindow().setLayout(-1, -1);
        }

        double heightCm = 168.0, weightKg = 60.0;
        try { heightCm = Double.parseDouble(height.replace(',', '.')); } catch (Exception ignored) {}
        try { weightKg = Double.parseDouble(weight.replace(',', '.')); } catch (Exception ignored) {}
        final double bmiValue = weightKg / Math.pow(Math.max(1.0, heightCm) / 100.0, 2.0);
        final double widthFactor = Math.max(0.88, Math.min(1.18, Math.sqrt(bmiValue / 21.75)));
        final double heightFactor = Math.max(0.88, Math.min(1.12, heightCm / 168.0));
        String html = "<!doctype html><html><head><meta name='viewport' content='width=device-width, initial-scale=1, maximum-scale=1,user-scalable=no'><style>"
                + "html,body{margin:0;width:100%;height:100%;overflow:hidden;background:radial-gradient(ellipse at 50% 35%,#fffafd,#f6dce8);font-family:sans-serif}"
                + "#v{width:100%;height:100%;display:block}#msg{position:absolute;left:12px;right:12px;bottom:12px;text-align:center;color:#8d6077;font-size:12px;background:#ffffffc9;padding:9px;border-radius:14px}"
                + "</style><script type='importmap'>{\"imports\":{\"three\":\"https://cdn.jsdelivr.net/npm/three@0.160.0/build/three.module.js\",\"three/addons/\":\"https://cdn.jsdelivr.net/npm/three@0.160.0/examples/jsm/\"}}</script></head><body>"
                + "<canvas id='v'></canvas><div id='msg'>3D karakter yükleniyor…</div><script type='module'>"
                + "import * as THREE from 'three';import{GLTFLoader}from'three/addons/loaders/GLTFLoader.js';"
                + "const canvas=document.getElementById('v'),msg=document.getElementById('msg');"
                + "const renderer=new THREE.WebGLRenderer({canvas,antialias:true,alpha:true});renderer.setPixelRatio(Math.min(devicePixelRatio,1.5));renderer.outputColorSpace=THREE.SRGBColorSpace;renderer.toneMapping=THREE.ACESFilmicToneMapping;"
                + "const scene=new THREE.Scene();const camera=new THREE.PerspectiveCamera(32,1,.1,100);camera.position.set(0,1.38,4.2);"
                + "scene.add(new THREE.HemisphereLight(0xffffff,0xc99aaf,2));const key=new THREE.DirectionalLight(0xffffff,3);key.position.set(2,4,3);scene.add(key);const fill=new THREE.DirectionalLight(0xffd8e8,1.3);fill.position.set(-3,2,-2);scene.add(fill);"
                + "const root=new THREE.Group();scene.add(root);let model=null;let down=false,px=0,rot=0;"
                + "canvas.addEventListener('pointerdown',e=>{down=true;px=e.clientX;canvas.setPointerCapture(e.pointerId)});canvas.addEventListener('pointermove',e=>{if(down){rot+=(e.clientX-px)*.009;px=e.clientX;root.rotation.y=rot}});canvas.addEventListener('pointerup',()=>down=false);"
                + "function resize(){const w=canvas.clientWidth,h=canvas.clientHeight;renderer.setSize(w,h,false);camera.aspect=w/h;camera.updateProjectionMatrix()}new ResizeObserver(resize).observe(canvas);resize();"
                + "new GLTFLoader().load('https://grab3d.com/dl/woman-base-character-rigged/woman-base-character-rigged.glb',g=>{model=g.scene;model.scale.setScalar(1);model.position.y=0;root.add(model);root.scale.set("+Double.toString(widthFactor)+","+Double.toString(heightFactor)+","+Double.toString(widthFactor)+");"
                + "msg.textContent='Karakteri döndürmek için parmağınla sürükle';},undefined,e=>{msg.textContent='3D model yüklenemedi. İnternet bağlantını kontrol edip tekrar aç.';});"
                + "function frame(){requestAnimationFrame(frame);renderer.render(scene,camera)}frame();"
                + "</script></body></html>";
        avatar.loadDataWithBaseURL("https://grab3d.com/", html, "text/html", "UTF-8", null);
    }


    private void recordPetMeal(String meal) {
        prefs.edit().putInt("pet_meals", prefs.getInt("pet_meals", 0) + 1)
                .putString("pet_last_action", "Sen " + meal + " yedin; ben de minik bir öğün yedim! 🍓")
                .putLong("pet_last_meal_time", System.currentTimeMillis()).apply();
    }

    private void recordPetWater(int ml) {
        prefs.edit().putInt("pet_water_ml", prefs.getInt("pet_water_ml", 0) + ml)
                .putString("pet_last_action", "Sen su içtin; ben de minik minik su içtim! 💧")
                .putLong("pet_last_water_time", System.currentTimeMillis()).apply();
    }

    private void showWeightGainCelebration() {
        final android.view.ViewGroup host = (android.view.ViewGroup)getWindow().getDecorView();
        final LinearLayout celebration = new LinearLayout(this);
        celebration.setGravity(Gravity.CENTER);
        celebration.setOrientation(LinearLayout.HORIZONTAL);
        celebration.setPadding(dp(18), dp(12), dp(18), dp(12));
        celebration.setBackground(roundedBackground(0xFFFFEFF6, 36, 0xFFEBAAC5));
        TextView party = new TextView(this);
        party.setText("🥳");
        party.setTextSize(58);
        TextView starry = new TextView(this);
        starry.setText("🤩");
        starry.setTextSize(58);
        celebration.addView(party);
        celebration.addView(starry);
        android.widget.FrameLayout.LayoutParams params =
                new android.widget.FrameLayout.LayoutParams(-2, -2, Gravity.CENTER);
        host.addView(celebration, params);
        celebration.setScaleX(.45f);
        celebration.setScaleY(.45f);
        celebration.setAlpha(0f);
        celebration.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(450)
                .withEndAction(() -> celebration.animate().scaleX(1.12f).scaleY(1.12f)
                        .setDuration(250).withEndAction(() -> celebration.animate()
                                .alpha(0f).translationY(-dp(55)).setStartDelay(850)
                                .setDuration(600).withEndAction(() -> host.removeView(celebration)).start()).start()).start();
    }

    private void showWeightChangeEmoji(boolean gained) {
        if (gained) {
            showWeightGainCelebration();
            return;
        }
        final android.view.ViewGroup host = (android.view.ViewGroup)getWindow().getDecorView();
        final TextView sad = new TextView(this);
        sad.setText("🥺");
        sad.setTextSize(58);
        sad.setGravity(Gravity.CENTER);
        sad.setBackground(roundedBackground(0xFFFFEFF5, 60, 0xFFE9A9C3));
        android.widget.FrameLayout.LayoutParams params =
                new android.widget.FrameLayout.LayoutParams(dp(104), dp(104), Gravity.CENTER);
        host.addView(sad, params);
        sad.setScaleX(.5f);
        sad.setScaleY(.5f);
        sad.setAlpha(0f);
        sad.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(450).withEndAction(() ->
                sad.animate().alpha(0f).translationY(-dp(65)).setStartDelay(900).setDuration(650)
                        .withEndAction(() -> host.removeView(sad)).start()).start();
    }

    private android.webkit.WebResourceResponse dumanJavaScriptResponse(android.net.Uri uri) {
        try {
            String path = uri.getPath();
            if (path == null || !path.startsWith("/assets/duman/") || !path.endsWith(".js")) return null;
            String assetPath = path.substring("/assets/".length());
            java.io.InputStream stream = getAssets().open(assetPath);
            java.util.HashMap<String, String> headers = new java.util.HashMap<>();
            headers.put("Access-Control-Allow-Origin", "*");
            headers.put("Cache-Control", "no-cache");
            return new android.webkit.WebResourceResponse("text/javascript", "UTF-8", 200, "OK", headers, stream);
        } catch (Exception e) {
            android.util.Log.e("MimozaDuman", "JavaScript asset missing: " + uri, e);
            return null;
        }
    }

    private void openPet() {
        final android.app.Dialog dialog = new android.app.Dialog(this);
        WebView petView = new WebView(this);
        petView.setBackgroundColor(0xFFFFF1F6);
        petView.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        WebSettings settings = petView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setLoadsImagesAutomatically(true);
        settings.setSupportZoom(false);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(true);
        WebViewAssetLoader assetLoader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
                .build();
        petView.setWebViewClient(new WebViewClient() {
            @Override public android.webkit.WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                android.net.Uri uri = request.getUrl();
                android.webkit.WebResourceResponse js = dumanJavaScriptResponse(uri);
                return js != null ? js : assetLoader.shouldInterceptRequest(uri);
            }
            @Override public android.webkit.WebResourceResponse shouldInterceptRequest(WebView view, String url) {
                android.net.Uri uri = android.net.Uri.parse(url);
                android.webkit.WebResourceResponse js = dumanJavaScriptResponse(uri);
                return js != null ? js : assetLoader.shouldInterceptRequest(uri);
            }
        });
        petView.setWebChromeClient(new android.webkit.WebChromeClient() {
            @Override public boolean onConsoleMessage(android.webkit.ConsoleMessage message) {
                android.util.Log.e("MimozaDuman", message.message() + " (" + message.lineNumber() + ")");
                return true;
            }
        });
        petView.addJavascriptInterface(new DumanBridge(), "DumanBridge");
        dialog.setContentView(petView);
        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0xFFFFF1F6));
            dialog.getWindow().setLayout(-1, -1);
        }
        petView.loadUrl("https://appassets.androidplatform.net/assets/duman/index.html");
        petView.onResume();
        dialog.setOnDismissListener(d -> {
            petView.onPause();
            petView.loadUrl("about:blank");
            petView.destroy();
        });
    }

    private class DumanBridge {
        @android.webkit.JavascriptInterface
        public String getUserState() {
            try {
                String day = new SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(new Date());
                double weight = 0;
                try { weight = Double.parseDouble(prefs.getString("profile_weight", "0").replace(',', '.')); } catch (Exception ignored) {}
                if (weight > 0 && !prefs.contains("duman_base_user_weight")) prefs.edit().putFloat("duman_base_user_weight", (float)weight).apply();
                org.json.JSONObject state = new org.json.JSONObject();
                state.put("weight", weight);
                state.put("baseWeight", prefs.getFloat("duman_base_user_weight", (float)(weight > 0 ? weight : 50)));
                state.put("calories", prefs.getInt(day + "_calorie_total", 0));
                state.put("waterMl", prefs.getInt(day + "_water", 0));
                state.put("lastMeal", prefs.getLong("pet_last_meal_time", 0));
                state.put("lastWater", prefs.getLong("pet_last_water_time", 0));
                return state.toString();
            } catch (Exception e) { return "{}"; }
        }
        @android.webkit.JavascriptInterface
        public void onPet() {
            prefs.edit().putInt("pet_affection", prefs.getInt("pet_affection", 0) + 1)
                    .putString("pet_last_action", "Duman sevildi ve mırıldandı 🩷").apply();
        }
        @android.webkit.JavascriptInterface
        public void onCare(String action) {
            SharedPreferences.Editor edit = prefs.edit();
            if ("eat".equals(action)) {
                edit.putInt("pet_manual_care", prefs.getInt("pet_manual_care", 0) + 1)
                    .putString("pet_last_action", "Duman mamasını yedi 🥣");
            } else if ("drink".equals(action)) {
                edit.putString("pet_last_action", "Duman suyunu içti 💧");
            } else if ("play".equals(action)) {
                edit.putInt("pet_manual_care", prefs.getInt("pet_manual_care", 0) + 1)
                    .putString("pet_last_action", "Duman oyun oynadı 🧶");
            }
            edit.apply();
        }
    }

    private void openProgress() {
        String history = prefs.getString("weight_history", "").replace("\\n", "\n");
        java.util.ArrayList<Double> weights = new java.util.ArrayList<>();
        java.util.ArrayList<String> dates = new java.util.ArrayList<>();
        if (!history.trim().isEmpty()) {
            String[] records = history.split("\\n");
            for (int i = 0; i < records.length; i++) {
                String[] parts = records[i].split("\\|");
                if (parts.length < 2) continue;
                try {
                    double kg = Double.parseDouble(parts[1].replace(',', '.'));
                    weights.add(kg);
                    dates.add(parts[0].length() >= 10 ? parts[0].substring(0, 10) : parts[0]);
                } catch (Exception ignored) {}
            }
        }

        final android.app.Dialog dialog = new android.app.Dialog(this);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(18), dp(14), dp(18), dp(12));
        page.setBackgroundColor(PALE);
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView heading = label("İlerlemem 📈");
        heading.setTextSize(23); heading.setTypeface(null, Typeface.BOLD); heading.setTextColor(PINK);
        top.addView(heading, new LinearLayout.LayoutParams(0, -2, 1));
        TextView close = label("✕"); close.setTextSize(22); close.setTextColor(PINK);
        close.setGravity(Gravity.CENTER); close.setOnClickListener(v -> dialog.dismiss());
        top.addView(close, new LinearLayout.LayoutParams(dp(42), dp(42)));
        page.addView(top);

        ScrollView scroller = new ScrollView(this);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(0, dp(12), 0, dp(18));
        scroller.addView(body);
        page.addView(scroller, new LinearLayout.LayoutParams(-1, 0, 1));

        addProgressCard(body, "Kilo hedefim 🎯");
        double currentWeightForGoal = 0;
        try { currentWeightForGoal = Double.parseDouble(prefs.getString("profile_weight", "0").replace(',', '.')); } catch (Exception ignored) {}
        if (currentWeightForGoal <= 0 && !weights.isEmpty()) currentWeightForGoal = weights.get(weights.size() - 1);
        final double goalCurrentWeight = currentWeightForGoal;
        String savedGoal = prefs.getString("weight_goal", "");
        EditText goalInput = new EditText(this);
        goalInput.setSingleLine(true);
        goalInput.setTextSize(17);
        goalInput.setHint("Hedef kilon (kg) · Örn. 52");
        goalInput.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        goalInput.setTextColor(DARK);
        goalInput.setPadding(dp(14), dp(10), dp(14), dp(10));
        goalInput.setBackground(roundedBackground(Color.WHITE, 16, 0xFFEBC5D6));
        if (!savedGoal.isEmpty()) goalInput.setText(savedGoal);
        addProgressCard(body, goalInput);
        Button saveGoal = button("Hedefimi belirle ♡");
        addProgressCard(body, saveGoal);
        saveGoal.setOnClickListener(v -> {
            try {
                double target = Double.parseDouble(goalInput.getText().toString().trim().replace(',', '.'));
                if (target < 25 || target > 300 || goalCurrentWeight <= 0 || Math.abs(target-goalCurrentWeight) < 0.05)
                    throw new NumberFormatException();
                prefs.edit().putString("weight_goal", String.format(Locale.US, "%.1f", target))
                        .putString("weight_goal_start", String.format(Locale.US, "%.1f", goalCurrentWeight)).apply();
                Toast.makeText(this, "Kilo hedefin kaydedildi! ♡", Toast.LENGTH_SHORT).show();
                dialog.dismiss();
                openProgress();
            } catch (Exception ex) {
                Toast.makeText(this, "Önce güncel kilonu kaydet ve farklı, geçerli bir hedef gir.", Toast.LENGTH_SHORT).show();
            }
        });
        if (!savedGoal.isEmpty() && goalCurrentWeight > 0) {
            try {
                double target = Double.parseDouble(savedGoal.replace(',', '.'));
                double start = Double.parseDouble(prefs.getString("weight_goal_start", String.valueOf(goalCurrentWeight)).replace(',', '.'));
                double span = target - start;
                double progress = span == 0 ? 100 : ((goalCurrentWeight - start) / span) * 100.0;
                progress = Math.max(0, Math.min(100, progress));
                double remaining = Math.abs(target - goalCurrentWeight);
                TextView goalStatus = label(Math.abs(target-goalCurrentWeight) < 0.05
                        ? String.format(Locale.getDefault(), "🎉 Hedefine ulaştın! %.1f kg", target)
                        : String.format(Locale.getDefault(), "Şu an: %.1f kg  ·  Hedef: %.1f kg\\nHedefine %% %.0f yaklaştın!  ·  Kalan: %.1f kg", goalCurrentWeight, target, progress, remaining));
                goalStatus.setTextSize(15);
                goalStatus.setTypeface(null, Typeface.BOLD);
                addProgressCard(body, goalStatus);
                ProgressBar goalProgress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
                goalProgress.setMax(100);
                goalProgress.setProgress((int)Math.round(progress));
                if (Build.VERSION.SDK_INT >= 21) goalProgress.setProgressTintList(android.content.res.ColorStateList.valueOf(PINK));
                addProgressCard(body, goalProgress);
            } catch (Exception ignored) {}
        } else {
            TextView noGoal = label("Bir hedef kilo belirle; her yeni kilo kaydında hedefe ne kadar yaklaştığını burada görebilirsin. ♡");
            noGoal.setTextSize(13);
            addProgressCard(body, noGoal);
        }

        addProgressCard(body, "Yeni kilomu kaydet ♡");
        TextView weightHint = label("Kilo aldığında ya da ölçüm yaptığında buraya yeni kilonu yazabilirsin. Kayıtların grafiğine eklenecek.");
        weightHint.setTextSize(13);
        addProgressCard(body, weightHint);
        EditText newWeight = new EditText(this);
        newWeight.setSingleLine(true);
        newWeight.setTextSize(17);
        newWeight.setHint("Örn. 46,5 kg");
        newWeight.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        newWeight.setTextColor(DARK);
        newWeight.setPadding(dp(14), dp(10), dp(14), dp(10));
        newWeight.setBackground(roundedBackground(Color.WHITE, 16, 0xFFEBC5D6));
        String currentWeight = prefs.getString("profile_weight", "");
        if (!currentWeight.isEmpty()) newWeight.setText(currentWeight);
        addProgressCard(body, newWeight);
        Button saveWeight = button("Kilomu kaydet ✨");
        addProgressCard(body, saveWeight);
        saveWeight.setOnClickListener(v -> {
            String value = newWeight.getText().toString().trim().replace(',', '.');
            try {
                double kg = Double.parseDouble(value);
                if (kg < 25 || kg > 300) throw new NumberFormatException();
                String date = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
                String oldHistory = prefs.getString("weight_history", "").replace("\\n", "\n");
                StringBuilder updated = new StringBuilder();
                if (!oldHistory.trim().isEmpty()) {
                    String[] oldRecords = oldHistory.split("\\n");
                    for (String record : oldRecords) {
                        if (!record.trim().isEmpty() && !record.startsWith(date + "|")) {
                            if (updated.length() > 0) updated.append("\n");
                            updated.append(record);
                        }
                    }
                }
                if (updated.length() > 0) updated.append("\n");
                updated.append(date).append("|").append(String.format(Locale.US, "%.1f", kg));
                double previousKg = 0;
                try { previousKg = Double.parseDouble(prefs.getString("profile_weight", "0").replace(',', '.')); } catch (Exception ignored) {}
                prefs.edit().putString("weight_history", updated.toString())
                        .putString("profile_weight", String.format(Locale.US, "%.1f", kg)).apply();
                if (previousKg > 0 && Math.abs(kg - previousKg) >= 0.05) showWeightChangeEmoji(kg > previousKg);
                Toast.makeText(this, "Yeni kilon grafiğine eklendi ♡", Toast.LENGTH_SHORT).show();
                dialog.dismiss();
                openProgress();
            } catch (Exception ex) {
                Toast.makeText(this, "Lütfen 25–300 kg arasında geçerli bir kilo gir.", Toast.LENGTH_SHORT).show();
            }
        });

        addProgressCard(body, "Kilo değişim grafiğim");
        if (weights.size() >= 1) {
            WeightChartView chart = new WeightChartView(this, weights, dates);
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, dp(275));
            cp.topMargin = dp(8); cp.bottomMargin = dp(12);
            body.addView(chart, cp);
            double first = weights.get(0), latest = weights.get(weights.size()-1);
            double change = latest - first;
            TextView summary = label(String.format(Locale.getDefault(),
                    "İlk kayıt: %.1f kg     Son kayıt: %.1f kg\\nToplam değişim: %+.1f kg", first, latest, change));
            summary.setTextSize(15); summary.setTypeface(null, Typeface.BOLD);
            addProgressCard(body, summary);
            TextView count = label(weights.size() + " kilo kaydı grafiğe eklendi.");
            count.setTextSize(12); addProgressCard(body, count);
            LinearLayout historyTable = new LinearLayout(this);
            historyTable.setOrientation(LinearLayout.VERTICAL);
            LinearLayout tableHeader = new LinearLayout(this);
            tableHeader.setPadding(dp(10), dp(9), dp(10), dp(9));
            tableHeader.setBackground(roundedBackground(0xFFFFE6EF, 12, 0));
            TextView dateHead = label("Tarih");
            dateHead.setTypeface(null, Typeface.BOLD);
            TextView kgHead = label("Kilo");
            kgHead.setTypeface(null, Typeface.BOLD);
            tableHeader.addView(dateHead, new LinearLayout.LayoutParams(0, -2, 1));
            tableHeader.addView(kgHead, new LinearLayout.LayoutParams(dp(90), -2));
            historyTable.addView(tableHeader);
            for (int i = 0; i < weights.size(); i++) {
                LinearLayout row = new LinearLayout(this);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(10), dp(9), dp(10), dp(9));
                TextView dateCell = label(dates.get(i));
                dateCell.setTextSize(13);
                TextView kgCell = label(String.format(Locale.getDefault(), "%.1f kg", weights.get(i)));
                kgCell.setTextSize(13);
                kgCell.setTypeface(null, Typeface.BOLD);
                row.addView(dateCell, new LinearLayout.LayoutParams(0, -2, 1));
                row.addView(kgCell, new LinearLayout.LayoutParams(dp(90), -2));
                historyTable.addView(row);
                if (i < weights.size() - 1) {
                    View separator = new View(this);
                    separator.setBackgroundColor(0xFFF7E5ED);
                    historyTable.addView(separator, new LinearLayout.LayoutParams(-1, dp(1)));
                }
            }
            addProgressCard(body, historyTable);
        } else {
            TextView empty = label("Grafiğini oluşturmak için henüz kilo kaydın yok. Ayarlar > Avatarım bölümünden “Bugünkü kilomu kaydet” düğmesine dokunarak ilk ölçümünü ekleyebilirsin. Sonraki kayıtların burada çizgi grafiğinde görünecek. ♡");
            empty.setTextSize(14); addProgressCard(body, empty);
        }
        TextView note = label("Grafik yalnızca kaydettiğin ölçümleri gösterir. Düzenli aralıklarla kayıt ekledikçe kilo alım veya verim daha net görünür.");
        note.setTextSize(12); note.setTextColor(0xFF916F80); addProgressCard(body, note);

        addProgressCard(body, "Haftalık gelişim raporum 🌷");
        TextView weeklyReport = label("Son 7 günün kayıtlarını görmek için raporu oluştur.");
        addProgressCard(body, weeklyReport);
        Button weeklyButton = button("Haftalık raporu oluştur");
        weeklyButton.setOnClickListener(v -> {
            java.util.Calendar c = java.util.Calendar.getInstance();
            int mealsDone = 0, water = 0, kcal = 0, days = 0;
            for (int i = 0; i < 7; i++) {
                String day = new SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(c.getTime());
                int count = 0;
                for (int m = 0; m < 5; m++) if (prefs.getBoolean(day + "_meal_" + m, false)) count++;
                if (count > 0 || prefs.getInt(day + "_water", 0) > 0 || prefs.getInt(day + "_calorie_total", 0) > 0) days++;
                mealsDone += count; water += prefs.getInt(day + "_water", 0); kcal += prefs.getInt(day + "_calorie_total", 0);
                c.add(java.util.Calendar.DAY_OF_YEAR, -1);
            }
            weeklyReport.setText(cleanDisplayText("Son 7 gün 🌸\\nKayıt tutulan gün: " + days + "/7\\nİşaretlenen öğün: " + mealsDone + "\\nToplam su kaydı: " + water + " ml\\nKaydedilen enerji: " + kcal + " kcal\\n\\nBu rapor yalnızca uygulamaya kaydettiğin verileri özetler."));
        });
        addProgressCard(body, weeklyButton);

        addProgressCard(body, "Başarı takvimim 🗓️");
        TextView calendar = label("Günlük kayıt yaptığın tarihler burada işaretlenir.");
        addProgressCard(body, calendar);
        Button calendarButton = button("Bu ayın başarı takvimini göster");
        calendarButton.setOnClickListener(v -> {
            java.util.Calendar c = java.util.Calendar.getInstance();
            int max = c.getActualMaximum(java.util.Calendar.DAY_OF_MONTH);
            StringBuilder b = new StringBuilder("Bu ay\\n");
            for (int d = 1; d <= max; d++) {
                c.set(java.util.Calendar.DAY_OF_MONTH, d);
                String key = new SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(c.getTime());
                boolean done = prefs.getInt(key + "_water", 0) > 0 || prefs.getInt(key + "_calorie_total", 0) > 0;
                for (int m = 0; m < 5; m++) done |= prefs.getBoolean(key + "_meal_" + m, false);
                b.append(String.format(Locale.getDefault(), "%02d %s   ", d, done ? "🌸" : "·"));
                if (d % 4 == 0) b.append("\\n");
            }
            calendar.setText(cleanDisplayText(b.toString()));
        });
        addProgressCard(body, calendarButton);

        addProgressCard(body, "Rozetlerim ve ödüllerim 🏅");
        String todayKey = new SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(new Date());
        int logged = 0;
        for (int m = 0; m < 5; m++) if (prefs.getBoolean(todayKey + "_meal_" + m, false)) logged++;
        int waters = prefs.getInt(todayKey + "_water", 0);
        String badges = (logged >= 1 ? "🌸 İlk öğün kaydı\\n" : "")
                + (logged >= 3 ? "🥉 Üç öğün kaydı\\n" : "")
                + (waters >= 500 ? "💧 500 ml su kaydı\\n" : "")
                + (prefs.getInt(todayKey + "_steps", 0) >= 3000 ? "👟 3000 adım\\n" : "");
        TextView badgeView = label(badges.isEmpty() ? "İlk rozetlerini kazanmak için öğün, su veya adım kayıtlarını ekle. 💗" : badges);
        addProgressCard(body, badgeView);
        dialog.setContentView(page);
        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(PALE));
            dialog.getWindow().setLayout(-1, -1);
        }
    }

    private void addProgressCard(LinearLayout parent, View view) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        card.setBackground(roundedBackground(Color.WHITE, 20, 0xFFF3D6E2));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = dp(10);
        parent.addView(card, lp);
        card.addView(view);
    }

    private void addProgressCard(LinearLayout parent, String heading) {
        TextView t = label(heading);
        t.setTextSize(17); t.setTypeface(null, Typeface.BOLD); t.setTextColor(PINK);
        addProgressCard(parent, t);
    }

    private class WeightChartView extends View {
        private final java.util.ArrayList<Double> values;
        private final java.util.ArrayList<String> labels;
        private final android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        WeightChartView(Context context, java.util.ArrayList<Double> v, java.util.ArrayList<String> d) {
            super(context); values = v; labels = d;
        }
        @Override protected void onDraw(android.graphics.Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth(), h = getHeight(), padL = dp(42), padR = dp(14), padT = dp(24), padB = dp(62);
            paint.setStyle(android.graphics.Paint.Style.FILL);
            paint.setColor(Color.WHITE);
            canvas.drawRoundRect(0, 0, w, h, dp(18), dp(18), paint);
            if (values.isEmpty()) return;
            double min = values.get(0), max = values.get(0);
            for (double value : values) { min = Math.min(min, value); max = Math.max(max, value); }
            double range = Math.max(2.0, max - min);
            min -= range * .18; max += range * .18;
            float graphH = h - padT - padB, graphW = w - padL - padR;
            paint.setTextSize(dp(10)); paint.setColor(0xFF9B7889); paint.setStrokeWidth(dp(1));
            for (int i=0;i<4;i++) {
                float y = padT + graphH*i/3f;
                canvas.drawLine(padL,y,w-padR,y,paint);
                double val = max - (max-min)*i/3.0;
                canvas.drawText(String.format(Locale.getDefault(),"%.1f",val),dp(5),y+dp(4),paint);
            }
            android.graphics.Path line = new android.graphics.Path();
            for (int i=0;i<values.size();i++) {
                float x = values.size()==1 ? padL+graphW/2 : padL+graphW*i/(values.size()-1f);
                float y = padT+graphH-(float)((values.get(i)-min)/(max-min))*graphH;
                if(i==0) line.moveTo(x,y); else line.lineTo(x,y);
            }
            paint.setStyle(android.graphics.Paint.Style.STROKE); paint.setStrokeWidth(dp(3));
            paint.setStrokeCap(android.graphics.Paint.Cap.ROUND); paint.setStrokeJoin(android.graphics.Paint.Join.ROUND);
            paint.setColor(PINK); canvas.drawPath(line,paint);
            paint.setStyle(android.graphics.Paint.Style.FILL);
            for(int i=0;i<values.size();i++) {
                float x=values.size()==1?padL+graphW/2:padL+graphW*i/(values.size()-1f);
                float y=padT+graphH-(float)((values.get(i)-min)/(max-min))*graphH;
                paint.setColor(0xFFFFDCE9); canvas.drawCircle(x,y,dp(7),paint);
                paint.setColor(PINK); canvas.drawCircle(x,y,dp(4),paint);
                if(values.size()<=8 || i==0 || i==values.size()-1) {
                    paint.setTextSize(dp(10)); paint.setColor(0xFF80596D);
                    canvas.drawText(String.format(Locale.getDefault(),"%.1f",values.get(i)),x-dp(12),y-dp(11),paint);
                }
            }
            paint.setColor(0xFF9B7889);
            paint.setTextSize(dp(values.size() > 7 ? 8 : 9));
            paint.setTextAlign(android.graphics.Paint.Align.CENTER);
            for (int i = 0; i < labels.size() && i < values.size(); i++) {
                float x = values.size() == 1 ? padL + graphW / 2 : padL + graphW * i / (values.size() - 1f);
                String dateLabel = labels.get(i);
                if (dateLabel.length() >= 10) dateLabel = dateLabel.substring(5, 10);
                canvas.save();
                canvas.rotate(-35, x, padT + graphH + dp(35));
                canvas.drawText(dateLabel, x, padT + graphH + dp(35), paint);
                canvas.restore();
            }
            paint.setTextAlign(android.graphics.Paint.Align.LEFT);
        }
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

    private class GLAvatarView extends GLSurfaceView {
        private final AvatarRenderer renderer;
        private float downX, downY;
        GLAvatarView(Context context, double bmi) {
            super(context);
            setEGLContextClientVersion(2);
            renderer = new AvatarRenderer(bmi);
            setRenderer(renderer);
            setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);
            setOnTouchListener((view, event) -> {
                if (event.getAction() == android.view.MotionEvent.ACTION_DOWN) {
                    downX = event.getX(); downY = event.getY(); return true;
                }
                if (event.getAction() == android.view.MotionEvent.ACTION_MOVE) {
                    float dx = event.getX() - downX;
                    float dy = event.getY() - downY;
                    downX = event.getX(); downY = event.getY();
                    renderer.rotate(dx * .65f, dy * .45f);
                    return true;
                }
                return event.getAction() == android.view.MotionEvent.ACTION_UP;
            });
        }
        void setBmi(double value) { renderer.setBmi(value); }
        void setLook(int which, int value) { renderer.setLook(which, value); }
        void setFeature(int which,float value){renderer.setFeature(which,value);}
        @Override public void onPause() { super.onPause(); }
    }

    private class AvatarRenderer implements GLSurfaceView.Renderer {
        private final float[] projection=new float[16], view=new float[16], vp=new float[16], model=new float[16], mvp=new float[16];
        private Sphere sphere;
        private int program,posHandle,normalHandle,mvpHandle,modelHandle,colorHandle;
        private volatile float angleY=-12f,angleX=3f,bodyWidth=1f;
        private volatile float faceWidth=1f,faceHeight=1f,jawWidth=1f,eyeSize=1f,eyeGap=1f,noseSize=1f,lipSize=1f,browTilt=0f;
        private volatile int skin=prefs.getInt("avatar_skin",0),hair=prefs.getInt("avatar_hair",0),
                outfit=prefs.getInt("avatar_outfit",0),style=prefs.getInt("avatar_style",0);
        private final int[] skins={0xFFFFDCCB,0xFFE8B58F,0xFFB97850,0xFF75452F};
        private final int[] hairs={0xFF684331,0xFF292126,0xFFE7BD55,0xFFB94F37,0xFFD77DA6};
        private final int[] clothes={0xFFC66C94,0xFF9A83C7,0xFF76A9D2,0xFF78A98A,0xFF514653,0xFFFDFBFC};
        AvatarRenderer(double bmi){setBmi(bmi);}
        void rotate(float x,float y){angleY+=x;angleX=Math.max(-18,Math.min(18,angleX+y));}
        void setBmi(double bmi){bodyWidth=bmi<0?1f:(float)Math.max(.82,Math.min(1.24,Math.sqrt(bmi/21.75)));}
        void setLook(int which,int value){if(which==0)skin=value;else if(which==1)hair=value;else if(which==2)style=value;else outfit=value;}
        void setFeature(int which,float value){float v=Math.max(-1f,Math.min(1f,value));if(which==0)faceWidth=1f+v*.20f;else if(which==1)faceHeight=1f+v*.17f;else if(which==2)jawWidth=1f+v*.30f;else if(which==3)eyeSize=1f+v*.35f;else if(which==4)eyeGap=1f+v*.22f;else if(which==5)noseSize=1f+v*.35f;else if(which==6)lipSize=1f+v*.45f;else if(which==7)browTilt=v*12f;}
        @Override public void onSurfaceCreated(GL10 gl,EGLConfig config){
            GLES20.glClearColor(1f,.965f,.98f,1f);
            GLES20.glEnable(GLES20.GL_DEPTH_TEST);
            GLES20.glEnable(GLES20.GL_BLEND);
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA,GLES20.GL_ONE_MINUS_SRC_ALPHA);
            String vertex="uniform mat4 uMVP; uniform mat4 uModel; attribute vec3 aPosition; attribute vec3 aNormal; varying vec3 vNormal; varying vec3 vPos;"+
                "void main(){vec4 world=uModel*vec4(aPosition,1.0);vPos=world.xyz;vNormal=normalize(mat3(uModel)*aNormal);gl_Position=uMVP*vec4(aPosition,1.0);}";
            String fragment="precision mediump float;uniform vec4 uColor;varying vec3 vNormal;varying vec3 vPos;"+
                "void main(){vec3 n=normalize(vNormal);vec3 l=normalize(vec3(-.45,.82,1.0));float d=max(dot(n,l),0.0);"+
                "float fill=max(dot(n,normalize(vec3(.7,.15,.6))),0.0)*.16;float rim=pow(1.0-max(dot(n,vec3(0.0,0.0,1.0)),0.0),2.0)*.10;"+
                "float spec=pow(max(dot(reflect(-l,n),normalize(vec3(0.0,0.0,1.0))),0.0),22.0)*.22;float light=.42+.48*d+fill+rim;vec3 base=uColor.rgb*light;gl_FragColor=vec4(base+vec3(spec),uColor.a);}";
            program=createProgram(vertex,fragment);
            posHandle=GLES20.glGetAttribLocation(program,"aPosition");normalHandle=GLES20.glGetAttribLocation(program,"aNormal");
            mvpHandle=GLES20.glGetUniformLocation(program,"uMVP");modelHandle=GLES20.glGetUniformLocation(program,"uModel");
            colorHandle=GLES20.glGetUniformLocation(program,"uColor");
            sphere=new Sphere(32,24);
        }
        @Override public void onSurfaceChanged(GL10 gl,int width,int height){
            GLES20.glViewport(0,0,width,height);float ratio=(float)width/Math.max(1,height);
            Matrix.frustumM(projection,0,-ratio,ratio,-1,1,2.5f,24f);
        }
        @Override public void onDrawFrame(GL10 gl){
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT|GLES20.GL_DEPTH_BUFFER_BIT);
            Matrix.setLookAtM(view,0,0f,0f,8.6f,0f,0f,0f,0f,1f,0f);Matrix.multiplyMM(vp,0,projection,0,view,0);
            GLES20.glUseProgram(program);GLES20.glEnableVertexAttribArray(posHandle);GLES20.glEnableVertexAttribArray(normalHandle);
            sphere.vertices.position(0);GLES20.glVertexAttribPointer(posHandle,3,GLES20.GL_FLOAT,false,24,sphere.vertices);
            sphere.vertices.position(3);GLES20.glVertexAttribPointer(normalHandle,3,GLES20.GL_FLOAT,false,24,sphere.vertices);
            int sk=skins[0],hc=hairs[0],cl=0xFFFDFBFC;
            int skinShadow=shadeColor(sk,.82f),hairLight=shadeColor(hc,1.16f),clothShadow=shadeColor(cl,.72f);

            // White crop top and loose baggy trousers.
            int pants=0xFF34313A;
            drawPart(-.30f,-1.00f,0f,.27f*bodyWidth,.73f,.23f,pants);
            drawPart(.30f,-1.00f,0f,.27f*bodyWidth,.73f,.23f,pants);
            drawPart(-.30f,-1.68f,.10f,.245f,.17f,.36f,0xFF554452);
            drawPart(.30f,-1.68f,.10f,.245f,.17f,.36f,0xFF554452);
            drawPart(-.30f,-1.64f,.31f,.15f,.035f,.025f,0xFFFFD9E5);
            drawPart(.30f,-1.64f,.31f,.15f,.035f,.025f,0xFFFFD9E5);

            // Neck, shoulders, white cropped shirt and visible waist.
            drawPart(0f,.79f,0f,.19f,.35f,.19f,sk);
            drawPart(0f,.22f,0f,.53f,.53f*bodyWidth,.30f,cl);
            drawPart(0f,-.18f,.015f,.48f,.12f*bodyWidth,.29f,sk);
            drawPart(-.43f,.48f,0f,.27f,.28f,.30f,cl);
            drawPart(.43f,.48f,0f,.27f,.28f,.30f,cl);
            drawPart(0f,.59f,.275f,.25f,.10f,.035f,0xFFFFFFFF);
            drawPart(0f,-.28f,.32f,.40f,.018f,.012f,0xFF25232B);

            // Arms with shoulders, forearms and hands
            drawRotatedPart(-.72f,.30f,0f,.17f,.43f,.18f,sk,-17f);
            drawRotatedPart(.72f,.30f,0f,.17f,.43f,.18f,sk,17f);
            drawRotatedPart(-.84f,-.22f,.035f,.145f,.37f,.15f,sk,-8f);
            drawRotatedPart(.84f,-.22f,.035f,.145f,.37f,.15f,sk,8f);
            drawPart(-.88f,-.56f,.08f,.14f,.17f,.13f,sk);
            drawPart(.88f,-.56f,.08f,.14f,.17f,.13f,sk);

            // Head, ears and layered hair silhouette
            drawPart(0f,1.22f,0f,.51f*faceWidth,.62f*faceHeight,.44f,sk);
            drawPart(-.51f*faceWidth,1.20f,.015f,.085f,.14f,.10f,sk);
            drawPart(.51f*faceWidth,1.20f,.015f,.085f,.14f,.10f,sk);
            drawPart(0f,.91f,.045f,.37f*jawWidth,.29f,.34f,sk);
            drawPart(0f,1.60f,-.045f,.55f,.31f,.47f,hc);
            if(style==0){
                drawPart(-.49f,.94f,-.02f,.145f,.72f,.22f,hc);
                drawPart(.49f,.94f,-.02f,.145f,.72f,.22f,hc);
                drawPart(-.38f,.54f,-.015f,.12f,.36f,.18f,hc);
                drawPart(.38f,.54f,-.015f,.12f,.36f,.18f,hc);
            }else if(style==1){
                drawPart(0f,1.72f,-.02f,.52f,.18f,.43f,hc);
                drawPart(-.43f,1.43f,-.02f,.12f,.34f,.18f,hc);
                drawPart(.43f,1.43f,-.02f,.12f,.34f,.18f,hc);
            }else if(style==2){
                drawPart(.54f,1.48f,-.03f,.20f,.22f,.19f,hc);
                drawPart(.49f,1.05f,-.02f,.10f,.48f,.13f,hc);
                drawPart(.57f,1.65f,-.02f,.16f,.12f,.16f,hairLight);
            }else{
                drawPart(-.43f,1.55f,-.02f,.21f,.23f,.20f,hc);
                drawPart(.43f,1.55f,-.02f,.21f,.23f,.20f,hc);
                drawPart(-.23f,1.77f,-.02f,.20f,.18f,.19f,hc);
                drawPart(.23f,1.77f,-.02f,.20f,.18f,.19f,hc);
                drawPart(-.52f,1.20f,-.01f,.12f,.35f,.14f,hc);
                drawPart(.52f,1.20f,-.01f,.12f,.35f,.14f,hc);
            }
            // Fringe and hairline
            drawPart(-.22f,1.63f,.355f,.25f,.16f,.10f,hc);
            drawPart(.18f,1.65f,.35f,.25f,.14f,.10f,hc);
            drawPart(0f,1.48f,.405f,.12f,.13f,.055f,hairLight);

            // Facial structure: eye whites, irises, pupils, eyelids, brows, nose and lips
            drawPart(-.205f*eyeGap,1.25f,.414f,.105f*eyeSize,.073f*eyeSize,.045f,0xFFFFF8F4);
            drawPart(.205f*eyeGap,1.25f,.414f,.105f*eyeSize,.073f*eyeSize,.045f,0xFFFFF8F4);
            drawRotatedPart(-.205f*eyeGap,1.305f,.442f,.108f*eyeSize,.022f,.025f,skinShadow,-3f-browTilt);
            drawRotatedPart(.205f*eyeGap,1.305f,.442f,.108f*eyeSize,.022f,.025f,skinShadow,3f+browTilt);
            drawRotatedPart(-.205f*eyeGap,1.205f,.443f,.095f*eyeSize,.012f,.018f,0xFF76505B,2f);
            drawRotatedPart(.205f*eyeGap,1.205f,.443f,.095f*eyeSize,.012f,.018f,0xFF76505B,-2f);
            drawPart(-.205f*eyeGap,1.25f,.455f,.043f*eyeSize,.052f*eyeSize,.022f,0xFF75516A);
            drawPart(.205f*eyeGap,1.25f,.455f,.043f*eyeSize,.052f*eyeSize,.022f,0xFF75516A);
            drawPart(-.205f*eyeGap,1.25f,.475f,.022f*eyeSize,.038f*eyeSize,.012f,0xFF30252D);
            drawPart(.205f*eyeGap,1.25f,.475f,.022f*eyeSize,.038f*eyeSize,.012f,0xFF30252D);
            drawPart(-.22f,1.275f,.489f,.012f,.014f,.008f,Color.WHITE);
            drawPart(.19f,1.275f,.489f,.012f,.014f,.008f,Color.WHITE);
            drawRotatedPart(-.205f,1.37f,.43f,.12f,.025f,.035f,hc,-7f);
            drawRotatedPart(.205f,1.37f,.43f,.12f,.025f,.035f,hc,7f);
            drawPart(0f,1.15f,.455f,.045f*noseSize,.12f*noseSize,.045f*noseSize,sk);
            drawPart(0f,1.095f,.49f,.075f*noseSize,.045f*noseSize,.045f*noseSize,shadeColor(sk,.88f));
            drawPart(-.035f,1.075f,.51f,.018f,.012f,.012f,skinShadow);
            drawPart(.035f,1.075f,.51f,.018f,.012f,.012f,skinShadow);
            drawPart(0f,.985f,.462f,.105f*lipSize,.025f*lipSize,.025f,0xFF9E5368);
            drawPart(0f,.955f,.46f,.075f*lipSize,.018f*lipSize,.022f,0xFFB96D7D);
            drawPart(-.32f,1.10f,.365f,.10f,.055f,.018f,0x35EF8FAE);
            drawPart(.32f,1.10f,.365f,.10f,.055f,.018f,0x35EF8FAE);
            drawPart(0f,.84f,.30f,.11f,.025f,.018f,0xFFFFD56F);

            GLES20.glDisableVertexAttribArray(posHandle);GLES20.glDisableVertexAttribArray(normalHandle);
        }
        private int shadeColor(int color,float factor){
            return Color.rgb(Math.min(255,(int)(Color.red(color)*factor)),Math.min(255,(int)(Color.green(color)*factor)),Math.min(255,(int)(Color.blue(color)*factor)));
        }
        private void drawRotatedPart(float x,float y,float z,float sx,float sy,float sz,int color,float rotation){
            Matrix.setIdentityM(model,0);Matrix.rotateM(model,0,angleX,1,0,0);Matrix.rotateM(model,0,angleY,0,1,0);
            Matrix.translateM(model,0,x,y,z);Matrix.rotateM(model,0,rotation,0,0,1);Matrix.scaleM(model,0,sx,sy,sz);
            drawModel(color);
        }
        private void drawPart(float x,float y,float z,float sx,float sy,float sz,int color){
            Matrix.setIdentityM(model,0);Matrix.rotateM(model,0,angleX,1,0,0);Matrix.rotateM(model,0,angleY,0,1,0);
            Matrix.translateM(model,0,x,y,z);Matrix.scaleM(model,0,sx,sy,sz);drawModel(color);
        }
        private void drawModel(int color){
            Matrix.multiplyMM(mvp,0,vp,0,model,0);
            GLES20.glUniformMatrix4fv(mvpHandle,1,false,mvp,0);GLES20.glUniformMatrix4fv(modelHandle,1,false,model,0);
            GLES20.glUniform4f(colorHandle,Color.red(color)/255f,Color.green(color)/255f,Color.blue(color)/255f,Color.alpha(color)/255f);
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES,0,sphere.count);
        }
        private int createProgram(String vs,String fs){
            int v=GLES20.glCreateShader(GLES20.GL_VERTEX_SHADER);GLES20.glShaderSource(v,vs);GLES20.glCompileShader(v);
            int f=GLES20.glCreateShader(GLES20.GL_FRAGMENT_SHADER);GLES20.glShaderSource(f,fs);GLES20.glCompileShader(f);
            int p=GLES20.glCreateProgram();GLES20.glAttachShader(p,v);GLES20.glAttachShader(p,f);GLES20.glLinkProgram(p);return p;
        }
    }

    private static class Sphere {
        final FloatBuffer vertices; final int count;
        Sphere(int stacks,int slices) {
            java.util.ArrayList<Float> data = new java.util.ArrayList<>();
            for(int i=0;i<stacks;i++) {
                double lat0=Math.PI*(-.5+(double)i/stacks), lat1=Math.PI*(-.5+(double)(i+1)/stacks);
                for(int j=0;j<slices;j++) {
                    double lon0=2*Math.PI*j/slices, lon1=2*Math.PI*(j+1)/slices;
                    float[] a=point(lat0,lon0), b=point(lat1,lon0), c=point(lat1,lon1), d=point(lat0,lon1);
                    add(data,a); add(data,b); add(data,c); add(data,a); add(data,c); add(data,d);
                }
            }
            float[] raw=new float[data.size()]; for(int i=0;i<raw.length;i++) raw[i]=data.get(i);
            vertices=ByteBuffer.allocateDirect(raw.length*4).order(ByteOrder.nativeOrder()).asFloatBuffer();
            vertices.put(raw).position(0); count=raw.length/6;
        }
        private static float[] point(double lat,double lon) {
            float x=(float)(Math.cos(lat)*Math.cos(lon)), y=(float)Math.sin(lat), z=(float)(Math.cos(lat)*Math.sin(lon));
            return new float[]{x,y,z,x,y,z};
        }
        private static void add(java.util.ArrayList<Float> out,float[] v) { for(float n:v) out.add(n); }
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

    private void addAvatarSlider(LinearLayout panel,String title,String key,GLAvatarView avatar,int feature) {
        TextView caption=label(title);caption.setTextSize(14);caption.setTextColor(0xFF654B59);panel.addView(caption);
        SeekBar seek=new SeekBar(this);seek.setMax(100);int saved=prefs.getInt(key,50);seek.setProgress(saved);avatar.setFeature(feature,(saved-50)/50f);
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar bar,int value,boolean fromUser){avatar.setFeature(feature,(value-50)/50f);if(fromUser)prefs.edit().putInt(key,value).apply();}
            public void onStartTrackingTouch(SeekBar bar){} public void onStopTrackingTouch(SeekBar bar){}
        });
        panel.addView(seek,new LinearLayout.LayoutParams(-1,dp(38)));
    }
    private void addAvatarChoice(LinearLayout panel, String title, String[] options, String key, GLAvatarView avatar, int which) {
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

    private void scheduleRandomJournalReminderIfMissing() {
        Intent intent = new Intent(this, ReminderReceiver.class);
        intent.putExtra("message", "Bugünkü yemek, su ve günlük notlarını eklemeyi unutma 🌸");
        intent.putExtra("key", "journal_reminder");
        int flags = PendingIntent.FLAG_NO_CREATE | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
        PendingIntent existing = PendingIntent.getBroadcast(this, "journal_reminder".hashCode(), intent, flags);
        if (existing != null) return;
        java.util.Calendar when = java.util.Calendar.getInstance();
        java.util.Random random = new java.util.Random();
        when.set(java.util.Calendar.HOUR_OF_DAY, 9 + random.nextInt(12));
        when.set(java.util.Calendar.MINUTE, random.nextInt(60));
        when.set(java.util.Calendar.SECOND, 0);
        when.set(java.util.Calendar.MILLISECOND, 0);
        if (when.getTimeInMillis() <= System.currentTimeMillis()) when.add(java.util.Calendar.DAY_OF_YEAR, 1);
        AlarmManager alarm = (AlarmManager)getSystemService(ALARM_SERVICE);
        PendingIntent pi = PendingIntent.getBroadcast(this, "journal_reminder".hashCode(), intent,
                PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));
        if (alarm != null) alarm.setInexact(AlarmManager.RTC_WAKEUP, when.getTimeInMillis(), pi);
    }

    private void cancelSavedReminderGroup(String key) {
        String saved = prefs.getString(key + "_times", "");
        if (saved.isEmpty()) saved = prefs.getString(key, "");
        if (!saved.isEmpty()) {
            for (String time : saved.split(",")) {
                if (!time.trim().isEmpty()) cancelReminder(key + "_" + time.trim().replace(":", ""));
            }
        }
        prefs.edit().remove(key + "_times").remove(key).apply();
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
            channel.setDescription("Yalnızca ilaç saati hatırlatmaları");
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
        recordPetMeal(query);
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
        showFoodSparkleAnimation();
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
            if (difference > 0) { queueWaterPourAnimation(difference * ml); recordPetWater(difference * ml); }
            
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


    private static final int REQUEST_MEAL_PHOTO = 731;
    private String pendingPhotoDay = "";


    private void addAssistantBubble() {
        View contentView = findViewById(android.R.id.content);
        if (!(contentView instanceof android.widget.FrameLayout)) return;
        android.widget.FrameLayout host = (android.widget.FrameLayout) contentView;
        // Overlay yerine gerçek bir tıklanabilir çocuk görünüm kullan: ViewGroupOverlay dokunma olaylarını almaz.
        android.widget.FrameLayout bubbleLayer = new android.widget.FrameLayout(this);
        bubbleLayer.setClipChildren(false);
        bubbleLayer.setClipToPadding(false);
        android.widget.FrameLayout.LayoutParams layerParams = new android.widget.FrameLayout.LayoutParams(-1, -1);
        host.addView(bubbleLayer, layerParams);

        TextView bubble = new TextView(this);
        bubble.setText("✦");
        bubble.setContentDescription("Mimoza Asistanı'nı aç");
        bubble.setTextColor(Color.WHITE);
        bubble.setTextSize(27);
        bubble.setGravity(Gravity.CENTER);
        bubble.setElevation(dp(16));
        GradientDrawable shape = new GradientDrawable();
        shape.setShape(GradientDrawable.OVAL);
        shape.setColor(PINK);
        shape.setStroke(dp(3), Color.WHITE);
        bubble.setBackground(shape);
        bubble.setClickable(true);
        bubble.setFocusable(true);
        bubble.setOnClickListener(v -> openMimozaAssistant());
        int size = dp(60);
        android.widget.FrameLayout.LayoutParams bubbleParams = new android.widget.FrameLayout.LayoutParams(size, size, Gravity.BOTTOM | Gravity.RIGHT);
        bubbleParams.rightMargin = dp(16);
        bubbleParams.bottomMargin = dp(92);
        bubbleLayer.addView(bubble, bubbleParams);
        bubble.setScaleX(.75f); bubble.setScaleY(.75f); bubble.setAlpha(0f);
        bubble.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(320)
                .setInterpolator(new android.view.animation.OvershootInterpolator(1.3f)).start();
    }

    private void openMimozaAssistant() {
        final android.app.Dialog dialog=new android.app.Dialog(this);
        LinearLayout page=new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(18),dp(18),dp(18),dp(12));
        page.setBackgroundColor(PALE);
        LinearLayout header=new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title=label("Mimoza Asistan ✨");
        title.setTextSize(23);title.setTypeface(null,Typeface.BOLD);title.setTextColor(PINK);
        header.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        Button settings=button("⚙");
        settings.setContentDescription("Yapay zekâ API ayarları");
        settings.setOnClickListener(v->showAssistantKeyDialog(null));
        header.addView(settings,new LinearLayout.LayoutParams(dp(48),dp(44)));
        Button close=button("Kapat");close.setOnClickListener(v->dialog.dismiss());header.addView(close);
        page.addView(header);
        TextView intro=label("İstediğini kendi cümlelerinle sorabilirsin. Günlük kayıtlarını da dikkate alırım. 🌸");
        LinearLayout.LayoutParams introP=new LinearLayout.LayoutParams(-1,-2);introP.topMargin=dp(10);page.addView(intro,introP);
        ScrollView scroll=new ScrollView(this);
        LinearLayout chat=new LinearLayout(this);chat.setOrientation(LinearLayout.VERTICAL);chat.setPadding(0,dp(14),0,dp(12));scroll.addView(chat);
        page.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        addAssistantMessage(chat,"Merhaba! Ben Mimoza 🌷 Bana aklına gelen her şeyi yazabilirsin. Çevrim içi yanıt için önce ücretsiz Gemini API anahtarını eklemen gerekiyor.");
        LinearLayout quickPrompts = new LinearLayout(this);
        quickPrompts.setOrientation(LinearLayout.HORIZONTAL);
        quickPrompts.setPadding(0, dp(8), 0, dp(8));
        for (String prompt : new String[]{"Bugünkü özetim", "Yemek fikri", "İlerlemem"}) {
            Button chip = button(prompt);
            chip.setTextSize(11);
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, dp(42), 1);
            cp.setMargins(dp(3), 0, dp(3), 0);
            quickPrompts.addView(chip, cp);
            chip.setOnClickListener(v -> sendAssistantQuestion(prompt,chat,scroll,null));
        }
        page.addView(quickPrompts);
        LinearLayout composer=new LinearLayout(this);composer.setGravity(Gravity.CENTER_VERTICAL);
        EditText input=new EditText(this);input.setHint("İstediğini yaz...");input.setMaxLines(4);
        composer.addView(input,new LinearLayout.LayoutParams(0,-2,1));
        Button send=button("Gönder");composer.addView(send);page.addView(composer);
        send.setOnClickListener(v->{String q=input.getText().toString().trim();if(q.isEmpty())return;input.setText("");sendAssistantQuestion(q,chat,scroll,send);});
        input.setOnEditorActionListener((v,action,event)->{
            if(action==android.view.inputmethod.EditorInfo.IME_ACTION_SEND ||
                    (event!=null&&event.getKeyCode()==android.view.KeyEvent.KEYCODE_ENTER&&event.getAction()==android.view.KeyEvent.ACTION_DOWN)){
                String q=input.getText().toString().trim();
                if(!q.isEmpty()){input.setText("");sendAssistantQuestion(q,chat,scroll,send);}
                return true;
            }
            return false;
        });
        dialog.setContentView(page);dialog.show();
        if(dialog.getWindow()!=null){dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);dialog.getWindow().setLayout(-1,-1);}
    }

    private void showAssistantKeyDialog(Runnable afterSave) {
        LinearLayout panel=new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(20),dp(18),dp(20),dp(12));
        panel.setBackground(roundedBackground(PALE,24,0xFFE9B9CD));
        TextView heading=label("Mimoza'yı çevrim içi yapalım ✨");
        heading.setTextColor(PINK);heading.setTextSize(19);heading.setTypeface(null,Typeface.BOLD);
        panel.addView(heading);
        TextView info=label("Google AI Studio'dan ücretsiz Gemini API anahtarı oluşturup buraya ekle. Ücretsiz kullanım kotası Google hesabına ve modele göre değişebilir.");
        LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(-1,-2);ip.topMargin=dp(8);panel.addView(info,ip);
        EditText keyInput=new EditText(this);
        keyInput.setSingleLine(true);keyInput.setHint("Gemini API anahtarın");
        keyInput.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        keyInput.setText(prefs.getString("gemini_api_key",""));
        LinearLayout.LayoutParams kp=new LinearLayout.LayoutParams(-1,-2);kp.topMargin=dp(10);panel.addView(keyInput,kp);
        TextView privacy=label("Anahtar bu uygulamanın cihazındaki özel ayarlarında saklanır. Kimseyle paylaşma; herkese açık APK içine anahtar gömme.");
        privacy.setTextSize(12);LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-1,-2);pp.topMargin=dp(6);panel.addView(privacy,pp);
        android.app.AlertDialog dlg=new android.app.AlertDialog.Builder(this).setView(panel)
            .setNegativeButton("Vazgeç",null).setNeutralButton("Anahtar oluştur",null).setPositiveButton("Kaydet",null).create();
        dlg.setOnShowListener(x->{
            dlg.getButton(android.app.AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->{
                try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://aistudio.google.com/apikey")));}catch(Exception ignored){}
            });
            dlg.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
                String key=keyInput.getText().toString().trim();
                if(key.length()<20){keyInput.setError("Geçerli bir API anahtarı gir.");return;}
                prefs.edit().putString("gemini_api_key",key).apply();
                dlg.dismiss();
                Toast.makeText(this,"API anahtarı kaydedildi 🌸",Toast.LENGTH_SHORT).show();
                if(afterSave!=null)afterSave.run();
            });
        });
        dlg.show();
    }

    private String buildAssistantContext() {
        String day=new SimpleDateFormat("yyyyMMdd",Locale.getDefault()).format(new Date());
        int done=0;
        for(int i=0;i<meals.length;i++)if(prefs.getBoolean(day+"_meal_"+i,false))done++;
        int water=prefs.getInt(day+"_water",0),steps=prefs.getInt(day+"_steps",0),kcal=prefs.getInt(day+"_calorie_total",0);
        String note=prefs.getString(day+"_note","");
        return "Mimoza uygulamasında bugün için kayıtlı veriler: tamamlandı olarak işaretlenen öğün "+done+"/"+meals.length+
            "; su "+water+" ml; adım "+steps+"; uygulamaya kaydedilen enerji "+kcal+" kcal; kullanıcının günlük notu: "+note+
            ". Bunlar eksik olabilir; kayıtlı olmayan bilgileri uydurma.";
    }

    private void sendAssistantQuestion(String question,LinearLayout chat,ScrollView scroll,Button sendButton) {
        String q=cleanDisplayText(question).trim();
        if(q.isEmpty())return;
        String key=prefs.getString("gemini_api_key","");
        if(key.isEmpty()){
            addAssistantMessage(chat,"Sen: "+q);
            addAssistantMessage(chat,"Çevrim içi yanıt verebilmem için önce Gemini API anahtarını eklemelisin. ⚙ düğmesine dokun.");
            showAssistantKeyDialog(()->sendAssistantQuestion(q,chat,scroll,sendButton));
            return;
        }
        addAssistantMessage(chat,"Sen: "+q);
        TextView waiting=label("Mimoza düşünüyor... ✨");
        waiting.setTextColor(PINK);waiting.setPadding(dp(12),dp(10),dp(12),dp(10));chat.addView(waiting);
        if(sendButton!=null)sendButton.setEnabled(false);
        scroll.post(()->scroll.fullScroll(View.FOCUS_DOWN));

        final JSONObject request;
        try {
            JSONObject system=new JSONObject();
            system.put("parts",new JSONArray().put(new JSONObject().put("text",
                "Sen Mimoza adlı Türkçe kişisel yaşam ve beslenme takip uygulamasının nazik, akıllı, doğal konuşan asistanısın. Kullanıcının yazdığı HER soruya, konu kısayollarda olmasa bile doğrudan cevap ver. Bilmediğin şeyi uydurma; gerektiğinde netleştirici tek soru sor. Uygulama verilerini yalnızca ilgiliyse kullan. Günlük özet istendiğinde kayıtları anlaşılır biçimde özetle ve mutlaka uygulanabilir, nazik bir öneri ekle; kayıt olmayan veriyi varmış gibi gösterme. Kilo/kalori konusunda yargılayıcı olma, aşırı kısıtlama veya hızlı kilo değişimi önerme; tıbbi tanı koyma. Yanıtların Türkçe, sıcak ve okunaklı olsun. Markdown kullanabilirsin ama literal /n veya \\\\n yazma; gerçek satır sonları kullan. Uygulama verisi: "+buildAssistantContext())));
            JSONArray contents=new JSONArray();
            for(JSONObject item:assistantHistory)contents.put(item);
            contents.put(new JSONObject().put("role","user").put("parts",new JSONArray().put(new JSONObject().put("text",q))));
            request=new JSONObject();
            request.put("systemInstruction",system);
            request.put("contents",contents);
            request.put("generationConfig",new JSONObject().put("temperature",0.7).put("maxOutputTokens",900));
        } catch(Exception e) {
            waiting.setText("İstek hazırlanamadı. Tekrar dener misin?");
            if(sendButton!=null)sendButton.setEnabled(true);
            return;
        }

        new Thread(()->{
            HttpURLConnection connection=null;
            String answer=null,error=null;
            try {
                URL url=new URL("https://generativelanguage.googleapis.com/v1beta/models/"+GEMINI_MODEL+":generateContent");
                connection=(HttpURLConnection)url.openConnection();
                connection.setRequestMethod("POST");connection.setConnectTimeout(15000);connection.setReadTimeout(30000);
                connection.setRequestProperty("Content-Type","application/json; charset=UTF-8");
                connection.setRequestProperty("x-goog-api-key",key);connection.setDoOutput(true);
                byte[] bytes=request.toString().getBytes(StandardCharsets.UTF_8);
                try(OutputStream os=connection.getOutputStream()){os.write(bytes);}
                int code=connection.getResponseCode();
                InputStream stream=(code>=200&&code<300)?connection.getInputStream():connection.getErrorStream();
                StringBuilder raw=new StringBuilder();
                if(stream!=null)try(BufferedReader reader=new BufferedReader(new InputStreamReader(stream,StandardCharsets.UTF_8))){
                    String line;while((line=reader.readLine())!=null)raw.append(line);
                }
                JSONObject response=new JSONObject(raw.toString());
                if(code>=200&&code<300){
                    JSONArray candidates=response.optJSONArray("candidates");
                    if(candidates!=null&&candidates.length()>0){
                        JSONObject content=candidates.getJSONObject(0).optJSONObject("content");
                        JSONArray parts=content==null?null:content.optJSONArray("parts");
                        if(parts!=null)for(int i=0;i<parts.length();i++){
                            String part=parts.getJSONObject(i).optString("text","");
                            if(!part.isEmpty())answer=(answer==null?"":answer)+part;
                        }
                    }
                    if(answer==null||answer.trim().isEmpty())error="Yanıt boş geldi. Biraz farklı yazarak tekrar dener misin?";
                } else {
                    JSONObject detail=response.optJSONObject("error");
                    String message=detail==null?"":detail.optString("message","");
                    error=code==400||code==403?"API anahtarı veya model erişimi kontrol edilmeli. "+message:
                        code==429?"Ücretsiz kullanım kotası dolmuş olabilir. Bir süre sonra tekrar dene.":"Bağlantı hatası ("+code+"). "+message;
                }
            } catch(Exception e) {
                error="İnternet bağlantısı kurulamadı. Bağlantını kontrol edip tekrar dene.";
            } finally {if(connection!=null)connection.disconnect();}
            final String result=answer,problem=error;
            runOnUiThread(()->{
                if(isFinishing())return;
                chat.removeView(waiting);
                if(sendButton!=null)sendButton.setEnabled(true);
                if(result!=null){
                    String clean=cleanDisplayText(result);
                    try{
                        assistantHistory.add(new JSONObject().put("role","user").put("parts",new JSONArray().put(new JSONObject().put("text",q))));
                        assistantHistory.add(new JSONObject().put("role","model").put("parts",new JSONArray().put(new JSONObject().put("text",clean))));
                        while(assistantHistory.size()>12)assistantHistory.remove(0);
                    }catch(Exception ignored){}
                    addAssistantMessage(chat,"Mimoza: "+clean);
                } else addAssistantMessage(chat,"Mimoza: "+(problem==null?"Bir hata oluştu.":problem));
                scroll.post(()->scroll.fullScroll(View.FOCUS_DOWN));
            });
        }).start();
    }

    private void addAssistantMessage(LinearLayout chat,String message) {
        TextView line=label(cleanAssistantText(message));line.setTextSize(15);line.setLineSpacing(dp(3),1f);
        line.setPadding(dp(14),dp(12),dp(14),dp(12));
        line.setBackground(roundedBackground(Color.WHITE,18,0xFFF1D0DF));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(9);chat.addView(line,p);
    }

    private String buildAssistantReply(String question) {
        String q=question==null?"":question.toLowerCase(Locale.ROOT).trim();
        String day=new SimpleDateFormat("yyyyMMdd",Locale.getDefault()).format(new Date());
        int mealsDone=0;
        for(int i=0;i<meals.length;i++) if(prefs.getBoolean(day+"_meal_"+i,false)) mealsDone++;
        int water=prefs.getInt(day+"_water",0);
        int steps=prefs.getInt(day+"_steps",0);
        int kcal=prefs.getInt(day+"_calorie_total",0);
        int mealPercent=(int)Math.round(mealsDone*100.0/meals.length);

        if(q.contains("özet")||q.contains("bugün")||q.contains("rapor")) {
            String status=mealsDone==meals.length?"Bugün tüm öğünlerini işaretlemişsin.":mealsDone==0?"Henüz öğün kaydı işaretlememişsin.":"Öğünlerinin "+mealsDone+" tanesini tamamlandı olarak kaydetmişsin.";
            return "GÜNLÜK ÖZETİN 🌸\n\n🍽️ Öğünler: "+mealsDone+"/"+meals.length+" (%"+mealPercent+")\n💧 Su: "+water+" ml\n👟 Adımlar: "+steps+"\n⚡ Kaydedilen enerji: "+kcal+" kcal\n\n"+status+"\n\nBu bilgiler yalnızca uygulamaya kaydettiğin verileri gösterir; eksik kayıtlar olabilir. Kendini tek bir güne göre değerlendirme. 💗";
        }
        if(q.contains("ilerle")||q.contains("hafta")||q.contains("başarı")) {
            return "İLERLEMEN 🌷\n\nBugünkü öğün kaydın: "+mealsDone+"/"+meals.length+"\nSu kaydın: "+water+" ml\nAdım kaydın: "+steps+"\n\nHaftalık ilerlemeni, rozetlerini ve başarı takvimini İlerlemem bölümünden görebilirsin. Küçük ve sürdürülebilir adımlar da ilerlemedir. 💗";
        }
        if(q.contains("öner")||q.contains("ne yiy")||q.contains("yemek")||q.contains("tarif")) {
            return "BUGÜN İÇİN YEMEK FİKİRLERİ 🍓\n\n• Peynirli-yumurtalı tost ve yanında meyve\n• Yoğurt, yulaf, muz ve ceviz\n• Mercimek çorbası, pilav ve cacık\n• Menemen, ekmek ve peynir\n\nBunlar yalnızca genel fikirler; açlığına, damak zevkine ve ihtiyaçlarına göre seçim yapabilirsin. 💗";
        }
        if(q.contains("su")||q.contains("iç")) {
            return "SU KAYDIN 💧\n\nBugün Mimoza'ya "+water+" ml su kaydetmişsin.\n\nSusadığında su içmeyi ve gün içine yaymayı deneyebilirsin. Su ihtiyacı kişiye, havaya ve hareket düzeyine göre değişir.";
        }
        if(q.contains("adım")||q.contains("yürü")||q.contains("hareket")) {
            return "HAREKET KAYDIN 👟\n\nBugünkü adım sayın: "+steps+"\n\nKendini iyi hissettiğin ölçüde hareket et. Dinlenmek de bakımın bir parçası. 🌸";
        }
        if(q.contains("hatırlat")) return "HATIRLATICILAR 🔔\n\nMimoza'daki hatırlatıcılar bölümünden saat ekleyebilir, mevcut hatırlatıcılarını düzenleyebilirsin.";
        if(q.contains("rozet")) return "ROZETLERİN 🏅\n\nÖğün, su ve adım kayıtlarına bağlı küçük başarılarını İlerlemem bölümündeki rozetler alanında görebilirsin. Bu bir yarış değil; kendi tempon yeterli. 💗";
        if(q.contains("foto")||q.contains("günlük")) return "FOTOĞRAFLI GÜNLÜK 📸\n\nFotoğraflı yemek günlüğü bölümünden galerinden bir fotoğraf seçerek gününe ekleyebilirsin.";
        if(q.contains("kalori")||q.contains("enerji")) return "ENERJİ KAYDIN ⚡\n\nBugün uygulamaya "+kcal+" kcal kaydetmişsin.\n\nKalori sayısı tek başına sağlığını veya bir günün başarısını göstermez. Yeterli ve dengeli beslenmek daha önemlidir.";
        if(q.contains("kilo")||q.contains("ölçü")) return "Kilo değişimleri gün içinde su, yemek ve başka doğal etkenlerle oynayabilir. Tek bir ölçüme fazla anlam yükleme. Sağlıkla ilgili kişisel hedefleri doktor veya diyetisyenle değerlendirmek en güvenlisidir. 💗";
        if(q.contains("nasılsın")||q.contains("merhaba")||q.equals("selam")) return "Merhaba! 🌸 Buradayım. Günlük özetini çıkarabilir, yemek fikirleri sunabilir veya Mimoza'daki ilerlemeni açıklayabilirim.";
        return "Sana yardımcı olayım. 🌷\n\nŞunları sorabilirsin:\n• Bugünkü özetim\n• Haftalık ilerlemem ve rozetlerim\n• Yemek fikri\n• Su ve adım kaydım\n• Kalori kaydım\n• Hatırlatıcılar ve fotoğraflı günlük\n\nŞu anda yanıtlarımı Mimoza'ya kaydettiğin bilgiler ve uygulama içi rehber üzerinden oluşturuyorum.";
    }

    private String cleanDisplayText(String message) {
        if(message==null)return "";
        return message.replace("\\r\\n","\n")
                .replace("\\n","\n")
                .replace("/n","\n")
                .replace("\r\n","\n")
                .replace('\r','\n')
                .trim();
    }

    private String cleanAssistantText(String message) {
        return cleanDisplayText(message);
    }

    private void addMimozaPlusFeatures(String today) {
        addSection("Fotoğraflı yemek günlüğüm 📸");
        TextView photoStatus=label(prefs.getString(today+"_meal_photo_label","Henüz fotoğraf eklemedin."));
        addCard(photoStatus);
        Button photo=button("Yemek fotoğrafı ekle");
        photo.setOnClickListener(v->{pendingPhotoDay=today;Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT);pick.addCategory(Intent.CATEGORY_OPENABLE);pick.setType("image/*");startActivityForResult(pick,REQUEST_MEAL_PHOTO);});
        addCard(photo);

        addSection("Akıllı yemek önerileri 🍓");
        TextView suggestion=label("Sana fikirler hazırlayayım.");
        addCard(suggestion);
        String[] ideas={"Peynirli-yumurtalı tost ve ayran","Yoğurt, yulaf, muz ve ceviz","Mercimek çorbası, pilav ve cacık","Tavuklu sandviç ve meyve","Menemen, tam buğday ekmeği ve peynir","Fırında patates, yoğurt ve köfte"};
        final int[] ideaIndex={prefs.getInt("smart_idea_index",0)};
        Button refresh=button("↻ Başka yemek öner");
        refresh.setOnClickListener(v->{ideaIndex[0]=(ideaIndex[0]+1)%ideas.length;prefs.edit().putInt("smart_idea_index",ideaIndex[0]).apply();suggestion.setText("Bugünün fikri 🌷\n"+ideas[ideaIndex[0]]+"\n\nİştahına, alerjilerine ve evdeki malzemelere göre uyarlayabilirsin.");});
        addCard(refresh);

        addSection("Günlük kayıt hatırlatıcısı 🌸");
        addTextCard("Her gün rastgele bir saatte, 09.00–20.59 arasında yemek, su ve not kayıtlarını eklemen için bildirim alırsın. 🌸");

    }

    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode==REQUEST_MEAL_PHOTO&&resultCode==RESULT_OK&&data!=null&&data.getData()!=null){
            Uri uri=data.getData();
            try{getContentResolver().takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception ignored){}
            prefs.edit().putString(pendingPhotoDay+"_meal_photo",uri.toString()).putString(pendingPhotoDay+"_meal_photo_label","Yemek fotoğrafı kaydedildi 📸").apply();
            Toast.makeText(this,"Yemek fotoğrafı günlüğüne eklendi 🌸",Toast.LENGTH_SHORT).show();
        }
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
        t.setText(cleanDisplayText(text)); t.setTextColor(DARK); t.setTextSize(15);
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
        b.setText(cleanDisplayText(text));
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

    // Lightweight real-time 3D British Shorthair companion, rendered locally with OpenGL ES 2.0.
    private static class Cat3DView extends GLSurfaceView {
        private final CatRenderer renderer;
        Cat3DView(Context context) {
            super(context);
            setEGLContextClientVersion(2);
            renderer = new CatRenderer();
            setRenderer(renderer);
            setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);
        }
        void rotateBy(float x,float y){renderer.rotateBy(x,y);}
        void setMood(int mood){renderer.mood=mood;}
        void setBodyScale(float scale){renderer.bodyScale=scale;}
    }

    private static class CatRenderer implements GLSurfaceView.Renderer {
        private final float[] projection=new float[16], view=new float[16], vp=new float[16], model=new float[16], temp=new float[16], rootMatrix=new float[16], localMatrix=new float[16];
        private int program, positionHandle, normalHandle, mvpHandle, modelHandle, colorHandle;
        private FloatBuffer vertices, normals;
        private int vertexCount;
        volatile float angle=0f, tilt=0f, bodyScale=1f;
        volatile int mood=0;
        private long startTime;
        private static final String VERTEX =
            "attribute vec3 aPosition; attribute vec3 aNormal; uniform mat4 uMVP; uniform mat4 uModel; varying vec3 vN; varying vec3 vP; void main(){ vec4 p=uModel*vec4(aPosition,1.0); vP=p.xyz; vN=mat3(uModel)*aNormal; gl_Position=uMVP*vec4(aPosition,1.0); }";
        private static final String FRAGMENT =
            "precision mediump float; uniform vec4 uColor; varying vec3 vN; varying vec3 vP; void main(){ vec3 n=normalize(vN); vec3 l=normalize(vec3(-0.45,0.8,0.7)); float d=max(dot(n,l),0.0); float light=0.48+0.52*d; gl_FragColor=vec4(uColor.rgb*light,uColor.a); }";

        void rotateBy(float x,float y){angle+=x;tilt=Math.max(-18,Math.min(18,tilt+y));}
        public void onSurfaceCreated(GL10 gl,EGLConfig config){
            GLES20.glClearColor(1f,.918f,.949f,1f);
            GLES20.glEnable(GLES20.GL_DEPTH_TEST);
            program=link(VERTEX,FRAGMENT);
            positionHandle=GLES20.glGetAttribLocation(program,"aPosition");
            normalHandle=GLES20.glGetAttribLocation(program,"aNormal");
            mvpHandle=GLES20.glGetUniformLocation(program,"uMVP");
            modelHandle=GLES20.glGetUniformLocation(program,"uModel");
            colorHandle=GLES20.glGetUniformLocation(program,"uColor");
            createSphere(); startTime=System.currentTimeMillis();
        }
        public void onSurfaceChanged(GL10 gl,int width,int height){
            GLES20.glViewport(0,0,width,height);
            Matrix.perspectiveM(projection,0,34f,Math.max(.1f,(float)width/Math.max(1,height)),.1f,30f);
            Matrix.setLookAtM(view,0,0f,0f,7.4f,0f,0f,0f,0f,1f,0f);
        }
        public void onDrawFrame(GL10 gl){
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT|GLES20.GL_DEPTH_BUFFER_BIT);
            GLES20.glUseProgram(program);
            Matrix.multiplyMM(vp,0,projection,0,view,0);
            float t=(System.currentTimeMillis()-startTime)/1000f;
            float bob=(float)Math.sin(t*2.0)*.035f;
            Matrix.setIdentityM(rootMatrix,0);
            Matrix.rotateM(rootMatrix,0,tilt,1,0,0);
            Matrix.rotateM(rootMatrix,0,angle,0,1,0);
            drawPart(0f,-.48f+bob,0f,1.08f*bodyScale,.74f*bodyScale,.57f,new float[]{.48f,.51f,.55f,1f});
            drawPart(0f,.32f+bob,0f,.69f,.67f,.63f,new float[]{.58f,.61f,.65f,1f});
            // Round ears with soft pink inner-ear insets.
            drawPart(-.43f,.91f+bob,0f,.25f,.39f,.22f,new float[]{.53f,.56f,.60f,1f});
            drawPart(.43f,.91f+bob,0f,.25f,.39f,.22f,new float[]{.53f,.56f,.60f,1f});
            drawPart(-.43f,.93f+bob,.185f,.135f,.25f,.055f,new float[]{.88f,.56f,.66f,1f});
            drawPart(.43f,.93f+bob,.185f,.135f,.25f,.055f,new float[]{.88f,.56f,.66f,1f});
            // Paws and plush tail.
            for(int i=0;i<4;i++){float x=(i<2?-.69f:.69f);float z=(i%2==0?.30f:-.30f);drawPart(x,-1.02f+bob,z,.24f,.40f,.24f,new float[]{.49f,.52f,.56f,1f});}
            drawPart(.93f,-.36f+bob,-.12f,.23f,.23f,.58f,new float[]{.54f,.57f,.61f,1f});
            // Muzzle, nose, amber eyes and pupils.
            drawPart(-.23f,.22f+bob,.57f,.27f,.19f,.13f,new float[]{.78f,.79f,.80f,1f});
            drawPart(.23f,.22f+bob,.57f,.27f,.19f,.13f,new float[]{.78f,.79f,.80f,1f});
            drawPart(-.255f,.43f+bob,.565f,.145f,.115f,.085f,new float[]{.93f,.68f,.27f,1f});
            drawPart(.255f,.43f+bob,.565f,.145f,.115f,.085f,new float[]{.93f,.68f,.27f,1f});
            drawPart(-.255f,.43f+bob,.642f,.052f,.095f,.025f,new float[]{.12f,.10f,.09f,1f});
            drawPart(.255f,.43f+bob,.642f,.052f,.095f,.025f,new float[]{.12f,.10f,.09f,1f});
            drawPart(0f,.105f+bob,.715f,.09f,.065f,.045f,new float[]{.83f,.43f,.52f,1f});
            // Whisker pads and subtle forehead stripes.
            drawPart(-.12f,.05f+bob,.65f,.16f,.105f,.075f,new float[]{.69f,.70f,.71f,1f});
            drawPart(.12f,.05f+bob,.65f,.16f,.105f,.075f,new float[]{.69f,.70f,.71f,1f});
            drawPart(0f,.69f+bob,.61f,.055f,.16f,.025f,new float[]{.43f,.46f,.50f,1f});
            if(mood==1){drawPart(0f,-.30f+bob,.59f,.18f,.12f,.10f,new float[]{.82f,.48f,.58f,1f});}
            if(mood==2){drawPart(0f,-.25f+bob,.59f,.13f,.16f,.10f,new float[]{.45f,.72f,.86f,1f});}
        }
        private void drawPart(float x,float y,float z,float sx,float sy,float sz,float[] color){
            Matrix.setIdentityM(localMatrix,0);
            Matrix.translateM(localMatrix,0,x,y,z);
            Matrix.scaleM(localMatrix,0,sx,sy,sz);
            Matrix.multiplyMM(model,0,rootMatrix,0,localMatrix,0);
            Matrix.multiplyMM(temp,0,vp,0,model,0);
            GLES20.glUniformMatrix4fv(mvpHandle,1,false,temp,0);
            GLES20.glUniformMatrix4fv(modelHandle,1,false,model,0);
            GLES20.glUniform4fv(colorHandle,1,color,0);
            vertices.position(0);normals.position(0);
            GLES20.glEnableVertexAttribArray(positionHandle);GLES20.glVertexAttribPointer(positionHandle,3,GLES20.GL_FLOAT,false,0,vertices);
            GLES20.glEnableVertexAttribArray(normalHandle);GLES20.glVertexAttribPointer(normalHandle,3,GLES20.GL_FLOAT,false,0,normals);
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES,0,vertexCount);
        }
        private void createSphere(){
            int rings=18,sectors=24;
            float[] p=new float[(rings+1)*(sectors+1)*3];
            for(int r=0;r<=rings;r++){double phi=Math.PI*r/rings;for(int s=0;s<=sectors;s++){double theta=2*Math.PI*s/sectors;int i=(r*(sectors+1)+s)*3;p[i]=(float)(Math.sin(phi)*Math.cos(theta));p[i+1]=(float)Math.cos(phi);p[i+2]=(float)(Math.sin(phi)*Math.sin(theta));}}
            java.util.ArrayList<Float> v=new java.util.ArrayList<>(),n=new java.util.ArrayList<>();
            for(int r=0;r<rings;r++)for(int s=0;s<sectors;s++){int a=r*(sectors+1)+s,b=a+sectors+1;int[] ids={a,b,a+1,a+1,b,b+1};for(int id:ids)for(int k=0;k<3;k++){v.add(p[id*3+k]);n.add(p[id*3+k]);}}
            float[] va=new float[v.size()],na=new float[n.size()];for(int i=0;i<va.length;i++){va[i]=v.get(i);na[i]=n.get(i);}
            vertices=ByteBuffer.allocateDirect(va.length*4).order(ByteOrder.nativeOrder()).asFloatBuffer();vertices.put(va).position(0);
            normals=ByteBuffer.allocateDirect(na.length*4).order(ByteOrder.nativeOrder()).asFloatBuffer();normals.put(na).position(0);
            vertexCount=va.length/3;
        }
        private int compile(int type,String source){int shader=GLES20.glCreateShader(type);GLES20.glShaderSource(shader,source);GLES20.glCompileShader(shader);int[] ok=new int[1];GLES20.glGetShaderiv(shader,GLES20.GL_COMPILE_STATUS,ok,0);if(ok[0]==0)throw new RuntimeException(GLES20.glGetShaderInfoLog(shader));return shader;}
        private int link(String vs,String fs){int p=GLES20.glCreateProgram();GLES20.glAttachShader(p,compile(GLES20.GL_VERTEX_SHADER,vs));GLES20.glAttachShader(p,compile(GLES20.GL_FRAGMENT_SHADER,fs));GLES20.glLinkProgram(p);int[] ok=new int[1];GLES20.glGetProgramiv(p,GLES20.GL_LINK_STATUS,ok,0);if(ok[0]==0)throw new RuntimeException(GLES20.glGetProgramInfoLog(p));return p;}
    }

}
