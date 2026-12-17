package org.basicos.opendevice;
import org.basicos.opendevice.root.RootDiagnostics;
import org.basicos.opendevice.hardware.PublicHardware;
import org.basicos.opendevice.hardware.PlatformDetails;
import org.basicos.opendevice.ui.MaterialIcons;
import org.basicos.opendevice.ui.CustomIcon;


import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.StatFs;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import javax.microedition.khronos.egl.*;
import javax.microedition.khronos.opengles.GL10;

public final class MainActivity extends Activity {
    private static final String NA = "Unavailable";
    private static final int PURPLE = 0xff6200ee;
    private int INK=0xff3700b3, LINE=0xffdddddd, FG=Color.BLACK, BG=Color.WHITE, MUTED=0xff666666, ACCENT=PURPLE;
    private boolean dark, tr, compact, showGraphs, hideUnknown, autoRefresh, showLines;
    private int refreshMs, textPercent, toolbarColor, visibleMask, startTab;
    private java.util.Set<String> hiddenRows;
    private android.content.SharedPreferences prefs;
    private boolean resumed;
    private final PlatformDetails platform=new PlatformDetails();
    private boolean icons;
    private ImageView logo;
    private final RootDiagnostics rootAccess=new RootDiagnostics();
    private final HardwareExtras extras=new HardwareExtras();
    private final Map<Integer,String> readings=new java.util.HashMap<>();
    private final Map<Integer,Sensor> activeSensors=new java.util.HashMap<>();
    private final SensorEventListener listener=new SensorEventListener(){public void onAccuracyChanged(Sensor s,int a){} public void onSensorChanged(SensorEvent e){StringBuilder b=new StringBuilder(); for(int j=0;j<Math.min(3,e.values.length);j++){if(j>0)b.append(" / ");b.append(String.format(Locale.US,"%.2f",e.values[j]));}readings.put(e.sensor.getType(),b.toString());}};
    private final Map<String,HardwareExtras.Graph> graphs=new LinkedHashMap<>();
    private static final String[] TABS = {"SOC", "DEVICE", "SYSTEM", "BATTERY", "SENSORS", "STORAGE", "THERMAL", "GRAPHICS", "TESTS", "ROOT", "CAMERA", "CONNECTIVITY", "DISPLAY"};
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Map<String,TextView> values = new LinkedHashMap<>();
    private final TextView[] tabLabels = new TextView[TABS.length];
    private final View[] tabLines = new View[TABS.length];
    private LinearLayout root, body;
    private ScrollView scroll;
    private int selected = 0;
    private String[] gpu = {NA, NA, NA};
    private final Runnable refresh = new Runnable() {
        @Override public void run() { updateValues(); if(autoRefresh)handler.postDelayed(this, refreshMs); }
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs=getPreferences(android.content.Context.MODE_PRIVATE);dark=prefs.getBoolean("dark",false);tr=prefs.getBoolean("turkish","tr".equals(Locale.getDefault().getLanguage()));
        compact=prefs.getBoolean("compact",false);showGraphs=prefs.getBoolean("graphs",true);hideUnknown=prefs.getBoolean("hideUnknown",false);autoRefresh=prefs.getBoolean("auto",true);showLines=prefs.getBoolean("lines",true);refreshMs=prefs.getInt("interval",2000);textPercent=prefs.getInt("textPercent",100);toolbarColor=prefs.getInt("color",PURPLE);icons=prefs.getBoolean("materialIcons",true);visibleMask=prefs.getInt("tabs",8191);if(!prefs.getBoolean("extraTabsMigrated",false)){visibleMask|=7168;prefs.edit().putInt("tabs",visibleMask).putBoolean("extraTabsMigrated",true).apply();}if(!prefs.getBoolean("rootTabMigrated",false)){visibleMask|=512;prefs.edit().putInt("tabs",visibleMask).putBoolean("rootTabMigrated",true).apply();}if(visibleMask==0)visibleMask=1;startTab=prefs.getInt("startTab",0);hiddenRows=new java.util.HashSet<>(prefs.getStringSet("hiddenRows",java.util.Collections.emptySet()));
        if(dark){BG=Color.BLACK;FG=0xffeeeeee;INK=0xffc9a7ff;LINE=0xff303030;MUTED=0xffaaaaaa;ACCENT=0xffbb86fc;setTheme(android.R.style.Theme_Material_NoActionBar);}
        if(toolbarColor!=PURPLE){ACCENT=dark?blend(toolbarColor,Color.WHITE,.45f):toolbarColor;INK=dark?ACCENT:blend(toolbarColor,Color.BLACK,.3f);}getWindow().setStatusBarColor(blend(toolbarColor,Color.BLACK,.25f));getWindow().setNavigationBarColor(BG);getWindow().getDecorView().setSystemUiVisibility(!dark&&Build.VERSION.SDK_INT>=26?View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR:0);
        selected=state==null?startTab:state.getInt("tab");if(selected<0||selected>=TABS.length||(visibleMask&(1<<selected))==0)selected=Integer.numberOfTrailingZeros(visibleMask);
        root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(BG);
        setContentView(root);
        if (Build.VERSION.SDK_INT >= 35) root.setOnApplyWindowInsetsListener((v, insets) -> {
            android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            v.setPadding(bars.left,bars.top,bars.right,bars.bottom); return insets;
        });
        LinearLayout toolbar = new LinearLayout(this); toolbar.setGravity(Gravity.CENTER_VERTICAL); toolbar.setBackgroundColor(toolbarColor);
        toolbar.setPadding(dp(12),0,dp(8),0); root.addView(toolbar, new LinearLayout.LayoutParams(-1,dp(56)));
        logo = new ImageView(this); CustomIcon.show(this,logo); toolbar.addView(logo,new LinearLayout.LayoutParams(dp(34),dp(34)));
        TextView title = label("OpenDevice",24,contrast(toolbarColor)); title.setTypeface(null,android.graphics.Typeface.BOLD); title.setPadding(dp(8),0,0,0);
        toolbar.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        ImageView menu = new ImageView(this);menu.setImageDrawable(MaterialIcons.drawable(this,"MENU",contrast(toolbarColor),24));menu.setScaleType(ImageView.ScaleType.CENTER); menu.setContentDescription("More options");
        toolbar.addView(menu,new LinearLayout.LayoutParams(dp(48),dp(48))); menu.setOnClickListener(this::showMenu);
        HorizontalScrollView tabs = new HorizontalScrollView(this); tabs.setHorizontalScrollBarEnabled(false); tabs.setFillViewport(true);
        LinearLayout strip = new LinearLayout(this); tabs.addView(strip); root.addView(tabs,new LinearLayout.LayoutParams(-1,-2));
        for(int i=0;i<TABS.length;i++) {
            final int index=i; LinearLayout item=new LinearLayout(this); item.setOrientation(LinearLayout.VERTICAL);item.setGravity(Gravity.CENTER);
            TextView t=label(t(TABS[i]),13,MUTED); t.setGravity(Gravity.CENTER); t.setTypeface(null,android.graphics.Typeface.BOLD); t.setPadding(dp(16),dp(6),dp(16),dp(6));t.setSingleLine(true);t.setMinWidth(dp(72));
            item.addView(t,new LinearLayout.LayoutParams(-2,-2)); View indicator=new View(this); item.addView(indicator,new LinearLayout.LayoutParams(-1,dp(3)));
            strip.addView(item,new LinearLayout.LayoutParams(-2,-2)); if((visibleMask&(1<<i))==0)item.setVisibility(View.GONE);tabLabels[i]=t; tabLines[i]=indicator;if(icons){t.setCompoundDrawablePadding(dp(3));t.setCompoundDrawablesWithIntrinsicBounds(null,MaterialIcons.drawable(this,TABS[i],MUTED,24),null,null);}
            item.setOnClickListener(v -> select(index)); item.setFocusable(true);
        }
        line(root);
        scroll=new ScrollView(this); root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        body=new LinearLayout(this); body.setOrientation(LinearLayout.VERTICAL); scroll.addView(body);
        gpu=readGpu(); select(selected);platform.load(getApplicationContext(),()->runOnUiThread(()->{if(!isFinishing()&&!isDestroyed()&&(selected==2||selected>=10))select(selected);}));
    }
    @Override protected void onSaveInstanceState(Bundle state){ state.putInt("tab",selected); super.onSaveInstanceState(state); }
    @Override protected void onResume(){ super.onResume(); resumed=true;if(selected==4)select(selected);else configureSensors();handler.removeCallbacks(refresh); handler.post(refresh); }
    @Override protected void onPause(){ StressTest.abort(); resumed=false;configureSensors();handler.removeCallbacks(refresh); super.onPause(); }
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private TextView label(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size*textPercent/100f);t.setTextColor(color);return t;}
    private void line(LinearLayout parent){if(!showLines)return;View v=new View(this);v.setBackgroundColor(LINE);parent.addView(v,new LinearLayout.LayoutParams(-1,dp(1)));}
    private void select(int n){
        selected=n; for(int i=0;i<TABS.length;i++){tabLabels[i].setTextColor(i==n?ACCENT:MUTED);tabLines[i].setBackgroundColor(i==n?ACCENT:Color.TRANSPARENT);tabLabels[i].setSelected(i==n);if(icons)tabLabels[i].setCompoundDrawablesWithIntrinsicBounds(null,MaterialIcons.drawable(this,TABS[i],i==n?ACCENT:MUTED,24),null,null);}
        body.removeAllViews();values.clear();graphs.clear();scroll.scrollTo(0,0);configureSensors();
        if(n==0){body.addView(org.basicos.opendevice.ui.SocBrand.header(this,socName(),INK,Math.round(22*textPercent/100f),MUTED));line(body);}
        for(Map.Entry<String,String> e: data().entrySet())if(rowVisible(e.getKey(),e.getValue()))addRow(e.getKey(),e.getValue());
        if(showGraphs&&n==0){addGraph("CPU utilization",100);addGraph("GPU utilization",100);} if(showGraphs&&n==3){addGraph("Battery level",100);addGraph("Battery temperature (°C)",60);} if(n==8) addTests();if(n==9)addRootControls();
    }
    private void addRow(String key,String value){
        LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);r.setPadding(dp(16),dp(compact?4:9),dp(16),dp(compact?4:9));r.setMinimumHeight(dp(compact?32:44));
        TextView k=label(t(key),16,FG);TextView v=label(t(value),16,INK);v.setTextIsSelectable(true);
        r.addView(k,new LinearLayout.LayoutParams(0,-2,45));r.addView(v,new LinearLayout.LayoutParams(0,-2,55));body.addView(r);line(body);values.put(key,v);
    }
    private void updateValues(){for(Map.Entry<String,String> e:data().entrySet()){TextView t=values.get(e.getKey());if(t!=null&&!t(e.getValue()).contentEquals(t.getText()))t.setText(t(e.getValue()));} if(selected==0){point("CPU utilization",extras.cpuLoad);point("GPU utilization",extras.gpuLoad);} if(selected==3){point("Battery level",extras.batteryLevel);point("Battery temperature (°C)",extras.batteryTemp);}}
    private String t(String s){return tr?HardwareExtras.tr(s):s;}
    private void configureSensors(){SensorManager sm=(SensorManager)getSystemService(SENSOR_SERVICE);if(sm==null)return;sm.unregisterListener(listener);activeSensors.clear();readings.clear();if(resumed&&selected==4){for(int type:new int[]{Sensor.TYPE_ACCELEROMETER,Sensor.TYPE_GYROSCOPE,Sensor.TYPE_LIGHT,Sensor.TYPE_PROXIMITY,Sensor.TYPE_MAGNETIC_FIELD,Sensor.TYPE_PRESSURE}){Sensor sensor=sm.getDefaultSensor(type);if(sensor!=null&&sm.registerListener(listener,sensor,SensorManager.SENSOR_DELAY_NORMAL))activeSensors.put(type,sensor);}}}
    private void addGraph(String name,float max){TextView title=label(t(name),15,FG);title.setPadding(dp(16),dp(8),dp(16),0);body.addView(title);HardwareExtras.Graph g=new HardwareExtras.Graph(this,ACCENT,LINE,FG,max);body.addView(g,new LinearLayout.LayoutParams(-1,dp(92)));graphs.put(name,g);}
    private void point(String name,float v){HardwareExtras.Graph g=graphs.get(name);if(g!=null)g.add(v);}
    private void action(String name,Runnable run){android.widget.Button b=new android.widget.Button(this);b.setText(t(name));body.addView(b);b.setOnClickListener(v->run.run());}
    private void addRootControls(){
        if(rootAccess.isBusy())return;
        if(rootAccess.isGranted()){
            action(bi("Refresh root diagnostics","Root verilerini yenile"),()->runRoot());
        }else action(bi("Request root access","Root izni iste"),()->new AlertDialog.Builder(this).setTitle("Root").setMessage(bi("Request superuser permission to read hardware diagnostics? No settings or files are modified.","Donanım bilgilerini okumak için süper kullanıcı izni istensin mi? Ayarlar veya dosyalar değiştirilmez.")).setNegativeButton(android.R.string.cancel,null).setPositiveButton(android.R.string.ok,(d,w)->runRoot()).show());
    }
    private void runRoot(){
        if(rootAccess.isBusy())return;
        if(rootAccess.start(new RootDiagnostics.Callback(){public void onFinished(){runOnUiThread(()->{if(!isFinishing()&&!isDestroyed()&&selected==9)select(9);});}}))select(9);
    }
    @Override protected void onDestroy(){rootAccess.lock();super.onDestroy();}
    private void addTests(){
        action("CPU benchmark",()->{new AlertDialog.Builder(this).setTitle(t("CPU benchmark")).setMessage(t("Short single-thread integer test. Results are device-local and not a standardized score.")).setNegativeButton(android.R.string.cancel,null).setPositiveButton(android.R.string.ok,(d,w)->{new Thread(()->{String result=HardwareExtras.benchmark();runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())new AlertDialog.Builder(this).setTitle(t("CPU benchmark")).setMessage(result).setPositiveButton(android.R.string.ok,null).show();});}).start();}).show();});
        action("Display test",()->{android.app.Dialog d=new android.app.Dialog(this,android.R.style.Theme_Black_NoTitleBar_Fullscreen);View v=new View(this);int[] colors={Color.RED,Color.GREEN,Color.BLUE,Color.WHITE,Color.BLACK};int[] i={0};v.setBackgroundColor(colors[0]);v.setContentDescription(t("Tap to change color; last tap closes"));v.setOnClickListener(w->{if(++i[0]>=colors.length)d.dismiss();else v.setBackgroundColor(colors[i[0]]);});d.setContentView(v);d.show();});
        action("Touch test",()->{android.app.Dialog d=new android.app.Dialog(this,android.R.style.Theme_Black_NoTitleBar_Fullscreen);HardwareExtras.Touch v=new HardwareExtras.Touch(this);d.setContentView(v);d.show();});
    }
    private void stressMenu(){
        boolean trk=tr;
        new AlertDialog.Builder(this).setTitle(bi("Stress tests","Stres testleri"))
            .setItems(new String[]{bi("CPU stress ("+StressTest.SECONDS+" s)","CPU stresi ("+StressTest.SECONDS+" sn)"),bi("GPU stress ("+StressTest.SECONDS+" s)","GPU stresi ("+StressTest.SECONDS+" sn)")},(d,w)->{
                android.widget.Toast.makeText(this,bi("Running. Keep the screen on; leaving stops the test.","Çalışıyor. Ekranı açık tutun; uygulamadan çıkmak testi durdurur."),android.widget.Toast.LENGTH_LONG).show();
                StressTest.Done done=text->runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())new AlertDialog.Builder(this).setTitle(w==0?bi("CPU stress","CPU stresi"):bi("GPU stress","GPU stresi")).setMessage(text).setPositiveButton(android.R.string.ok,null).show();});
                if(w==0)StressTest.cpu(getApplicationContext(),trk,done);else StressTest.gpu(getApplicationContext(),trk,done);
            }).setNegativeButton(android.R.string.cancel,null).show();
    }
    private void showMenu(View anchor){PopupMenu p=new PopupMenu(this,anchor);p.getMenu().add(0,1,0,t("Refresh"));p.getMenu().add(0,2,1,t("AMOLED theme"));p.getMenu().add(0,3,2,t("Language: Turkish / English"));p.getMenu().add(0,4,3,t("Share report"));p.getMenu().add(0,5,4,t("About"));p.getMenu().add(0,6,5,tr?"Özelleştir":"Customize");p.getMenu().add(0,7,6,"Root");p.getMenu().add(0,8,7,bi("Stress tests","Stres testleri"));p.setOnMenuItemClickListener(i->{switch(i.getItemId()){case 7:if((visibleMask&512)==0){prefs.edit().putInt("tabs",visibleMask|512).apply();recreate();}else select(9);break;case 6:customize();break;case 8:stressMenu();break;case 1:gpu=readGpu();select(selected);break;case 2:getPreferences(android.content.Context.MODE_PRIVATE).edit().putBoolean("dark",!dark).apply();recreate();break;case 3:getPreferences(android.content.Context.MODE_PRIVATE).edit().putBoolean("turkish",!tr).apply();recreate();break;case 4:new AlertDialog.Builder(this).setTitle(t("Share report")).setMessage(t("Share the currently visible hardware information with an app you choose?")).setNegativeButton(android.R.string.cancel,null).setPositiveButton(android.R.string.ok,(d,w)->{StringBuilder out=new StringBuilder("OpenDevice 0.1.0-alpha\n");for(Map.Entry<String,String> e:data().entrySet())if(rowVisible(e.getKey(),e.getValue()))out.append(e.getKey()).append(": ").append(e.getValue()).append('\n');Intent send=new Intent(Intent.ACTION_SEND);send.setType("text/plain");send.putExtra(Intent.EXTRA_TEXT,out.toString());startActivity(Intent.createChooser(send,t("Share report")));}).show();break;default:new AlertDialog.Builder(this).setTitle("OpenDevice 0.1.0-alpha").setMessage(t("Open-source Android hardware information. No internet permission or telemetry. Unavailable means the platform did not expose a value.")).setPositiveButton(android.R.string.ok,null).show();}return true;});p.show();}

    private static int contrast(int c){return Color.red(c)*299+Color.green(c)*587+Color.blue(c)*114>160000?Color.BLACK:Color.WHITE;}
    private static int blend(int a,int b,float f){return Color.rgb(Math.round(Color.red(a)*(1-f)+Color.red(b)*f),Math.round(Color.green(a)*(1-f)+Color.green(b)*f),Math.round(Color.blue(a)*(1-f)+Color.blue(b)*f));}
    private boolean rowVisible(String k,String v){return !hiddenRows.contains(selected+":"+k)&&(!hideUnknown||!NA.equals(v));}
    private String bi(String en,String tur){return tr?tur:en;}
    private interface Choice {void accept(int i);}
    private void choose(String title,String[] options,int current,Choice save){new AlertDialog.Builder(this).setTitle(title).setSingleChoiceItems(options,current,(d,n)->{save.accept(n);d.dismiss();recreate();}).setNegativeButton(android.R.string.cancel,null).show();}
    private void customize(){
        String[] items={bi("Theme","Tema"),bi("Accent color","Vurgu rengi"),bi("Text size","Yazı boyutu"),bi("Refresh interval","Yenileme aralığı"),bi("Display options","Görünüm seçenekleri"),bi("Visible tabs","Görünür sekmeler"),bi("Start tab","Başlangıç sekmesi"),bi("Rows in current tab","Bu sekmedeki satırlar"),bi("Language","Dil"),bi("Reset customization","Özelleştirmeyi sıfırla"),bi("Material Icons","Material ikonları"),bi("Custom app icon","Özel uygulama ikonu")};
        new AlertDialog.Builder(this).setTitle(bi("Customize","Özelleştir")).setItems(items,(d,n)->{
            switch(n){
            case 0:choose(items[n],new String[]{bi("Light","Açık"),"AMOLED"},dark?1:0,i->prefs.edit().putBoolean("dark",i==1).apply());break;
            case 1:colorDialog();break;
            case 2:int[] sizes={85,100,115,130,150};choose(items[n],new String[]{"85%","100%","115%","130%","150%"},-1,i->prefs.edit().putInt("textPercent",sizes[i]).apply());break;
            case 3:int[] intervals={500,1000,2000,5000,10000};choose(items[n],new String[]{"0.5 s","1 s","2 s","5 s","10 s"},-1,i->prefs.edit().putInt("interval",intervals[i]).apply());break;
            case 4:displayOptions();break;
            case 5:tabsDialog();break;
            case 6:java.util.ArrayList<String> names=new java.util.ArrayList<>();java.util.ArrayList<Integer> ids=new java.util.ArrayList<>();for(int j=0;j<TABS.length;j++)if((visibleMask&(1<<j))!=0){names.add(t(TABS[j]));ids.add(j);}choose(items[n],names.toArray(new String[0]),ids.indexOf(startTab),i->prefs.edit().putInt("startTab",ids.get(i)).apply());break;
            case 7:rowsDialog();break;
            case 8:choose(items[n],new String[]{"English","Türkçe"},tr?1:0,i->prefs.edit().putBoolean("turkish",i==1).apply());break;
            case 10:choose(items[n],new String[]{bi("Enabled","Açık"),bi("Disabled","Kapalı")},icons?0:1,i->prefs.edit().putBoolean("materialIcons",i==0).apply());break;
            case 11:iconDialog();break;
            case 9:new AlertDialog.Builder(this).setMessage(bi("Restore default settings?","Varsayılan ayarlar geri yüklensin mi?")).setNegativeButton(android.R.string.cancel,null).setPositiveButton(android.R.string.ok,(a,b)->{prefs.edit().clear().apply();CustomIcon.reset(this);recreate();}).show();break;
            }
        }).setNegativeButton(android.R.string.cancel,null).show();
    }
    private void colorDialog(){android.widget.EditText input=new android.widget.EditText(this);input.setSingleLine(true);input.setText(String.format(Locale.US,"#%06X",toolbarColor&0xffffff));input.setHint("#6200EE");AlertDialog d=new AlertDialog.Builder(this).setTitle(bi("Custom HEX color","Özel HEX rengi")).setView(input).setNeutralButton(bi("Default","Varsayılan"),(a,b)->{prefs.edit().putInt("color",PURPLE).apply();recreate();}).setNegativeButton(android.R.string.cancel,null).setPositiveButton(android.R.string.ok,null).create();d.setOnShowListener(a->d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{String h=input.getText().toString().trim();if(!h.matches("#[0-9a-fA-F]{6}")){input.setError("#RRGGBB");return;}prefs.edit().putInt("color",Color.parseColor(h)).apply();d.dismiss();recreate();}));d.show();}
    private void displayOptions(){String[] names={bi("Compact rows","Kompakt satırlar"),bi("Show charts","Grafikleri göster"),bi("Hide unavailable rows","Kullanılamayan satırları gizle"),bi("Automatic refresh","Otomatik yenileme"),bi("Row dividers","Satır ayırıcıları")};boolean[] checked={compact,showGraphs,hideUnknown,autoRefresh,showLines};new AlertDialog.Builder(this).setTitle(bi("Display options","Görünüm seçenekleri")).setMultiChoiceItems(names,checked,(d,i,on)->checked[i]=on).setNegativeButton(android.R.string.cancel,null).setPositiveButton(android.R.string.ok,(d,i)->{prefs.edit().putBoolean("compact",checked[0]).putBoolean("graphs",checked[1]).putBoolean("hideUnknown",checked[2]).putBoolean("auto",checked[3]).putBoolean("lines",checked[4]).apply();recreate();}).show();}
    private void tabsDialog(){String[] names=new String[TABS.length];boolean[] checked=new boolean[TABS.length];for(int i=0;i<TABS.length;i++){names[i]=t(TABS[i]);checked[i]=(visibleMask&(1<<i))!=0;}new AlertDialog.Builder(this).setTitle(bi("Visible tabs","Görünür sekmeler")).setMultiChoiceItems(names,checked,(d,i,on)->checked[i]=on).setNegativeButton(android.R.string.cancel,null).setPositiveButton(android.R.string.ok,(d,i)->{int mask=0;for(int j=0;j<checked.length;j++)if(checked[j])mask|=1<<j;if(mask==0){android.widget.Toast.makeText(this,bi("Keep at least one tab","En az bir sekme açık kalmalı"),android.widget.Toast.LENGTH_SHORT).show();return;}prefs.edit().putInt("tabs",mask).apply();recreate();}).show();}
    private void rowsDialog(){String[] keys=data().keySet().toArray(new String[0]),names=new String[keys.length];boolean[] checked=new boolean[keys.length];for(int i=0;i<keys.length;i++){names[i]=t(keys[i]);checked[i]=!hiddenRows.contains(selected+":"+keys[i]);}new AlertDialog.Builder(this).setTitle(bi("Visible rows","Görünür satırlar")).setMultiChoiceItems(names,checked,(d,i,on)->checked[i]=on).setNegativeButton(android.R.string.cancel,null).setPositiveButton(android.R.string.ok,(d,i)->{for(int j=0;j<keys.length;j++){String key=selected+":"+keys[j];if(checked[j])hiddenRows.remove(key);else hiddenRows.add(key);}prefs.edit().putStringSet("hiddenRows",new java.util.HashSet<>(hiddenRows)).apply();recreate();}).show();}


    private void iconDialog(){
        String[] choices={bi("Choose image","Görsel seç"),bi("Restore default icon","Varsayılan ikon"),bi("Create custom home-screen shortcut","Özel ana ekran kısayolu oluştur")};
        new AlertDialog.Builder(this).setTitle(bi("Custom app icon","Özel uygulama ikonu")).setItems(choices,(d,n)->{if(n==0){try{CustomIcon.choose(this);}catch(Exception ex){android.widget.Toast.makeText(this,bi("No image picker available","Görsel seçici yok"),android.widget.Toast.LENGTH_SHORT).show();}}else if(n==1){CustomIcon.reset(this);CustomIcon.show(this,logo);}else if(Build.VERSION.SDK_INT>=26){pinIcon();}else android.widget.Toast.makeText(this,bi("Custom shortcut requires Android 8+","Özel kısayol Android 8+ gerektirir"),android.widget.Toast.LENGTH_SHORT).show();}).show();
    }
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==CustomIcon.PICK&&result==RESULT_OK&&data!=null){boolean ok=CustomIcon.save(this,data.getData());if(ok)CustomIcon.show(this,logo);else android.widget.Toast.makeText(this,bi("Image could not be imported","Görsel aktarılamadı"),android.widget.Toast.LENGTH_SHORT).show();}}
    @android.annotation.TargetApi(26)
    private void pinIcon(){try{android.content.pm.ShortcutManager sm=getSystemService(android.content.pm.ShortcutManager.class);if(sm==null||!sm.isRequestPinShortcutSupported()){android.widget.Toast.makeText(this,bi("Launcher does not support pinned shortcuts","Başlatıcı sabit kısayolları desteklemiyor"),android.widget.Toast.LENGTH_SHORT).show();return;}android.graphics.Bitmap bmp=CustomIcon.load(this);android.graphics.drawable.Icon icon=bmp==null?android.graphics.drawable.Icon.createWithResource(this,R.mipmap.ic_launcher):android.graphics.drawable.Icon.createWithBitmap(bmp);Intent launch=new Intent(this,MainActivity.class).setAction(Intent.ACTION_VIEW);android.content.pm.ShortcutInfo info=new android.content.pm.ShortcutInfo.Builder(this,"custom-opendevice").setShortLabel("OpenDevice").setIcon(icon).setIntent(launch).build();if(!sm.requestPinShortcut(info,null))android.widget.Toast.makeText(this,bi("Shortcut request declined","Kısayol isteği reddedildi"),android.widget.Toast.LENGTH_SHORT).show();}catch(Exception ex){android.widget.Toast.makeText(this,bi("Shortcut unavailable","Kısayol kullanılamıyor"),android.widget.Toast.LENGTH_SHORT).show();}}

    private static String clean(String s){return s==null||s.trim().isEmpty()||"unknown".equalsIgnoreCase(s)?NA:s.trim();}
    private static String read(String path){try(BufferedReader r=new BufferedReader(new FileReader(path))){return clean(r.readLine());}catch(Exception e){return NA;}}
    private static String mhz(String path){try{return String.format(Locale.US,"%.0f MHz",Long.parseLong(read(path))/1000.0);}catch(Exception e){return NA;}}
    private static String mib(long bytes){return bytes<0?NA:String.format(Locale.US,"%,d MiB",bytes/1048576);}
    private static int coreCount(){File[] files=new File("/sys/devices/system/cpu").listFiles(f->f.getName().matches("cpu[0-9]+"));return files!=null&&files.length>0?files.length:Runtime.getRuntime().availableProcessors();}
    private static String socName(){String[] soc=HardwareExtras.soc();if(soc!=null)return soc[0];if(Build.VERSION.SDK_INT>=31&&!NA.equals(clean(Build.SOC_MODEL)))return clean(Build.SOC_MANUFACTURER)+" "+clean(Build.SOC_MODEL);return clean(Build.HARDWARE);}
    private LinkedHashMap<String,String> data(){
        LinkedHashMap<String,String> m=new LinkedHashMap<>();
        switch(selected){
            case 0:
                m.put("SoC",socName());String[] info=HardwareExtras.soc();m.put("CPU microarchitecture",org.basicos.opendevice.hardware.CpuDetails.architecture());m.put("Process",info==null?NA:info[2]);m.put("CPU utilization",HardwareExtras.percent(extras.sampleCpu()));m.put("OpenDevice CPU utilization",HardwareExtras.percent(extras.sampleAppCpu()));m.put("CPU load (1-min average)",org.basicos.opendevice.hardware.CpuDetails.loadAverage());m.put("GPU utilization",HardwareExtras.percent(extras.sampleGpu()));m.put("GPU clock",PublicHardware.gpuClock());PublicHardware.gpuExtras(m);m.put("Governor",read("/sys/devices/system/cpu/cpu0/cpufreq/scaling_governor"));m.put("CPU cores",String.valueOf(coreCount()));m.put("ABI",android.text.TextUtils.join(", ",Build.SUPPORTED_ABIS));m.put("Hardware",clean(Build.HARDWARE));
                org.basicos.opendevice.hardware.CpuDetails.frequencies(m);org.basicos.opendevice.hardware.CpuDetails.ratedSpecs(m);
                m.put("GPU vendor",gpu[0]);m.put("GPU renderer",gpu[1]);m.put("OpenGL ES",gpu[2]);break;
            case 1:
                DisplayMetrics d=getResources().getDisplayMetrics();ActivityManager am=(ActivityManager)getSystemService(ACTIVITY_SERVICE);ActivityManager.MemoryInfo mem=new ActivityManager.MemoryInfo();am.getMemoryInfo(mem);
                m.put("Manufacturer",clean(Build.MANUFACTURER));m.put("Brand",clean(Build.BRAND));m.put("Model",clean(Build.MODEL));m.put("Device",clean(Build.DEVICE));m.put("Board",clean(Build.BOARD));m.put("Display (app area)",d.widthPixels+" × "+d.heightPixels);m.put("Density",d.densityDpi+" dpi");m.put("Refresh rate",String.format(Locale.US,"%.1f Hz",getWindowManager().getDefaultDisplay().getRefreshRate()));m.put("Total RAM",mib(mem.totalMem));m.put("Available RAM",mib(mem.availMem));PublicHardware.memoryExtras(m);break;
            case 2:
                m.put("Android version",clean(Build.VERSION.RELEASE));m.put("API level",String.valueOf(Build.VERSION.SDK_INT));m.put("Security patch",clean(Build.VERSION.SECURITY_PATCH));m.put("Build ID",clean(Build.ID));m.put("Kernel",clean(System.getProperty("os.version")));m.put("Architecture",clean(System.getProperty("os.arch")));m.put("Build type",clean(Build.TYPE));m.put("SELinux mode",PublicHardware.selinux());platform.append(PlatformDetails.SYSTEM,m);m.put("Uptime",android.os.SystemClock.elapsedRealtime()/60000+" min");break;
            case 3:
                Intent b=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));BatteryManager bm=(BatteryManager)getSystemService(BATTERY_SERVICE);
                if(b!=null){int level=b.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),scale=b.getIntExtra(BatteryManager.EXTRA_SCALE,-1);extras.batteryLevel=level>=0&&scale>0?100f*level/scale:Float.NaN;m.put("Level",level>=0&&scale>0?Math.round(100f*level/scale)+"%":NA);int status=b.getIntExtra(BatteryManager.EXTRA_STATUS,-1);m.put("Status",status==2?"Charging":status==3?"Discharging":status==4?"Not charging":status==5?"Full":NA);int health=b.getIntExtra(BatteryManager.EXTRA_HEALTH,-1);m.put("Health",health==2?"Good":health==3?"Overheat":health==4?"Dead":health==5?"Over voltage":health==7?"Cold":NA);int temp=b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,Integer.MIN_VALUE),voltage=b.getIntExtra(BatteryManager.EXTRA_VOLTAGE,-1);extras.batteryTemp=temp==Integer.MIN_VALUE?Float.NaN:temp/10f;m.put("Temperature",temp==Integer.MIN_VALUE?NA:String.format(Locale.US,"%.1f °C",temp/10f));m.put("Voltage",voltage>0?voltage+" mV":NA);m.put("Technology",clean(b.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY)));}
                else m.put("Battery",NA);
                m.put("Design capacity",PublicHardware.designCapacity());
                if(bm!=null){long cur=bm.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW), charge=bm.getLongProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER);m.put("Current",cur==Long.MIN_VALUE?NA:String.format(Locale.US,"%.1f mA",cur/1000.0));m.put("Remaining charge",charge<0?NA:String.format(Locale.US,"%.1f mAh",charge/1000.0));}break;
            case 4:
                SensorManager sm=(SensorManager)getSystemService(SENSOR_SERVICE);if(sm!=null){int idx=1;for(Sensor s:sm.getSensorList(Sensor.TYPE_ALL))m.put("Sensor "+idx++,s.getName()+"\n"+s.getVendor());if(m.isEmpty())m.put("Sensors",NA);for(Map.Entry<Integer,Sensor> e:activeSensors.entrySet())m.put(e.getValue().getName()+" (live)",readings.containsKey(e.getKey())?readings.get(e.getKey()):NA);}break;
            case 5:
                try{StatFs fs=new StatFs(Environment.getDataDirectory().getPath());m.put("Data volume total",mib(fs.getTotalBytes()));m.put("Data volume free",mib(fs.getAvailableBytes()));}catch(Exception e){m.put("Data volume",NA);}break;
            case 6:
                if(Build.VERSION.SDK_INT>=29){android.os.PowerManager pm=(android.os.PowerManager)getSystemService(POWER_SERVICE);int status=pm.getCurrentThermalStatus();String[] names={"None","Light","Moderate","Severe","Critical","Emergency","Shutdown"};m.put("Thermal status",status>=0&&status<names.length?names[status]:NA);}else m.put("Thermal status",NA);
                PublicHardware.thermalExtras(m);break;
            case 7:
                m.put("GPU vendor",gpu[0]);m.put("GPU renderer",gpu[1]);m.put("OpenGL ES",gpu[2]);m.put("Declared OpenGL ES",((ActivityManager)getSystemService(ACTIVITY_SERVICE)).getDeviceConfigurationInfo().getGlEsVersion());HardwareExtras.graphics(this,m);break;
            case 8: m.put("Tests","Manual diagnostics");break;
            case 9:m.putAll(rootAccess.snapshot());break;
            case 10:platform.append(PlatformDetails.CAMERA,m);break;
            case 11:platform.append(PlatformDetails.CONNECTIVITY,m);break;
            case 12:platform.append(PlatformDetails.DISPLAY,m);break;
        }
        return m;
    }
    private static String[] readGpu(){
        EGL10 egl=(EGL10)EGLContext.getEGL(); EGLDisplay display=EGL10.EGL_NO_DISPLAY;EGLContext context=EGL10.EGL_NO_CONTEXT;EGLSurface surface=EGL10.EGL_NO_SURFACE;
        try{display=egl.eglGetDisplay(EGL10.EGL_DEFAULT_DISPLAY);if(!egl.eglInitialize(display,new int[2]))return new String[]{NA,NA,NA};
            EGLConfig[] configs=new EGLConfig[1];int[] count=new int[1];int[] attr={EGL10.EGL_SURFACE_TYPE,EGL10.EGL_PBUFFER_BIT,0x3040,4,EGL10.EGL_NONE};
            if(!egl.eglChooseConfig(display,attr,configs,1,count)||count[0]==0)return new String[]{NA,NA,NA};
            context=egl.eglCreateContext(display,configs[0],EGL10.EGL_NO_CONTEXT,new int[]{0x3098,2,EGL10.EGL_NONE});surface=egl.eglCreatePbufferSurface(display,configs[0],new int[]{EGL10.EGL_WIDTH,1,EGL10.EGL_HEIGHT,1,EGL10.EGL_NONE});
            if(!egl.eglMakeCurrent(display,surface,surface,context))return new String[]{NA,NA,NA};
            return new String[]{clean(android.opengl.GLES20.glGetString(GL10.GL_VENDOR)),clean(android.opengl.GLES20.glGetString(GL10.GL_RENDERER)),clean(android.opengl.GLES20.glGetString(GL10.GL_VERSION))};
        }catch(Exception e){return new String[]{NA,NA,NA};}finally{if(display!=EGL10.EGL_NO_DISPLAY){egl.eglMakeCurrent(display,EGL10.EGL_NO_SURFACE,EGL10.EGL_NO_SURFACE,EGL10.EGL_NO_CONTEXT);if(surface!=EGL10.EGL_NO_SURFACE)egl.eglDestroySurface(display,surface);if(context!=EGL10.EGL_NO_CONTEXT)egl.eglDestroyContext(display,context);egl.eglTerminate(display);}}
    }
}
