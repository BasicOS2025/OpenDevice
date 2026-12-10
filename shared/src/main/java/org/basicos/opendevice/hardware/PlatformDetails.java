package org.basicos.opendevice.hardware;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.util.DisplayMetrics;
import android.view.Display;
import android.view.WindowManager;
import java.util.*;
import java.io.*;

public final class PlatformDetails {
    private static final String NA="Unavailable";
    public static final int SYSTEM=0,CAMERA=1,CONNECTIVITY=2,DISPLAY=3;
    private volatile Map<Integer,Map<String,String>> cache=new HashMap<Integer,Map<String,String>>();
    public void load(final Context context,final Runnable done){
        new Thread(new Runnable(){public void run(){
            Map<Integer,Map<String,String>> all=new HashMap<Integer,Map<String,String>>();
            for(int i=0;i<4;i++){Map<String,String> m=new LinkedHashMap<String,String>();try{if(i==SYSTEM)system(context,m);else if(i==CAMERA)camera(context,m);else if(i==CONNECTIVITY)connectivity(context,m);else display(context,m);}catch(Exception ex){m.put("Additional details",NA);}catch(LinkageError ex){m.put("Additional details",NA);}all.put(i,m);}
            cache=all;done.run();
        }},"OpenDevice-platform").start();
    }
    public void append(int section,Map<String,String> out){Map<String,String> m=cache.get(section);if(m==null)out.put("Additional details","Loading…");else out.putAll(m);}
    private static String yn(boolean b){return b?"Yes":"No";}
    private static String clean(String s){return s==null||s.trim().length()==0||"unknown".equals(s)?NA:s;}
    private static String feature(PackageManager p,String key){return yn(p.hasSystemFeature(key));}
    private static final String[][] PROP={{"Treble","ro.treble.enabled"},{"VNDK version","ro.vndk.version"},{"A/B updates","ro.build.ab_update"},{"Virtual A/B","ro.virtual_ab.enabled"},{"Dynamic partitions","ro.boot.dynamic_partitions"},{"Verified boot state","ro.boot.verifiedbootstate"},{"Bootloader lock (reported)","ro.boot.flash.locked"},{"AVB version","ro.boot.avb_version"},{"Vendor API level","ro.vendor.api_level"},{"Boot slot suffix","ro.boot.slot_suffix"},{"ABI list (property)","ro.product.cpu.abilist"}};
    private static Map<String,String> properties(){
        Map<String,String> values=new HashMap<String,String>();
        // Read only explicitly selected keys; no shell or superuser. One getprop process.
        Process p=null;Thread timer=null;
        try{
            p=new ProcessBuilder("/system/bin/getprop").redirectErrorStream(true).start();final Process watched=p;
            timer=new Thread(new Runnable(){public void run(){try{Thread.sleep(2000);watched.destroy();}catch(InterruptedException ignored){}}});timer.setDaemon(true);timer.start();
            BufferedReader r=new BufferedReader(new InputStreamReader(p.getInputStream()));try{String line;int n=0;while((line=r.readLine())!=null&&n++<4096){for(String[] key:PROP){String prefix="["+key[1]+"]: [";if(line.startsWith(prefix)&&line.endsWith("]"))values.put(key[1],line.substring(prefix.length(),line.length()-1));}}}finally{r.close();}
        }catch(Exception ignored){}finally{if(timer!=null)timer.interrupt();if(p!=null)p.destroy();}
        return values;
    }
    private static void system(Context c,Map<String,String> m){
        Map<String,String> p=properties();for(String[] pair:PROP){String value=clean(p.get(pair[1]));if("true".equals(value))value="Yes";else if("false".equals(value))value="No";if(pair[1].equals("ro.boot.flash.locked"))value="1".equals(value)?"Locked":"0".equals(value)?"Unlocked":value;m.put("Modding · "+pair[0],value);}
        m.put("Modding · GSI eligibility","Not determinable from Treble alone");m.put("Compatibility · Primary ABI",clean(Build.CPU_ABI));m.put("Compatibility · Secondary ABI",clean(Build.CPU_ABI2));if(Build.VERSION.SDK_INT>=21)Api21.abis(m);else{m.put("Compatibility · 64-bit ABI","Not supported by this Android version");}
        m.put("Compatibility · OpenGL ES (declared)",((android.app.ActivityManager)c.getSystemService(Context.ACTIVITY_SERVICE)).getDeviceConfigurationInfo().getGlEsVersion());
        if(Build.VERSION.SDK_INT>=24)Api24.vulkan(c,m);else m.put("Compatibility · Vulkan","Unavailable");
        if(Build.VERSION.SDK_INT>=16)Api16.codecs(m);else m.put("Codecs","Codec enumeration requires Android 4.1+");
    }
    private static void camera(Context c,Map<String,String> m){
        PackageManager p=c.getPackageManager();m.put("Rear camera (declared)",feature(p,"android.hardware.camera"));m.put("Front camera (declared)",feature(p,"android.hardware.camera.front"));m.put("Flash (declared)",feature(p,"android.hardware.camera.flash"));
        if(Build.VERSION.SDK_INT>=9)Api9.camera(m);if(Build.VERSION.SDK_INT>=21)Api21.camera(c,m);else m.put("Camera2","Unavailable");
    }
    private static void connectivity(Context c,Map<String,String> m){
        PackageManager p=c.getPackageManager();String[][] f={{"Wi-Fi","android.hardware.wifi"},{"Wi-Fi Direct","android.hardware.wifi.direct"},{"Bluetooth","android.hardware.bluetooth"},{"Bluetooth LE","android.hardware.bluetooth_le"},{"NFC","android.hardware.nfc"},{"Telephony","android.hardware.telephony"},{"GSM","android.hardware.telephony.gsm"},{"CDMA","android.hardware.telephony.cdma"},{"GPS","android.hardware.location.gps"},{"USB host","android.hardware.usb.host"},{"USB accessory","android.hardware.usb.accessory"},{"Ethernet","android.hardware.ethernet"}};
        for(String[] row:f)m.put(row[0],feature(p,row[1]));m.put("Modem firmware",Build.VERSION.SDK_INT>=14?Api14.radio():clean(Build.RADIO));m.put("Cellular 4G / 5G capability","Unavailable from public feature flags");m.put("Bluetooth version","Unavailable from public API");
        if(Build.VERSION.SDK_INT>=30)Api30.wifi(c,m);else m.put("Wi-Fi generation","Unavailable");
    }
    private static void display(Context c,Map<String,String> m){
        Display d=((WindowManager)c.getSystemService(Context.WINDOW_SERVICE)).getDefaultDisplay();DisplayMetrics dm=new DisplayMetrics();d.getMetrics(dm);m.put("App display area",dm.widthPixels+" × "+dm.heightPixels);m.put("Density",dm.densityDpi+" dpi");m.put("Refresh rate",String.format(Locale.US,"%.2f Hz",d.getRefreshRate()));
        if(Build.VERSION.SDK_INT>=17)Api17.display(d,m);if(Build.VERSION.SDK_INT>=23)Api23.display(d,m);if(Build.VERSION.SDK_INT>=24)Api24.display(d,m);if(Build.VERSION.SDK_INT>=26)Api26.display(d,m);
    }
    @android.annotation.TargetApi(9) private static class Api9{static void camera(Map<String,String> m){m.put("Camera count (legacy API)",String.valueOf(android.hardware.Camera.getNumberOfCameras()));}}
    @android.annotation.TargetApi(14) private static class Api14{static String radio(){return clean(Build.getRadioVersion());}}
    @android.annotation.TargetApi(16) private static class Api16{
        static void codecs(Map<String,String> m){
            String[] mime={"video/avc","video/hevc","video/x-vnd.on2.vp9","video/av01","video/x-vnd.on2.vp8","video/mp4v-es","audio/mp4a-latm","audio/opus","audio/flac"};
            String[] labels={"H.264 / AVC","H.265 / HEVC","VP9","AV1","VP8","MPEG-4","AAC","Opus","FLAC"};
            int count=android.media.MediaCodecList.getCodecCount();
            for(int j=0;j<mime.length;j++){StringBuilder dec=new StringBuilder(),enc=new StringBuilder();for(int i=0;i<count;i++){android.media.MediaCodecInfo info=android.media.MediaCodecList.getCodecInfoAt(i);for(String t:info.getSupportedTypes())if(mime[j].equalsIgnoreCase(t)){StringBuilder out=info.isEncoder()?enc:dec;if(out.length()>0)out.append(", ");out.append(info.getName());if(Build.VERSION.SDK_INT>=29)out.append(Api29.codecType(info));break;}}m.put("Codecs · "+labels[j]+" decoder",dec.length()==0?"Not listed":dec.toString());m.put("Codecs · "+labels[j]+" encoder",enc.length()==0?"Not listed":enc.toString());}
        }
    }
    @android.annotation.TargetApi(17) private static class Api17{static void display(Display d,Map<String,String> m){DisplayMetrics r=new DisplayMetrics();d.getRealMetrics(r);m.put("Physical display resolution",r.widthPixels+" × "+r.heightPixels);}}
    @android.annotation.TargetApi(21) private static class Api21{
        static void abis(Map<String,String> m){m.put("Compatibility · Supported ABIs",android.text.TextUtils.join(", ",Build.SUPPORTED_ABIS));m.put("Compatibility · 32-bit ABIs",Build.SUPPORTED_32_BIT_ABIS.length==0?"None":android.text.TextUtils.join(", ",Build.SUPPORTED_32_BIT_ABIS));m.put("Compatibility · 64-bit ABIs",Build.SUPPORTED_64_BIT_ABIS.length==0?"None":android.text.TextUtils.join(", ",Build.SUPPORTED_64_BIT_ABIS));}
        static void camera(Context c,Map<String,String> m){try{android.hardware.camera2.CameraManager cm=(android.hardware.camera2.CameraManager)c.getSystemService(Context.CAMERA_SERVICE);String[] ids=cm.getCameraIdList();m.put("Camera2 IDs",android.text.TextUtils.join(", ",ids));for(String id:ids){try{android.hardware.camera2.CameraCharacteristics a=cm.getCameraCharacteristics(id);String prefix="Camera "+id+" · ";Integer facing=a.get(android.hardware.camera2.CameraCharacteristics.LENS_FACING);m.put(prefix+"Facing",facing==null?NA:facing==0?"Front":facing==1?"Back":"External");android.util.Size size=a.get(android.hardware.camera2.CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE);m.put(prefix+"Pixel array",size==null?NA:size.getWidth()+" × "+size.getHeight());m.put(prefix+"Megapixels",size==null?NA:String.format(Locale.US,"%.2f MP",size.getWidth()*(double)size.getHeight()/1000000));Integer level=a.get(android.hardware.camera2.CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL);m.put(prefix+"Camera2 hardware level",level==null?NA:level==0?"Limited":level==1?"Full":level==2?"Legacy":level==3?"Level 3":level==4?"External":level.toString());int[] caps=a.get(android.hardware.camera2.CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES);boolean raw=false;if(caps!=null)for(int cap:caps)if(cap==3)raw=true;m.put(prefix+"RAW",caps==null?NA:yn(raw));int[] ois=a.get(android.hardware.camera2.CameraCharacteristics.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION);boolean on=false;if(ois!=null)for(int v:ois)if(v==1)on=true;m.put(prefix+"OIS",ois==null?NA:yn(on));}catch(Exception ex){m.put("Camera "+id,NA);}}}catch(Exception ex){m.put("Camera2",NA);}}
    }
    @android.annotation.TargetApi(23) private static class Api23{static void display(Display d,Map<String,String> m){StringBuilder b=new StringBuilder();for(Display.Mode mode:d.getSupportedModes()){if(b.length()>0)b.append("\n");b.append(mode.getPhysicalWidth()).append(" × ").append(mode.getPhysicalHeight()).append(" @ ").append(String.format(Locale.US,"%.2f Hz",mode.getRefreshRate()));}m.put("Supported display modes",b.length()==0?NA:b.toString());}}
    @android.annotation.TargetApi(24) private static class Api24{static void vulkan(Context c,Map<String,String> m){String v=NA;for(android.content.pm.FeatureInfo f:c.getPackageManager().getSystemAvailableFeatures())if("android.hardware.vulkan.version".equals(f.name))v=(f.version>>>22)+"."+((f.version>>>12)&1023)+"."+(f.version&4095);m.put("Compatibility · Vulkan (declared)",v);}
        static void display(Display d,Map<String,String> m){StringBuilder b=new StringBuilder();for(int t:d.getHdrCapabilities().getSupportedHdrTypes()){if(b.length()>0)b.append(", ");b.append(t==1?"Dolby Vision":t==2?"HDR10":t==3?"HLG":t==4?"HDR10+":String.valueOf(t));}m.put("HDR formats",b.length()==0?"None reported":b.toString());}}
    @android.annotation.TargetApi(26) private static class Api26{static void display(Display d,Map<String,String> m){m.put("Wide color gamut",yn(d.isWideColorGamut()));}}
    @android.annotation.TargetApi(29) private static class Api29{static String codecType(android.media.MediaCodecInfo i){return i.isHardwareAccelerated()?" [HW]":i.isSoftwareOnly()?" [SW]":" [Unknown]";}}
    @android.annotation.TargetApi(30) private static class Api30{static void wifi(Context c,Map<String,String> m){try{android.net.wifi.WifiManager w=(android.net.wifi.WifiManager)c.getApplicationContext().getSystemService(Context.WIFI_SERVICE);StringBuilder b=new StringBuilder();int[] ids={4,5,6,8};String[] names={"Wi-Fi 4 (n)","Wi-Fi 5 (ac)","Wi-Fi 6 (ax)","Wi-Fi 7 (be)"};for(int j=0;j<ids.length;j++)if((j!=3||Build.VERSION.SDK_INT>=33)&&w.isWifiStandardSupported(ids[j])){if(b.length()>0)b.append(", ");b.append(names[j]);}m.put("Wi-Fi standards",b.length()==0?"None reported":b.toString());}catch(Exception e){m.put("Wi-Fi standards",NA);}}}
}
