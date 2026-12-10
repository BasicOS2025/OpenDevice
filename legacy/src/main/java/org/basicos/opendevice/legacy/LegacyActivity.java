package org.basicos.opendevice.legacy;
import org.basicos.opendevice.root.RootDiagnostics;
import org.basicos.opendevice.hardware.PublicHardware;
import org.basicos.opendevice.hardware.PlatformDetails;
import org.basicos.opendevice.ui.MaterialIcons;
import org.basicos.opendevice.ui.CustomIcon;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;

public final class LegacyActivity extends Activity {
    private final String[] tabs={"SOC","DEVICE","SYSTEM","BATTERY","SENSORS","STORAGE","ROOT","CAMERA","CONNECTIVITY","DISPLAY","THERMAL"};
    private final Handler handler=new Handler();
    private final RootDiagnostics rootAccess=new RootDiagnostics();
    private final PlatformDetails platform=new PlatformDetails();
    private ImageView logo;private boolean icons;
    private final Map<String,TextView> values=new LinkedHashMap<String,TextView>();
    private final TextView[] buttons=new TextView[tabs.length];
    private LinearLayout body;private ScrollView scroll;private int tab,accent,fg,bg,interval;private boolean dark;
    private final org.basicos.opendevice.hardware.CpuDetails.Usage cpuUsage=new org.basicos.opendevice.hardware.CpuDetails.Usage();
    private final Runnable refresh=new Runnable(){public void run(){for(Map.Entry<String,String> e:data().entrySet()){TextView t=values.get(e.getKey());if(t!=null)t.setText(e.getValue());}if(interval>0)handler.postDelayed(this,interval);}};
    protected void onCreate(Bundle state){super.onCreate(state);layout();platform.load(getApplicationContext(),new Runnable(){public void run(){runOnUiThread(new Runnable(){public void run(){if(!isFinishing()&&(tab==2||tab>=7))select(tab);}});}});}
    private void layout(){SharedPreferences p=getPreferences(android.content.Context.MODE_PRIVATE);icons=p.getBoolean("materialIcons",true);dark=p.getBoolean("dark",false);interval=p.getInt("interval",2000);accent=p.getInt("accent",0xff6200ee);fg=dark?Color.WHITE:Color.BLACK;bg=dark?Color.BLACK:Color.WHITE;
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(bg);setContentView(root);
        LinearLayout bar=new LinearLayout(this);bar.setBackgroundColor(accent);logo=new ImageView(this);CustomIcon.show(this,logo);bar.addView(logo,new LinearLayout.LayoutParams(dp(36),dp(48)));TextView header=text("OpenDevice Legacy",22,Color.WHITE);header.setPadding(dp(12),dp(12),0,dp(12));bar.addView(header,new LinearLayout.LayoutParams(0,-2,1));ImageView menu=new ImageView(this);menu.setImageDrawable(MaterialIcons.drawable(this,"MENU",Color.WHITE,24));menu.setScaleType(ImageView.ScaleType.CENTER);menu.setContentDescription("Customize");bar.addView(menu,new LinearLayout.LayoutParams(dp(48),dp(48)));menu.setOnClickListener(new View.OnClickListener(){public void onClick(View v){settings();}});root.addView(bar);
        HorizontalScrollView hsv=new HorizontalScrollView(this);LinearLayout strip=new LinearLayout(this);hsv.addView(strip);root.addView(hsv);
        for(int i=0;i<tabs.length;i++){final int n=i;TextView b=text(tabs[i],14,fg);b.setGravity(Gravity.CENTER);b.setPadding(dp(16),dp(6),dp(16),dp(6));b.setSingleLine(true);b.setMinWidth(dp(72));b.setCompoundDrawablePadding(dp(3));strip.addView(b);buttons[i]=b;if(icons)b.setCompoundDrawablesWithIntrinsicBounds(null,MaterialIcons.drawable(this,tabs[i],fg,24),null,null);b.setOnClickListener(new View.OnClickListener(){public void onClick(View v){select(n);}});}
        scroll=new ScrollView(this);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);scroll.addView(body);select(tab);}
    private void settings(){new AlertDialog.Builder(this).setTitle("Customize").setItems(new String[]{"Toggle AMOLED","Accent color","Refresh interval","Refresh now","Toggle Material Icons","Choose custom icon","Restore default icon"},new android.content.DialogInterface.OnClickListener(){public void onClick(android.content.DialogInterface d,int n){if(n==0){getPreferences(android.content.Context.MODE_PRIVATE).edit().putBoolean("dark",!dark).commit();layout();}else if(n==1){final int[] c={0xff6200ee,0xff1565c0,0xff00695c,0xffad1457};new AlertDialog.Builder(LegacyActivity.this).setItems(new String[]{"Purple","Blue","Teal","Pink"},new android.content.DialogInterface.OnClickListener(){public void onClick(android.content.DialogInterface a,int i){getPreferences(android.content.Context.MODE_PRIVATE).edit().putInt("accent",c[i]).commit();layout();}}).show();}else if(n==2){final int[] ms={0,1000,2000,5000,10000};new AlertDialog.Builder(LegacyActivity.this).setItems(new String[]{"Manual","1 s","2 s","5 s","10 s"},new android.content.DialogInterface.OnClickListener(){public void onClick(android.content.DialogInterface a,int i){getPreferences(android.content.Context.MODE_PRIVATE).edit().putInt("interval",ms[i]).commit();layout();handler.removeCallbacks(refresh);handler.post(refresh);}}).show();}else if(n==4){getPreferences(android.content.Context.MODE_PRIVATE).edit().putBoolean("materialIcons",!icons).commit();layout();}else if(n==5){try{CustomIcon.choose(LegacyActivity.this);}catch(Exception ex){Toast.makeText(LegacyActivity.this,"No image picker available",android.widget.Toast.LENGTH_SHORT).show();}}else if(n==6){CustomIcon.reset(LegacyActivity.this);CustomIcon.show(LegacyActivity.this,logo);}else select(tab);}}).show();}
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==CustomIcon.PICK&&result==RESULT_OK&&data!=null){if(CustomIcon.save(this,data.getData()))CustomIcon.show(this,logo);else Toast.makeText(this,"Image could not be imported",android.widget.Toast.LENGTH_SHORT).show();}}
    protected void onResume(){super.onResume();handler.removeCallbacks(refresh);handler.post(refresh);}
    protected void onPause(){handler.removeCallbacks(refresh);super.onPause();}
    private int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}
    private TextView text(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextColor(color);t.setTextSize(size);return t;}
    private void select(int n){tab=n;for(int i=0;i<buttons.length;i++){int color=i==n?(dark?0xffc9a7ff:accent):fg;buttons[i].setTextColor(color);if(icons)buttons[i].setCompoundDrawablesWithIntrinsicBounds(null,MaterialIcons.drawable(this,tabs[i],color,24),null,null);}body.removeAllViews();values.clear();scroll.scrollTo(0,0);if(n==0)body.addView(org.basicos.opendevice.ui.SocBrand.header(this,Build.HARDWARE,fg,20,dark?0xffbbbbbb:0xff666666));for(Map.Entry<String,String> e:data().entrySet()){LinearLayout row=new LinearLayout(this);row.setPadding(dp(12),dp(8),dp(12),dp(8));row.addView(text(e.getKey(),16,fg),new LinearLayout.LayoutParams(0,-2,45));TextView v=text(e.getValue(),16,dark?0xffc9a7ff:accent);row.addView(v,new LinearLayout.LayoutParams(0,-2,55));values.put(e.getKey(),v);body.addView(row);View line=new View(this);line.setBackgroundColor(dark?0xff303030:0xffdddddd);body.addView(line,new LinearLayout.LayoutParams(-1,dp(1)));}if(n==6)addRootControls();}
    private void addRootControls(){
        if(rootAccess.isBusy())return;
        Button request=new Button(this);request.setText(rootAccess.isGranted()?"Refresh root diagnostics":"Request root access");body.addView(request);
        request.setOnClickListener(new View.OnClickListener(){public void onClick(View v){if(rootAccess.isGranted())runRoot();else new AlertDialog.Builder(LegacyActivity.this).setTitle("Root").setMessage("Request superuser permission to read hardware diagnostics? No settings or files are modified.").setNegativeButton(android.R.string.cancel,null).setPositiveButton(android.R.string.ok,new android.content.DialogInterface.OnClickListener(){public void onClick(android.content.DialogInterface d,int n){runRoot();}}).show();}});
    }
    private void runRoot(){if(rootAccess.start(new RootDiagnostics.Callback(){public void onFinished(){runOnUiThread(new Runnable(){public void run(){if(!isFinishing()&&tab==6)select(6);}});}}))select(6);}
    @Override protected void onDestroy(){rootAccess.lock();super.onDestroy();}
    private String read(String path){try{BufferedReader r=new BufferedReader(new FileReader(path));try{String s=r.readLine();return s==null?"Unavailable":s.trim();}finally{r.close();}}catch(Exception e){return "Unavailable";}}
    private String mhz(String path){try{return Long.parseLong(read(path))/1000+" MHz";}catch(Exception e){return "Unavailable";}}
    private Map<String,String> data(){Map<String,String> m=new LinkedHashMap<String,String>();switch(tab){
        case 0:String[] soc=org.basicos.opendevice.hardware.CpuDetails.soc();m.put("SoC",soc==null?Build.HARDWARE:soc[0]);m.put("CPU microarchitecture",org.basicos.opendevice.hardware.CpuDetails.architecture());m.put("Process",soc==null?"Unavailable":soc[2]);m.put("CPU ABI",Build.CPU_ABI);m.put("CPU utilization",org.basicos.opendevice.hardware.CpuDetails.percent(cpuUsage.system()));m.put("OpenDevice CPU utilization",org.basicos.opendevice.hardware.CpuDetails.percent(cpuUsage.app()));org.basicos.opendevice.hardware.CpuDetails.frequencies(m);org.basicos.opendevice.hardware.CpuDetails.ratedSpecs(m);m.put("GPU utilization",PublicHardware.gpuLoadText());m.put("GPU clock",PublicHardware.gpuClock());PublicHardware.gpuExtras(m);break;
        case 1:m.put("Manufacturer",Build.MANUFACTURER);m.put("Model",Build.MODEL);m.put("Board",Build.BOARD);m.put("Display",getResources().getDisplayMetrics().widthPixels+" × "+getResources().getDisplayMetrics().heightPixels);m.put("RAM",read("/proc/meminfo"));PublicHardware.memoryExtras(m);break;
        case 2:m.put("Android",Build.VERSION.RELEASE);m.put("API",String.valueOf(Build.VERSION.SDK_INT));m.put("Kernel",System.getProperty("os.version"));m.put("Build",Build.ID);m.put("SELinux mode",PublicHardware.selinux());platform.append(PlatformDetails.SYSTEM,m);break;
        case 3:Intent b=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));if(b!=null){int level=b.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),scale=b.getIntExtra(BatteryManager.EXTRA_SCALE,-1);m.put("Level",level>=0&&scale>0?100*level/scale+"%":"Unavailable");int temp=b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,Integer.MIN_VALUE);m.put("Temperature",temp==Integer.MIN_VALUE?"Unavailable":temp/10.0+" °C");int volt=b.getIntExtra(BatteryManager.EXTRA_VOLTAGE,-1);m.put("Voltage",volt>0?volt+" mV":"Unavailable");}m.put("Design capacity",PublicHardware.designCapacity());break;
        case 4:SensorManager sm=(SensorManager)getSystemService(SENSOR_SERVICE);int i=1;if(sm!=null)for(Sensor sensor:sm.getSensorList(Sensor.TYPE_ALL))m.put("Sensor "+i++,sensor.getName()+" / "+sensor.getVendor());break;
        case 5:try{StatFs st=new StatFs(Environment.getDataDirectory().getPath());m.put("Total",(long)st.getBlockCount()*st.getBlockSize()/1048576+" MiB");m.put("Available",(long)st.getAvailableBlocks()*st.getBlockSize()/1048576+" MiB");}catch(Exception e){m.put("Storage","Unavailable");}break;
        case 6:m.putAll(rootAccess.snapshot());break;
        case 7:platform.append(PlatformDetails.CAMERA,m);break;
        case 8:platform.append(PlatformDetails.CONNECTIVITY,m);break;
        case 9:platform.append(PlatformDetails.DISPLAY,m);break;
        case 10:PublicHardware.thermalExtras(m);break;
    }return m;}
}
