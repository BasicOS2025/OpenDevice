package io.github.basicos2025.opendevice;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.hardware.Sensor;
import android.hardware.SensorManager;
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
    private static final int PURPLE = 0xff6200ee, INK = 0xff3700b3, LINE = 0xffdddddd;
    private static final String[] TABS = {"SOC", "DEVICE", "SYSTEM", "BATTERY", "SENSORS", "STORAGE", "THERMAL"};
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Map<String,TextView> values = new LinkedHashMap<>();
    private final TextView[] tabLabels = new TextView[TABS.length];
    private final View[] tabLines = new View[TABS.length];
    private LinearLayout root, body;
    private ScrollView scroll;
    private int selected = 0;
    private String[] gpu = {NA, NA, NA};
    private final Runnable refresh = new Runnable() {
        @Override public void run() { updateValues(); handler.postDelayed(this, 2000); }
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if (state != null) selected = Math.max(0, Math.min(TABS.length - 1, state.getInt("tab")));
        root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(Color.WHITE);
        setContentView(root);
        if (Build.VERSION.SDK_INT >= 35) root.setOnApplyWindowInsetsListener((v, insets) -> {
            android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            v.setPadding(bars.left,bars.top,bars.right,bars.bottom); return insets;
        });
        LinearLayout toolbar = new LinearLayout(this); toolbar.setGravity(Gravity.CENTER_VERTICAL); toolbar.setBackgroundColor(PURPLE);
        toolbar.setPadding(dp(12),0,dp(8),0); root.addView(toolbar, new LinearLayout.LayoutParams(-1,dp(56)));
        ImageView logo = new ImageView(this); logo.setImageResource(R.drawable.ic_device); toolbar.addView(logo,new LinearLayout.LayoutParams(dp(34),dp(34)));
        TextView title = label("OpenDevice",24,Color.WHITE); title.setTypeface(null,1); title.setPadding(dp(8),0,0,0);
        toolbar.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        TextView menu = label("⋮",28,Color.WHITE); menu.setGravity(Gravity.CENTER); menu.setContentDescription("More options");
        toolbar.addView(menu,new LinearLayout.LayoutParams(dp(48),dp(48))); menu.setOnClickListener(this::showMenu);
        HorizontalScrollView tabs = new HorizontalScrollView(this); tabs.setHorizontalScrollBarEnabled(false); tabs.setFillViewport(true);
        LinearLayout strip = new LinearLayout(this); tabs.addView(strip); root.addView(tabs,new LinearLayout.LayoutParams(-1,dp(48)));
        for(int i=0;i<TABS.length;i++) {
            final int index=i; LinearLayout item=new LinearLayout(this); item.setOrientation(LinearLayout.VERTICAL);
            TextView t=label(TABS[i],14,0xff666666); t.setGravity(Gravity.CENTER); t.setTypeface(null,1); t.setPadding(dp(16),0,dp(16),0);
            item.addView(t,new LinearLayout.LayoutParams(-1,0,1)); View indicator=new View(this); item.addView(indicator,new LinearLayout.LayoutParams(-1,dp(3)));
            strip.addView(item,new LinearLayout.LayoutParams(-2,-1)); tabLabels[i]=t; tabLines[i]=indicator;
            item.setOnClickListener(v -> select(index)); item.setFocusable(true);
        }
        line(root);
        scroll=new ScrollView(this); root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        body=new LinearLayout(this); body.setOrientation(LinearLayout.VERTICAL); scroll.addView(body);
        gpu=readGpu(); select(selected);
    }
    @Override protected void onSaveInstanceState(Bundle state){ state.putInt("tab",selected); super.onSaveInstanceState(state); }
    @Override protected void onResume(){ super.onResume(); handler.removeCallbacks(refresh); handler.post(refresh); }
    @Override protected void onPause(){ handler.removeCallbacks(refresh); super.onPause(); }
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private TextView label(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);return t;}
    private void line(LinearLayout parent){View v=new View(this);v.setBackgroundColor(LINE);parent.addView(v,new LinearLayout.LayoutParams(-1,dp(1)));}
    private void select(int n){
        selected=n; for(int i=0;i<TABS.length;i++){tabLabels[i].setTextColor(i==n?PURPLE:0xff666666);tabLines[i].setBackgroundColor(i==n?PURPLE:Color.TRANSPARENT);tabLabels[i].setSelected(i==n);}
        body.removeAllViews();values.clear();scroll.scrollTo(0,0);
        if(n==0){TextView h=label(socName(),22,INK);h.setTypeface(null,1);h.setPadding(dp(18),dp(20),dp(18),dp(20));body.addView(h);line(body);}
        for(Map.Entry<String,String> e: data().entrySet())addRow(e.getKey(),e.getValue());
    }
    private void addRow(String key,String value){
        LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);r.setPadding(dp(16),dp(9),dp(16),dp(9));r.setMinimumHeight(dp(44));
        TextView k=label(key,16,Color.BLACK);TextView v=label(value,16,INK);v.setTextIsSelectable(true);
        r.addView(k,new LinearLayout.LayoutParams(0,-2,45));r.addView(v,new LinearLayout.LayoutParams(0,-2,55));body.addView(r);line(body);values.put(key,v);
    }
    private void updateValues(){for(Map.Entry<String,String> e:data().entrySet()){TextView t=values.get(e.getKey());if(t!=null&&!e.getValue().contentEquals(t.getText()))t.setText(e.getValue());}}
    private void showMenu(View anchor){PopupMenu p=new PopupMenu(this,anchor);p.getMenu().add("Refresh");p.getMenu().add("About");p.setOnMenuItemClickListener(i->{if(i.getTitle().equals("Refresh")){gpu=readGpu();select(selected);}else new AlertDialog.Builder(this).setTitle("OpenDevice 0.1.0-alpha").setMessage("Open-source Android hardware information. No internet permission or telemetry. Unavailable means the platform did not expose a value.").setPositiveButton("OK",null).show();return true;});p.show();}
    private static String clean(String s){return s==null||s.trim().isEmpty()||"unknown".equalsIgnoreCase(s)?NA:s.trim();}
    private static String read(String path){try(BufferedReader r=new BufferedReader(new FileReader(path))){return clean(r.readLine());}catch(Exception e){return NA;}}
    private static String mhz(String path){try{return String.format(Locale.US,"%.0f MHz",Long.parseLong(read(path))/1000.0);}catch(Exception e){return NA;}}
    private static String mib(long bytes){return bytes<0?NA:String.format(Locale.US,"%,d MiB",bytes/1048576);}
    private static int coreCount(){File[] files=new File("/sys/devices/system/cpu").listFiles(f->f.getName().matches("cpu[0-9]+"));return files!=null&&files.length>0?files.length:Runtime.getRuntime().availableProcessors();}
    private static String socName(){if(Build.VERSION.SDK_INT>=31&&!NA.equals(clean(Build.SOC_MODEL)))return clean(Build.SOC_MANUFACTURER)+" "+clean(Build.SOC_MODEL);return clean(Build.HARDWARE);}
    private LinkedHashMap<String,String> data(){
        LinkedHashMap<String,String> m=new LinkedHashMap<>();
        switch(selected){
            case 0:
                m.put("SoC",socName());m.put("CPU cores",String.valueOf(coreCount()));m.put("ABI",android.text.TextUtils.join(", ",Build.SUPPORTED_ABIS));m.put("Hardware",clean(Build.HARDWARE));
                for(int i=0;i<coreCount();i++){String base="/sys/devices/system/cpu/cpu"+i+"/cpufreq/";m.put("CPU "+i,mhz(base+"scaling_cur_freq"));m.put("CPU "+i+" max",mhz(base+"cpuinfo_max_freq"));}
                m.put("GPU vendor",gpu[0]);m.put("GPU renderer",gpu[1]);m.put("OpenGL ES",gpu[2]);break;
            case 1:
                DisplayMetrics d=getResources().getDisplayMetrics();ActivityManager am=(ActivityManager)getSystemService(ACTIVITY_SERVICE);ActivityManager.MemoryInfo mem=new ActivityManager.MemoryInfo();am.getMemoryInfo(mem);
                m.put("Manufacturer",clean(Build.MANUFACTURER));m.put("Brand",clean(Build.BRAND));m.put("Model",clean(Build.MODEL));m.put("Device",clean(Build.DEVICE));m.put("Board",clean(Build.BOARD));m.put("Display (app area)",d.widthPixels+" × "+d.heightPixels);m.put("Density",d.densityDpi+" dpi");m.put("Refresh rate",String.format(Locale.US,"%.1f Hz",getWindowManager().getDefaultDisplay().getRefreshRate()));m.put("Total RAM",mib(mem.totalMem));m.put("Available RAM",mib(mem.availMem));break;
            case 2:
                m.put("Android version",clean(Build.VERSION.RELEASE));m.put("API level",String.valueOf(Build.VERSION.SDK_INT));m.put("Security patch",clean(Build.VERSION.SECURITY_PATCH));m.put("Build ID",clean(Build.ID));m.put("Kernel",clean(System.getProperty("os.version")));m.put("Architecture",clean(System.getProperty("os.arch")));m.put("Build type",clean(Build.TYPE));m.put("Uptime",android.os.SystemClock.elapsedRealtime()/60000+" min");break;
            case 3:
                Intent b=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));BatteryManager bm=(BatteryManager)getSystemService(BATTERY_SERVICE);
                if(b!=null){int level=b.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),scale=b.getIntExtra(BatteryManager.EXTRA_SCALE,-1);m.put("Level",level>=0&&scale>0?Math.round(100f*level/scale)+"%":NA);int status=b.getIntExtra(BatteryManager.EXTRA_STATUS,-1);m.put("Status",status==2?"Charging":status==3?"Discharging":status==4?"Not charging":status==5?"Full":NA);int health=b.getIntExtra(BatteryManager.EXTRA_HEALTH,-1);m.put("Health",health==2?"Good":health==3?"Overheat":health==4?"Dead":health==5?"Over voltage":health==7?"Cold":NA);int temp=b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,Integer.MIN_VALUE),voltage=b.getIntExtra(BatteryManager.EXTRA_VOLTAGE,-1);m.put("Temperature",temp==Integer.MIN_VALUE?NA:String.format(Locale.US,"%.1f °C",temp/10f));m.put("Voltage",voltage>0?voltage+" mV":NA);m.put("Technology",clean(b.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY)));}
                else m.put("Battery",NA);
                if(bm!=null){long cur=bm.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW), charge=bm.getLongProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER);m.put("Current",cur==Long.MIN_VALUE?NA:String.format(Locale.US,"%.1f mA",cur/1000.0));m.put("Remaining charge",charge<0?NA:String.format(Locale.US,"%.1f mAh",charge/1000.0));}break;
            case 4:
                SensorManager sm=(SensorManager)getSystemService(SENSOR_SERVICE);if(sm!=null){int idx=1;for(Sensor s:sm.getSensorList(Sensor.TYPE_ALL))m.put("Sensor "+idx++,s.getName()+"\n"+s.getVendor());if(m.isEmpty())m.put("Sensors",NA);}break;
            case 5:
                try{StatFs fs=new StatFs(Environment.getDataDirectory().getPath());m.put("Data volume total",mib(fs.getTotalBytes()));m.put("Data volume free",mib(fs.getAvailableBytes()));}catch(Exception e){m.put("Data volume",NA);}break;
            case 6:
                if(Build.VERSION.SDK_INT>=29){android.os.PowerManager pm=(android.os.PowerManager)getSystemService(POWER_SERVICE);int status=pm.getCurrentThermalStatus();String[] names={"None","Light","Moderate","Severe","Critical","Emergency","Shutdown"};m.put("Thermal status",status>=0&&status<names.length?names[status]:NA);}else m.put("Thermal status",NA);
                m.put("CPU temperature", "Not exposed by public Android API");break;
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
