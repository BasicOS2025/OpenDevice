package org.basicos.opendevice;
import android.content.Context;
import org.basicos.opendevice.hardware.PublicHardware;
import android.content.pm.FeatureInfo;
import android.graphics.*;
import android.os.Build;
import android.view.View;
import android.view.MotionEvent;
import java.io.*;
import java.util.*;

final class HardwareExtras {
    private static final String NA="Unavailable";
    private long previousTotal=-1, previousIdle=-1;
    float cpuLoad=Float.NaN,gpuLoad=Float.NaN,batteryLevel=Float.NaN,batteryTemp=Float.NaN;
    private static String read(String p){try(BufferedReader r=new BufferedReader(new FileReader(p))){String s=r.readLine();return s==null?"":s.trim();}catch(Exception e){return "";}}
    static String[] soc(){
        // Exact platform identifiers only: never infer a specific chip from GPU or vendor alone.
        String[] ids={Build.HARDWARE,Build.BOARD,Build.VERSION.SDK_INT>=31?Build.SOC_MODEL:""};
        for(String id:ids){String k=id.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]","");
            switch(k){
                case "sdm439":case "snapdragon439":return new String[]{"Qualcomm Snapdragon 439","8 × Cortex-A53","12 nm"};
                case "sdm845":case "snapdragon845":return new String[]{"Qualcomm Snapdragon 845","Kryo 385","10 nm"};
                case "gs101":case "s5p9845":return new String[]{"Google Tensor","Cortex-X1 / A76 / A55","5 nm"};
                case "exynos9810":case "s5e9810":return new String[]{"Samsung Exynos 9810","Exynos M3 / Cortex-A55","10 nm"};
                case "kirin970":case "hi3670":return new String[]{"HiSilicon Kirin 970","Cortex-A73 / A53","10 nm"};
                case "mt6769z":return new String[]{"MediaTek Helio G85","Cortex-A75 / A55","12 nm"};
                case "mt6769":return new String[]{"MediaTek MT6769 family",NA,NA};
            }
        }return null;
    }
    float sampleCpu(){cpuLoad=Float.NaN;try{String[] v=read("/proc/stat").split("\\s+");if(v.length<5||!v[0].equals("cpu"))return cpuLoad;long total=0;for(int i=1;i<Math.min(v.length,9);i++)total+=Long.parseLong(v[i]);long idle=Long.parseLong(v[4])+(v.length>5?Long.parseLong(v[5]):0);if(previousTotal>=0&&total>previousTotal&&idle>=previousIdle){float load=100f*(1f-(float)(idle-previousIdle)/(total-previousTotal));if(load>=0&&load<=100)cpuLoad=load;}previousTotal=total;previousIdle=idle;}catch(Exception ignored){}return cpuLoad;}
    float sampleGpu(){return gpuLoad=PublicHardware.gpuLoad();}
    static String percent(float f){return Float.isNaN(f)?NA:String.format(Locale.US,"%.1f%%",f);}
    static void graphics(Context c,Map<String,String> m){String version=NA,level=NA;for(FeatureInfo f:c.getPackageManager().getSystemAvailableFeatures()){if("android.hardware.vulkan.version".equals(f.name)&&Build.VERSION.SDK_INT>=24)version=(f.version>>>22)+"."+((f.version>>>12)&1023)+"."+(f.version&4095);if("android.hardware.vulkan.level".equals(f.name)&&Build.VERSION.SDK_INT>=24)level=String.valueOf(f.version);}m.put("Declared Vulkan version",version);m.put("Vulkan hardware level",level);}
    private static volatile long sink;
    static String benchmark(){long x=1;for(int j=0;j<100000;j++)x=(x^j)*1664525+1013904223;long begin=System.nanoTime();for(int j=0;j<10000000;j++)x=(x^j)*1664525+1013904223;sink=x;double sec=Math.max(1,System.nanoTime()-begin)/1e9;return String.format(Locale.US,"10,000,000 iterations\n%.2f million iterations/s\n%.3f s",10/sec,sec);}
    static final class Graph extends View{final float[] a=new float[60];int head=0,count=0;final int color,line,fg;final float max;final Paint p=new Paint(3);Graph(Context c,int color,int line,int fg,float max){super(c);this.color=color;this.line=line;this.fg=fg;this.max=max;setContentDescription("Last 60 samples");}void add(float f){a[head]=f;head=(head+1)%a.length;count=Math.min(count+1,a.length);invalidate();}protected void onDraw(Canvas c){float pad=16*getResources().getDisplayMetrics().density,w=getWidth()-2*pad,h=getHeight()-2*pad;p.setColor(line);p.setStrokeWidth(1);for(int i=0;i<=4;i++)c.drawLine(pad,pad+h*i/4,pad+w,pad+h*i/4,p);p.setColor(color);p.setStrokeWidth(3);boolean prev=false;float px=0,py=0;for(int i=0;i<count;i++){float f=a[(head-count+i+a.length)%a.length],x=pad+w*i/(a.length-1);if(Float.isNaN(f)){prev=false;continue;}float y=pad+h*(1-Math.max(0,Math.min(max,f))/max);if(prev)c.drawLine(px,py,x,y,p);else c.drawCircle(x,y,2,p);px=x;py=y;prev=true;}if(count==0||Float.isNaN(a[(head-1+a.length)%a.length])){p.setColor(fg);p.setTextSize(13*getResources().getDisplayMetrics().scaledDensity);c.drawText(NA,pad,pad+20,p);}}}
    static final class Touch extends View{final Paint p=new Paint(3);float[] x=new float[0],y=new float[0];Touch(Context c){super(c);setBackgroundColor(Color.BLACK);setContentDescription("Touch test. Back to exit.");}public boolean onTouchEvent(MotionEvent e){int n=e.getPointerCount();if(e.getActionMasked()==MotionEvent.ACTION_UP||e.getActionMasked()==MotionEvent.ACTION_CANCEL)n=0;x=new float[n];y=new float[n];for(int i=0;i<n;i++){x[i]=e.getX(i);y[i]=e.getY(i);}invalidate();return true;}protected void onDraw(Canvas c){p.setColor(Color.WHITE);p.setTextSize(24*getResources().getDisplayMetrics().scaledDensity);c.drawText("Touch: "+x.length+" • Back to exit",20,55,p);p.setColor(0xffbb86fc);for(int i=0;i<x.length;i++)c.drawCircle(x[i],y[i],40,p);}}
    private static final Map<String,String> translations=new HashMap<>();
    static {String[][] pairs={{"SOC","İŞLEMCİ"},{"DEVICE","CİHAZ"},{"SYSTEM","SİSTEM"},{"BATTERY","PİL"},{"SENSORS","SENSÖRLER"},{"STORAGE","DEPOLAMA"},{"THERMAL","SICAKLIK"},{"GRAPHICS","GRAFİK"},{"CAMERA","KAMERA"},{"CONNECTIVITY","BAĞLANTI"},{"DISPLAY","EKRAN"},{"TESTS","TESTLER"},{"Unavailable","Kullanılamıyor"},{"CPU cores","CPU çekirdekleri"},{"CPU microarchitecture","CPU mikromimarisi"},{"Process","Üretim süreci"},{"CPU utilization","CPU kullanımı"},{"GPU utilization","GPU kullanımı"},{"GPU clock","GPU frekansı"},{"Design capacity","Tasarım kapasitesi"},{"SELinux mode","SELinux modu"},{"Enforcing","Zorlayıcı"},{"Permissive","İzin verici"},{"Disabled","Devre dışı"},{"Governor","Frekans yöneticisi"},{"Hardware","Donanım"},{"GPU vendor","GPU üreticisi"},{"GPU renderer","GPU modeli"},{"Manufacturer","Üretici"},{"Brand","Marka"},{"Model","Model"},{"Device","Cihaz"},{"Board","Anakart"},{"Display (app area)","Ekran (uygulama alanı)"},{"Density","Yoğunluk"},{"Refresh rate","Yenileme hızı"},{"Total RAM","Toplam RAM"},{"Available RAM","Boş RAM"},{"Android version","Android sürümü"},{"API level","API seviyesi"},{"Security patch","Güvenlik yaması"},{"Build ID","Derleme kimliği"},{"Kernel","Çekirdek"},{"Architecture","Mimari"},{"Build type","Derleme türü"},{"Uptime","Çalışma süresi"},{"Level","Seviye"},{"Status","Durum"},{"Health","Sağlık"},{"Temperature","Sıcaklık"},{"Voltage","Voltaj"},{"Technology","Teknoloji"},{"Current","Akım"},{"Remaining charge","Kalan şarj"},{"Battery level","Pil seviyesi"},{"Battery temperature (°C)","Pil sıcaklığı (°C)"},{"Charging","Şarj oluyor"},{"Discharging","Şarj azalıyor"},{"Not charging","Şarj olmuyor"},{"Full","Dolu"},{"Good","İyi"},{"Data volume total","Veri bölümü toplam"},{"Data volume free","Veri bölümü boş"},{"Thermal status","Termal durum"},{"CPU temperature","CPU sıcaklığı"},{"Not exposed by public Android API","Android API üzerinden erişilemiyor"},{"Declared OpenGL ES","Bildirilen OpenGL ES"},{"Declared Vulkan version","Bildirilen Vulkan sürümü"},{"Vulkan hardware level","Vulkan donanım seviyesi"},{"Tests","Testler"},{"Manual diagnostics","Elle tanılama"},{"CPU benchmark","CPU performans testi"},{"Display test","Ekran testi"},{"Touch test","Dokunmatik testi"},{"Refresh","Yenile"},{"AMOLED theme","AMOLED tema"},{"Language: Turkish / English","Dil: Türkçe / İngilizce"},{"Share report","Raporu paylaş"},{"About","Hakkında"},{"Short single-thread integer test. Results are device-local and not a standardized score.","Kısa tek çekirdekli tamsayı testi. Sonuç standart bir puan değildir."},{"Share the currently visible hardware information with an app you choose?","Görünen donanım bilgileri seçtiğiniz uygulama ile paylaşılsın mı?"},{"Open-source Android hardware information. No internet permission or telemetry. Unavailable means the platform did not expose a value.","Açık kaynak Android donanım bilgileri. İnternet izni veya telemetri yoktur. Kullanılamayan değerler sistem tarafından sunulmamıştır."}};for(String[] pair:pairs)translations.put(pair[0],pair[1]);}
    static String tr(String s){String r=translations.get(s);return r==null?s:r;}
}
