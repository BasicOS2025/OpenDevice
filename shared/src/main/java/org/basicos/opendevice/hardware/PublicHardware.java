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
    private static final String KGSL="/sys/class/kgsl/kgsl-3d0/";
    private static final String[] GPU_NAMES={"gpu","mali","3d","gr3d","g3d","dfrgx","kgsl","adreno","gpufreq"};
    private static final String[] DDR_NAMES={"ddrfreq","ddr","dram","memory-controller","dmc"};
    private static volatile java.io.File[] devfreqNodes=new java.io.File[0];
    private static long lastScan=-1;
    private static synchronized java.io.File[] devfreq(){
        long now=android.os.SystemClock.elapsedRealtime();
        if(lastScan<0||now-lastScan>30000){java.io.File[] files=new java.io.File("/sys/class/devfreq").listFiles();devfreqNodes=files==null?new java.io.File[0]:files;lastScan=now;}
        return devfreqNodes;
    }
    private static boolean named(java.io.File f,String[] names){String n=f.getName().toLowerCase(Locale.US);for(String name:names)if(n.equals(name)||n.endsWith("."+name)||n.endsWith("-"+name)||n.startsWith(name+"."))return true;return false;}
    private static long positive(String path){try{long n=Long.parseLong(read(path));return n>0?n:-1;}catch(Exception e){return -1;}}
    private static float percent(String value){try{float n=Float.parseFloat(value.replace("%","").trim());return n>=0&&n<=100?n:Float.NaN;}catch(Exception e){return Float.NaN;}}
    // Exynos GPEX (9830) vendor ABI: clock values in kHz, utilization in percent.
    private static final String[] GPEX_DEV={"/sys/devices/platform/18500000.mali/","/sys/devices/platform/soc/18500000.mali/","/sys/class/misc/mali0/device/"};
    private static boolean exynosGpu(){return CpuDetails.isExynos990();}
    private static long gpexClockKhz(String field){
        if(!exynosGpu())return -1;
        if("cur_freq".equals(field)){
            String value=read("/sys/kernel/gpu/gpu_clock");
            if(value.length()==0)for(String base:GPEX_DEV){value=read(base+"clock");if(value.length()>0)break;}
            try{long khz=Long.parseLong(value);if(khz==0||khz>=10000&&khz<=3000000)return khz;}catch(Exception ignored){}
            return -1;
        }
        // The frequency table is the configured supported range. gpu_min/max_clock are effective locks.
        String table=read("/sys/kernel/gpu/gpu_freq_table");
        if(table.length()==0)for(String base:GPEX_DEV){table=read(base+"dvfs_table");if(table.length()>0)break;}
        long min=Long.MAX_VALUE,max=-1;
        for(String token:table.split("\\s+"))try{long n=Long.parseLong(token);if(n>=10000&&n<=3000000){min=Math.min(min,n);max=Math.max(max,n);}}catch(Exception ignored){}
        if(max<0)return -1;
        return "min_freq".equals(field)?min:max;
    }
    private static float gpexLoad(){
        if(!exynosGpu())return Float.NaN;
        String text=read("/sys/kernel/gpu/gpu_busy");float p=percent(text);if(!Float.isNaN(p))return p;
        for(String base:GPEX_DEV){p=percent(read(base+"utilization"));if(!Float.isNaN(p))return p;}
        return Float.NaN;
    }
    public static float gpuLoad(){
        float exynos=gpexLoad();if(!Float.isNaN(exynos))return exynos;

        float p=percent(read(KGSL+"gpu_busy_percentage"));if(!Float.isNaN(p))return p;
        // KGSL exposes busy and elapsed counters as a pair.
        String[] pair=read(KGSL+"gpubusy").split("\\s+");
        if(pair.length==2)try{long busy=Long.parseLong(pair[0]),total=Long.parseLong(pair[1]);if(total>0&&busy>=0&&busy<=total)return 100f*busy/total;}catch(Exception ignored){}
        // Only interpret vendor values when their unit is explicit.
        String mali=read("/sys/class/misc/mali0/device/utilization");if(mali.endsWith("%"))return percent(mali);
        for(java.io.File node:devfreq()){if(!named(node,GPU_NAMES))continue;String load=read(new java.io.File(node,"load").getPath());if(load.endsWith("%")){p=percent(load);if(!Float.isNaN(p))return p;}}
        return Float.NaN;
    }
    public static String gpuLoadText(){float value=gpuLoad();return Float.isNaN(value)?NA:String.format(Locale.US,"%.1f%%",value);}
    private static String hzText(long hz){return hz>0?String.format(Locale.US,"%.1f MHz",hz/1000000.0):NA;}
    private static long devfreqHz(String[] names,String field){int checked=0;for(java.io.File node:devfreq()){if(checked++>=128)break;if(named(node,names)){long n=positive(new java.io.File(node,field).getPath());if(n>0)return n;}}return -1;}
    private static String gpuFrequency(String field){long n=-1;
        long exynos=gpexClockKhz(field);if(exynos>=0)return String.format(Locale.US,"%.1f MHz",exynos/1000.0);
        if("cur_freq".equals(field))n=positive(KGSL+"gpuclk");
        else if("max_freq".equals(field))n=positive(KGSL+"max_gpuclk");
        if(n<0)n=positive(KGSL+"devfreq/"+field);
        if(n<0)n=devfreqHz(GPU_NAMES,field);
        if(n<0&&!"cur_freq".equals(field)){String values=read(KGSL+"devfreq/available_frequencies");if(values.length()==0)values=read(KGSL+"gpu_available_frequencies");if(values.length()==0)for(java.io.File node:devfreq())if(named(node,GPU_NAMES)){values=read(new java.io.File(node,"available_frequencies").getPath());if(values.length()>0)break;}long bound="min_freq".equals(field)?Long.MAX_VALUE:-1;for(String value:values.split("\\s+"))try{long hz=Long.parseLong(value);if(hz>0)bound="min_freq".equals(field)?Math.min(bound,hz):Math.max(bound,hz);}catch(Exception ignored){}if(bound!=Long.MAX_VALUE&&bound>0)n=bound;}
        if(n<0&&"cur_freq".equals(field)){
            n=positive("/sys/kernel/tegra_gpu/gpu_rate");
            if(n<0)n=positive("/sys/class/devfreq/gr3d/cur_freq");
            if(n<0)n=positive("/sys/class/devfreq/dfrgx/cur_freq");
            if(n<0){
                String raw=read("/sys/class/misc/mali0/device/clock");
                java.util.regex.Matcher matcher=java.util.regex.Pattern.compile("(?i)([0-9]+(?:\\.[0-9]+)?)\\s*(MHz|kHz|Hz)\\b").matcher(raw);
                if(matcher.find())try{double v=Double.parseDouble(matcher.group(1));String unit=matcher.group(2);n=(long)(v*("MHz".equalsIgnoreCase(unit)?1000000:"kHz".equalsIgnoreCase(unit)?1000:1));}catch(Exception ignored){}
            }
        }
        return hzText(n);
    }
    public static String gpuClock(){return gpuFrequency("cur_freq");}
    public static void gpuExtras(java.util.Map<String,String> m){
        if(exynosGpu()){
            long min=positive("/sys/kernel/gpu/gpu_min_clock"),max=positive("/sys/kernel/gpu/gpu_max_clock");
            m.put("GPU policy minimum clock",min>=10000&&min<=3000000?String.format(Locale.US,"%.1f MHz",min/1000.0):NA);
            m.put("GPU policy maximum clock",max>=10000&&max<=3000000?String.format(Locale.US,"%.1f MHz",max/1000.0):NA);
            m.put("GPU telemetry source",read("/sys/kernel/gpu/gpu_clock").length()>0?"/sys/kernel/gpu":gpexClockKhz("cur_freq")>=0?"Exynos Mali device sysfs":"Exynos GPEX nodes unavailable");
        }
        m.put("GPU minimum clock",gpuFrequency("min_freq"));m.put("GPU maximum clock",gpuFrequency("max_freq"));
        String raw=read("/sys/class/misc/mali0/device/clock");if(raw.length()>0&&NA.equals(gpuClock()))m.put("Mali clock (driver raw)",raw);
        String util=read("/sys/class/misc/mali0/device/utilization");if(util.length()>0&&!util.endsWith("%"))m.put("Mali utilization (driver raw)",util);
        String tegra=read("/sys/devices/platform/host1x/gk20a.0/load");if(tegra.length()>0)m.put("Tegra load (driver raw)",tegra);
    }
    public static void memoryExtras(java.util.Map<String,String> m){
        String[] fields={"cur_freq","min_freq","max_freq"}, labels={"DDR clock (reported)","DDR minimum clock","DDR maximum clock"};
        for(int i=0;i<fields.length;i++)m.put(labels[i],hzText(devfreqHz(DDR_NAMES,fields[i])));
    }
    private static String tempMilli(String raw){try{long n=Long.parseLong(raw);if(n>=-50000&&n<=200000)return String.format(Locale.US,"%.1f °C",n/1000.0);}catch(Exception ignored){}return NA;}
    public static void thermalExtras(java.util.Map<String,String> m){
        int count=0;
        java.io.File[] zones=new java.io.File("/sys/class/thermal").listFiles();
        if(zones!=null)for(java.io.File f:zones){if(count>=64)break;if(!f.getName().matches("thermal_zone[0-9]+"))continue;String type=read(new java.io.File(f,"type").getPath());String raw=read(new java.io.File(f,"temp").getPath());if(raw.length()==0)continue;String temp=tempMilli(raw);if(!NA.equals(temp)){m.put("Thermal "+f.getName().substring(12)+(type.length()==0?"":" · "+type),temp);count++;}}
        java.io.File[] hwmon=new java.io.File("/sys/class/hwmon").listFiles();
        if(hwmon!=null)for(java.io.File f:hwmon){if(count>=96)break;if(!f.getName().matches("hwmon[0-9]+"))continue;String name=read(new java.io.File(f,"name").getPath());java.io.File[] entries=f.listFiles();if(entries==null)continue;for(java.io.File v:entries){if(count>=96)break;if(!v.getName().matches("temp[0-9]+_input"))continue;String temp=tempMilli(read(v.getPath()));if(NA.equals(temp))continue;String stem=v.getName().replace("_input","");String label=read(new java.io.File(f,stem+"_label").getPath());m.put("HWMON "+f.getName()+" · "+(name.length()==0?"":name+" · ")+(label.length()==0?stem:label),temp);count++;}}
        // Vendor-specific interfaces have inconsistent units: preserve raw values rather than guess.
        String[] chips={"BIG","LITTLE","G3D","NPU","ISP","CP"};for(String chip:chips){String raw=read("/sys/devices/platform/10080000."+chip+"/temp");if(raw.length()>0){m.put("Exynos "+chip+" (driver raw)",raw);count++;}}
        if(count==0)m.put("Thermal sensors",NA);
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
