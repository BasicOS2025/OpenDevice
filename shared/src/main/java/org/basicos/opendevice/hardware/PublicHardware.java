package org.basicos.opendevice.hardware;

import java.io.BufferedReader;
import java.io.FileReader;
import java.util.Locale;

/** Unprivileged, read-only probes shared by API 8+ and modern builds. Never calls su. */
public final class PublicHardware {
    private static final String NA="Unavailable";
    private PublicHardware(){}
    private static String read(String path){
        BufferedReader r=null;
        try{r=new BufferedReader(new FileReader(path));String s=r.readLine();return s==null?"":s.trim();}
        catch(Exception e){return "";}
        finally{if(r!=null)try{r.close();}catch(Exception ignored){}}
    }
    public static float gpuLoad(){
        // Only sources with documented percentage semantics. A missing value is not zero.
        String s=read("/sys/class/kgsl/kgsl-3d0/gpu_busy_percentage");
        try{float value=Float.parseFloat(s.replace("%","").trim());if(value>=0&&value<=100)return value;}catch(Exception ignored){}
        return Float.NaN;
    }
    public static String gpuLoadText(){float value=gpuLoad();return Float.isNaN(value)?NA:String.format(Locale.US,"%.1f%%",value);}
    public static String gpuClock(){
        // KGSL and devfreq GPU frequency nodes use Hz; do not guess units on other paths.
        String[] paths={"/sys/class/kgsl/kgsl-3d0/gpuclk","/sys/class/kgsl/kgsl-3d0/devfreq/cur_freq","/sys/class/devfreq/gpu/cur_freq"};
        for(String path:paths)try{long hz=Long.parseLong(read(path));if(hz>0)return String.format(Locale.US,"%.1f MHz",hz/1000000.0);}catch(Exception ignored){}
        return NA;
    }
    public static String designCapacity(){
        // Linux power_supply charge_full_design is microampere-hours, not actual measured capacity.
        String[] paths={"/sys/class/power_supply/battery/charge_full_design","/sys/class/power_supply/BAT0/charge_full_design","/sys/class/power_supply/bms/charge_full_design"};
        for(String path:paths)try{long uah=Long.parseLong(read(path));if(uah>0)return String.format(Locale.US,"%.0f mAh",uah/1000.0);}catch(Exception ignored){}
        return NA;
    }
    public static String selinux(){
        for(String path:new String[]{"/sys/fs/selinux/enforce","/selinux/enforce"}){
            String mode=read(path);if("1".equals(mode))return "Enforcing";if("0".equals(mode))return "Permissive";
        }
        // Android's SELinux class is not a public SDK contract; reflection is optional and can be blocked.
        // It is not available on early Android. Failure does not mean SELinux is disabled.
        try{
            Class<?> c=Class.forName("android.os.SELinux");
            Object enabled=c.getMethod("isSELinuxEnabled").invoke(null);
            if(Boolean.FALSE.equals(enabled))return "Disabled";
            if(Boolean.TRUE.equals(enabled)){Object enforcing=c.getMethod("isSELinuxEnforced").invoke(null);if(Boolean.TRUE.equals(enforcing))return "Enforcing";if(Boolean.FALSE.equals(enforcing))return "Permissive";}
        }catch(Exception ignored){}catch(LinkageError ignored){}
        return NA;
    }
}
