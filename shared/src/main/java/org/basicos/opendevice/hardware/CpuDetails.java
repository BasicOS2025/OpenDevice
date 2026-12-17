package org.basicos.opendevice.hardware;
import android.os.Build;
import java.io.*;
import java.util.*;

/** Read-only CPU probes; static chip specifications are distinct from live measurements. */
public final class CpuDetails {
    private static final String NA="Unavailable", ROOT="/sys/devices/system/cpu/";
    private static final String[][] CATALOG={
        {"sdm439|snapdragon439","Qualcomm Snapdragon 439","Cortex-A53","12"},
        {"sdm845|snapdragon845","Qualcomm Snapdragon 845","Kryo 385","10"},
        {"msm8998|snapdragon835","Qualcomm Snapdragon 835","Kryo 280","10"},
        {"msm8996|snapdragon820","Qualcomm Snapdragon 820/821","Kryo","14"},
        {"msm8953|snapdragon625|snapdragon626","Qualcomm Snapdragon 625/626","Cortex-A53","14"},
        {"msm8916|snapdragon410","Qualcomm Snapdragon 410","Cortex-A53","28"},
        {"msm8939|snapdragon615|snapdragon616","Qualcomm Snapdragon 615/616","Cortex-A53","28"},
        {"sdm660|snapdragon660","Qualcomm Snapdragon 660","Kryo 260","14"},
        {"sdm636|snapdragon636","Qualcomm Snapdragon 636","Kryo 260","14"},
        {"sdm450|snapdragon450","Qualcomm Snapdragon 450","Cortex-A53","14"},
        {"sm8150|snapdragon855|snapdragon855plus|msmnile","Qualcomm Snapdragon 855 family","Kryo 485","7"},
        {"sm8250|snapdragon865|snapdragon870|kona","Qualcomm Snapdragon 865/870","Kryo 585","7"},
        {"sm8350|snapdragon888|lahaina","Qualcomm Snapdragon 888 family","Cortex-X1 / A78 / A55","5"},
        {"sm8450|snapdragon8gen1|taro","Qualcomm Snapdragon 8 Gen 1","Cortex-X2 / A710 / A510","4"},
        {"sm8475|snapdragon8plusgen1","Qualcomm Snapdragon 8+ Gen 1","Cortex-X2 / A710 / A510","4"},
        {"sm8550|snapdragon8gen2|kalama","Qualcomm Snapdragon 8 Gen 2","Cortex-X3 / A715 / A710 / A510","4"},
        {"sm8650|snapdragon8gen3|pineapple","Qualcomm Snapdragon 8 Gen 3","Cortex-X4 / A720 / A520","4"},
        {"sm8750|snapdragon8elite|sun","Qualcomm Snapdragon 8 Elite","Oryon","3"},
        {"exynos7420|s5e7420|universal7420","Samsung Exynos 7420","Cortex-A57 / A53","14"},
        {"exynos8890|s5e8890|universal8890","Samsung Exynos 8890","Mongoose M1 / Cortex-A53","14"},
        {"exynos8895|s5e8895|universal8895","Samsung Exynos 8895","Mongoose M2 / Cortex-A53","10"},
        {"exynos9810|s5e9810|universal9810","Samsung Exynos 9810","Mongoose M3 / Cortex-A55","10"},
        {"exynos9820|s5e9820|universal9820","Samsung Exynos 9820","Mongoose M4 / Cortex-A75 / A55","8"},
        {"exynos9825|s5e9825|universal9825","Samsung Exynos 9825","Mongoose M4 / Cortex-A75 / A55","7"},
        {"exynos990|exynos9830|s5e9830|universal9830|universal990","Samsung Exynos 990","Mongoose M5 / Cortex-A76 / A55","7"},
        {"exynos2100|s5e9840","Samsung Exynos 2100","Cortex-X1 / A78 / A55","5"},
        {"exynos2200|s5e9925","Samsung Exynos 2200","Cortex-X2 / A710 / A510","4"},
        {"exynos2400|s5e9945","Samsung Exynos 2400","Cortex-X4 / A720 / A520","4"},
        {"gs101|googletensor","Google Tensor","Cortex-X1 / A76 / A55","5"},
        {"gs201|tensorg2","Google Tensor G2","Cortex-X1 / A78 / A55","5"},
        {"zuma|tensorg3","Google Tensor G3","Cortex-X3 / A715 / A510","4"},
        {"zumapro|tensorg4","Google Tensor G4","Cortex-X4 / A720 / A520","4"},
        {"kirin970|hi3670","HiSilicon Kirin 970","Cortex-A73 / A53","10"},
        {"kirin960|hi3660","HiSilicon Kirin 960","Cortex-A73 / A53","16"},
        {"kirin980","HiSilicon Kirin 980","Cortex-A76 / A55","7"},
        {"mt6769|mt6769z|heliog85|heliog80|heliog70","MediaTek MT6769 family","Cortex-A75 / A55","12"},
        {"mt6765|heliop35|heliog35|heliog37","MediaTek MT6765 family","Cortex-A53","12"},
        {"mt6785|heliog90|heliog90t|heliog95","MediaTek MT6785 family","Cortex-A76 / A55","12"},
        {"mt6833|dimensity700","MediaTek MT6833 family","Cortex-A76 / A55","7"},
        {"mt6877|dimensity900|dimensity920","MediaTek MT6877 family","Cortex-A78 / A55","6"},
        {"mt6893|dimensity1200|dimensity1100","MediaTek MT6893 family","Cortex-A78 / A55","6"},
        {"mt6983|dimensity9000","MediaTek Dimensity 9000 family","Cortex-X2 / A710 / A510","4"},
        {"mt6985|dimensity9200","MediaTek Dimensity 9200 family","Cortex-X3 / A715 / A510","4"},
        {"mt6989|dimensity9300","MediaTek Dimensity 9300 family","Cortex-X4 / A720","4"},
        {"mt6991|dimensity9400","MediaTek Dimensity 9400 family","Cortex-X925 / X4 / A720","3"},
        {"ums512|t618|t610","UNISOC UMS512 family","Cortex-A75 / A55","12"},
        {"sdm710|snapdragon710","Qualcomm Snapdragon 710","Kryo 360","10"},
        {"sdm670|snapdragon670","Qualcomm Snapdragon 670","Kryo 360","10"},
        {"sdm675|snapdragon675","Qualcomm Snapdragon 675","Kryo 460","11"},
        {"sdm730|snapdragon730","Qualcomm Snapdragon 730","Kryo 470","8"},
        {"sm6150|snapdragon712","Qualcomm Snapdragon 712","Kryo 360","10"},
        {"sm7125|snapdragon720g","Qualcomm Snapdragon 720G","Kryo 465","8"},
        {"sm7250|snapdragon765","Qualcomm Snapdragon 765/765G","Kryo 475","7"},
        {"sm6115|snapdragon662","Qualcomm Snapdragon 662","Cortex-A73 / A53","11"},
        {"sm6125|snapdragon665","Qualcomm Snapdragon 665","Cortex-A73 / A53","11"},
        {"sm6225|snapdragon680","Qualcomm Snapdragon 680","Cortex-A73 / A53","6"},
        {"sm4250|snapdragon460","Qualcomm Snapdragon 460","Cortex-A73 / A53","11"},
        {"sm4350|snapdragon480","Qualcomm Snapdragon 480","Cortex-A76 / A55","8"},
        {"sm6350|snapdragon690","Qualcomm Snapdragon 690","Kryo 560","8"},
        {"sm6375|snapdragon695","Qualcomm Snapdragon 695","Cortex-A78 / A55","6"},
        {"sm7325|snapdragon778g","Qualcomm Snapdragon 778G","Kryo 670","6"},
        {"sm7350|snapdragon780g","Qualcomm Snapdragon 780G","Kryo 670","5"},
        {"sm7450|snapdragon7gen1","Qualcomm Snapdragon 7 Gen 1","Cortex-A710 / A510","4"},
        {"sm7475|snapdragon7plusgen2","Qualcomm Snapdragon 7+ Gen 2","Cortex-A710 / A510","4"},
        {"sm7550|snapdragon7gen3","Qualcomm Snapdragon 7 Gen 3","Cortex-A720 / A520","4"},
        {"sm8635|snapdragon8sgen3","Qualcomm Snapdragon 8s Gen 3","Cortex-X4 / A720 / A520","4"},
        {"mt6755|heliop10","MediaTek Helio P10","Cortex-A53","28"},
        {"mt6757|heliop20","MediaTek Helio P20","Cortex-A53","28"},
        {"mt6762|heliop22","MediaTek Helio P22","Cortex-A53","12"},
        {"mt6771|heliop60","MediaTek Helio P60","Cortex-A73 / A53","12"},
        {"mt6779|heliop90","MediaTek Helio P90","Cortex-A75 / A55","12"},
        {"mt6781|heliog96","MediaTek Helio G96","Cortex-A76 / A55","12"},
        {"mt6789|heliog99","MediaTek Helio G99","Cortex-A76 / A55","6"},
        {"mt6853|dimensity720","MediaTek Dimensity 720","Cortex-A76 / A55","7"},
        {"mt6873|dimensity800","MediaTek Dimensity 800","Cortex-A76 / A55","7"},
        {"mt6875|dimensity820","MediaTek Dimensity 820","Cortex-A76 / A55","7"},
        {"mt6885|dimensity1000","MediaTek Dimensity 1000","Cortex-A77 / A55","7"},
        {"mt6895|dimensity8100","MediaTek Dimensity 8100","Cortex-A78 / A55","5"},
        {"exynos7885|s5e7885","Samsung Exynos 7885","Cortex-A73 / A53","14"},
        {"exynos9610|s5e9610","Samsung Exynos 9610","Cortex-A73 / A53","10"},
        {"exynos9611|s5e9611","Samsung Exynos 9611","Cortex-A73 / A53","10"},
        {"exynos980|s5e980","Samsung Exynos 980","Cortex-A77 / A55","8"},
        {"exynos850|s5e850","Samsung Exynos 850","Cortex-A55","8"},
        {"exynos880|s5e880","Samsung Exynos 880","Cortex-A76 / A55","8"},
        {"exynos1280|s5e1280","Samsung Exynos 1280","Cortex-A78 / A55","5"},
        {"exynos1330|s5e1330","Samsung Exynos 1330","Cortex-A78 / A55","5"},
        {"exynos1380|s5e1380","Samsung Exynos 1380","Cortex-A78 / A55","5"},
        {"kirin710|kirin710f","HiSilicon Kirin 710","Cortex-A73 / A53","12"},
        {"kirin810","HiSilicon Kirin 810","Cortex-A76 / A55","7"},
        {"kirin990","HiSilicon Kirin 990","Cortex-A76 / A55","7"},
        {"kirin9000","HiSilicon Kirin 9000","Cortex-A77 / A55","5"},
        {"t606|t616|ums9230","UNISOC T606/T616","Cortex-A75 / A55","12"},
        {"t820|ums9620","UNISOC T820","Cortex-A76 / A55","6"},
        {"msm8960|apq8064|snapdragonS4pro","Qualcomm Snapdragon S4 Pro","Krait 200","28"},
        {"msm8974|apq8074|snapdragon800|snapdragon801","Qualcomm Snapdragon 800/801","Krait 400","28"},
        {"apq8084|msm8084|snapdragon805","Qualcomm Snapdragon 805","Krait 450","28"},
        {"msm8992|snapdragon808","Qualcomm Snapdragon 808","Cortex-A57 / A53","20"},
        {"msm8994|snapdragon810","Qualcomm Snapdragon 810","Cortex-A57 / A53","20"},
        {"msm8226|snapdragon400","Qualcomm Snapdragon 400","Cortex-A7","28"},
        {"msm8952|snapdragon617","Qualcomm Snapdragon 617","Cortex-A53","28"},
        {"msm8937|snapdragon430","Qualcomm Snapdragon 430","Cortex-A53","28"},
        {"msm8917|snapdragon425","Qualcomm Snapdragon 425","Cortex-A53","28"},
        {"msm8909|snapdragon210","Qualcomm Snapdragon 210","Cortex-A53","28"},
        {"msm8956|snapdragon650","Qualcomm Snapdragon 650","Cortex-A72 / A53","28"},
        {"msm8976|snapdragon652|snapdragon653","Qualcomm Snapdragon 652/653","Cortex-A72 / A53","28"},
        {"exynos4210|s5pc210","Samsung Exynos 4210","Cortex-A9","45"},
        {"exynos4412|s5pv310","Samsung Exynos 4412","Cortex-A9","32"},
        {"exynos5410|universal5410","Samsung Exynos 5410","Cortex-A15 / A7","28"},
        {"exynos5420|universal5420","Samsung Exynos 5420","Cortex-A15 / A7","28"},
        {"exynos5422|universal5422","Samsung Exynos 5422","Cortex-A15 / A7","28"},
        {"exynos5430|universal5430","Samsung Exynos 5430","Cortex-A15 / A7","20"},
        {"exynos5433|universal5433","Samsung Exynos 5433","Cortex-A57 / A53","20"},
        {"exynos7570|universal7570","Samsung Exynos 7570","Cortex-A53","14"},
        {"exynos7580|universal7580","Samsung Exynos 7580","Cortex-A53","14"},
        {"exynos7870|universal7870","Samsung Exynos 7870","Cortex-A53","14"},
        {"exynos7880|universal7880","Samsung Exynos 7880","Cortex-A53","14"},
        {"mt6577","MediaTek MT6577","Cortex-A9","45"},
        {"mt6580|mt6580m","MediaTek MT6580","Cortex-A7","28"},
        {"mt6582","MediaTek MT6582","Cortex-A7","28"},
        {"mt6589","MediaTek MT6589","Cortex-A7","28"},
        {"mt6592","MediaTek MT6592","Cortex-A7","28"},
        {"mt6735|heliop18","MediaTek MT6735","Cortex-A53","28"},
        {"mt6737","MediaTek MT6737","Cortex-A53","28"},
        {"mt6739","MediaTek MT6739","Cortex-A53","28"},
        {"mt6750","MediaTek MT6750","Cortex-A53","28"},
        {"mt6752","MediaTek MT6752","Cortex-A53","28"},
        {"mt6753","MediaTek MT6753","Cortex-A53","28"},
        {"mt6795|heliox10","MediaTek Helio X10","Cortex-A53 / A57","28"},
        {"mt6797|heliox20|heliox25","MediaTek Helio X20/X25","Cortex-A53 / A72","20"},
        {"kirin620|hi6220","HiSilicon Kirin 620","Cortex-A53","28"},
        {"kirin650","HiSilicon Kirin 650","Cortex-A53","16"},
        {"kirin655","HiSilicon Kirin 655","Cortex-A53","16"},
        {"kirin659","HiSilicon Kirin 659","Cortex-A53","16"},
        {"kirin950","HiSilicon Kirin 950","Cortex-A72 / A53","16"},
        {"kirin955","HiSilicon Kirin 955","Cortex-A72 / A53","16"},
        {"sdm630|snapdragon630","Qualcomm Snapdragon 630","Kryo 260","14"},
        {"sm7150|snapdragon732g|snapdragon730g","Qualcomm Snapdragon 730G/732G","Kryo 470","8"},
        {"mt6768","MediaTek MT6768","Cortex-A75 / A55","12"},
        {"exynos1080|s5e1080","Samsung Exynos 1080","Cortex-A78 / A55","5"},
        {"exynos1200|s5e1200","Samsung Exynos 1200","Cortex-A78 / A55","5"},
        {"sc9863a|sc9863|ums9863","UNISOC SC9863A","Cortex-A55","28"},
        {"sc7731e|sc7731","UNISOC SC7731E","Cortex-A7","28"}
    };
    private CpuDetails(){}
    private static String read(String path){BufferedReader r=null;try{r=new BufferedReader(new FileReader(path));String s=r.readLine();return s==null?"":s.trim();}catch(Exception e){return "";}finally{if(r!=null)try{r.close();}catch(Exception ignored){}}}
    private static String norm(String value){return value==null?"":value.toLowerCase(Locale.US).replaceAll("[^a-z0-9]","");}
    @android.annotation.TargetApi(31) private static class Api31 {static String model(){return Build.SOC_MODEL;}}
    private static String prop(String key){BufferedReader r=null;java.lang.Process p=null;try{p=Runtime.getRuntime().exec(new String[]{"/system/bin/getprop",key});r=new BufferedReader(new InputStreamReader(p.getInputStream()));String s=r.readLine();return s==null?"":s.trim();}catch(Exception e){return "";}finally{if(r!=null)try{r.close();}catch(Exception ignored){}if(p!=null)p.destroy();}}
    private static String[] cached;private static boolean resolved;
    public static synchronized String[] soc(){
        if(resolved)return cached;resolved=true;
        // Real hardware / boot platform comes before a potentially spoofed port-ROM model.
        String[] ids={prop("ro.boot.hardware"),Build.HARDWARE,prop("ro.hardware"),prop("ro.board.platform"),prop("ro.boot.hardware.platform"),Build.BOARD,prop("ro.hardware.chipname"),read("/sys/devices/soc0/machine"),Build.VERSION.SDK_INT>=31?Api31.model():"",prop("ro.soc.model"),prop("ro.vendor.soc.model.name"),prop("ro.vendor.soc.model.part_name"),prop("ro.vendor.soc.model_name"),prop("ro.unicpu.model"),prop("ro.vendor.soc.model"),read("/sys/devices/soc0/soc_id")};
        for(String id:ids){String n=norm(id);if(n.length()==0)continue;for(String[] row:CATALOG)for(String alias:row[0].split("\\|"))if(n.equals(alias)||n.equals(alias+"ac")||n.equals("qualcomm"+alias)||n.equals("samsung"+alias)||n.equals("mediatek"+alias)){cached=new String[]{row[1],row[2],row[3]+" nm"};return cached;}}
        return null;
    }
    private static String part(String implementer,String value){
        if(!"0x41".equals(implementer))return null;
        try{switch(Integer.decode(value)){
            case 0xc07:return "Cortex-A7";case 0xc08:return "Cortex-A8";case 0xc09:return "Cortex-A9";case 0xc0f:return "Cortex-A15";
            case 0xd03:return "Cortex-A53";case 0xd04:return "Cortex-A35";case 0xd05:return "Cortex-A55";case 0xd07:return "Cortex-A57";case 0xd08:return "Cortex-A72";case 0xd09:return "Cortex-A73";case 0xd0a:return "Cortex-A75";case 0xd0b:return "Cortex-A76";case 0xd0d:return "Cortex-A77";case 0xd41:return "Cortex-A78";case 0xd44:return "Cortex-X1";case 0xd46:return "Cortex-A510";case 0xd47:return "Cortex-A710";case 0xd48:return "Cortex-X2";case 0xd4d:return "Cortex-A715";case 0xd4e:return "Cortex-X3";case 0xd80:return "Cortex-A520";case 0xd81:return "Cortex-A720";case 0xd82:return "Cortex-X4";case 0xd85:return "Cortex-X925";case 0xd87:return "Cortex-A725";case 0xc05:return "Cortex-A5";case 0xc0d:return "Cortex-A12";case 0xc0e:return "Cortex-A17";case 0xd01:return "Cortex-A32";case 0xd02:return "Cortex-A34";case 0xd06:return "Cortex-A65";case 0xd0e:return "Cortex-A76AE";case 0xd4b:return "Cortex-A78C";case 0xd4c:return "Cortex-X1C";default:return null;
        }}catch(Exception e){return null;}
    }
    public static boolean isExynos990(){String[] s=soc();return s!=null&&"Samsung Exynos 990".equals(s[0]);}
    public static void ratedSpecs(Map<String,String> m){if(isExynos990()){
        m.put("CPU rated configuration","4 × Cortex-A55 @ 2.00 GHz / 2 × Cortex-A76 @ 2.50 GHz / 2 × Exynos M5 @ 2.73 GHz");
        m.put("CPU rated maximum clock","2.73 GHz (specification)");
        m.put("GPU model (specification)","Mali-G77 MP11");
    }}
    public static String architecture(){String[] known=soc();if(known!=null)return known[1];Set<String> names=new LinkedHashSet<String>();BufferedReader r=null;try{r=new BufferedReader(new FileReader("/proc/cpuinfo"));String line,impl="";int n=0;while(n++<1024&&(line=r.readLine())!=null){int at=line.indexOf(':');if(at<0)continue;String key=line.substring(0,at).trim(),v=line.substring(at+1).trim();if("CPU implementer".equalsIgnoreCase(key))impl=v.toLowerCase(Locale.US);else if("CPU part".equalsIgnoreCase(key)){String p=part(impl,v);if(p!=null)names.add(p);}}}catch(Exception e){}finally{if(r!=null)try{r.close();}catch(Exception ignored){}}StringBuilder b=new StringBuilder();for(String n:names){if(b.length()>0)b.append(" / ");b.append(n);}return b.length()==0?NA:b.toString();}
    private static long number(String path){try{long n=Long.parseLong(read(path));return n>0?n:-1;}catch(Exception e){return -1;}}
    private static String mhz(long n){return n>0?String.format(Locale.US,"%.2f GHz",n/1000000.0):NA;}
    private static boolean containsCpu(String list,int cpu){for(String item:list.split("[ ,]+"))try{String[] range=item.split("-");int a=Integer.parseInt(range[0]),b=range.length==2?Integer.parseInt(range[1]):a;if(cpu>=a&&cpu<=b)return true;}catch(Exception ignored){}return false;}
    private static File[] policies(){File[] a=new File(ROOT+"cpufreq").listFiles();return a==null?new File[0]:a;}
    private static String policy(int cpu,File[] policies){for(File p:policies){if(!p.getName().matches("policy[0-9]+"))continue;String ids=read(p.getPath()+"/related_cpus");if(ids.length()==0)ids=read(p.getPath()+"/affected_cpus");if(containsCpu(ids,cpu)||p.getName().equals("policy"+cpu))return p.getPath()+"/";}return "";}
    private static long freq(String core,String policy,String field){long n=number(core+field);if(n<0&&policy.length()>0)n=number(policy+field);return n;}
    private static long[] tableBounds(String dir){
        long min=Long.MAX_VALUE,max=-1;BufferedReader r=null;
        try{r=new BufferedReader(new FileReader(dir+"stats/time_in_state"));String line;int count=0;while(count++<512&&(line=r.readLine())!=null){String[] fields=line.trim().split("\\s+");if(fields.length<2)continue;try{long n=Long.parseLong(fields[0]);if(n>0){min=Math.min(min,n);max=Math.max(max,n);}}catch(NumberFormatException ignored){}}}catch(Exception ignored){}finally{if(r!=null)try{r.close();}catch(Exception ignored){}}
        if(max<0)for(String field:read(dir+"scaling_available_frequencies").split("\\s+"))try{long n=Long.parseLong(field);if(n>0){min=Math.min(min,n);max=Math.max(max,n);}}catch(Exception ignored){}
        return new long[]{min==Long.MAX_VALUE?-1:min,max};
    }
    public static void frequencies(Map<String,String> m){
        File[] ps=policies();String possible=read(ROOT+"possible");int fallback=Math.min(256,Runtime.getRuntime().availableProcessors());File[] dirs=new File(ROOT).listFiles();Set<Integer> ids=new TreeSet<Integer>();if(dirs!=null)for(File f:dirs)if(f.getName().matches("cpu[0-9]+"))try{int id=Integer.parseInt(f.getName().substring(3));if(id<256)ids.add(id);}catch(Exception ignored){}
        for(int i=0;i<256;i++)if(containsCpu(possible,i))ids.add(i);
        if(ids.isEmpty())for(int i=0;i<fallback;i++)ids.add(i);
        long min=Long.MAX_VALUE,max=-1;for(int i:ids){String c=ROOT+"cpu"+i+"/cpufreq/",p=policy(i,ps);long cur=freq(c,p,"cpuinfo_cur_freq");if(cur<0)cur=freq(c,p,"scaling_cur_freq");long lo=freq(c,p,"cpuinfo_min_freq"),hi=freq(c,p,"cpuinfo_max_freq");long slo=freq(c,p,"scaling_min_freq"),shi=freq(c,p,"scaling_max_freq");if(lo<0||hi<0){long[] bounds=tableBounds(c);if(bounds[1]<0&&p.length()>0)bounds=tableBounds(p);if(lo<0)lo=bounds[0];if(hi<0)hi=bounds[1];}m.put("CPU "+i,mhz(cur));m.put("CPU "+i+" min",mhz(lo));m.put("CPU "+i+" max",mhz(hi));if(lo>0)min=Math.min(min,lo);if(hi>0)max=Math.max(max,hi);if(lo<0&&slo>0)m.put("CPU "+i+" policy min",mhz(slo));if(hi<0&&shi>0)m.put("CPU "+i+" policy max",mhz(shi));}
        m.put("CPU minimum clock",mhz(min==Long.MAX_VALUE?-1:min));m.put("CPU maximum clock",mhz(max));
    }
    public static final class Usage {
        private long oldTotal=-1,oldIdle=-1,oldApp=-1,oldWall=-1;
        public float system(){try{String[] v=read("/proc/stat").split("\\s+");if(v.length<5||!"cpu".equals(v[0]))return Float.NaN;long total=0;for(int i=1;i<Math.min(v.length,9);i++)total+=Long.parseLong(v[i]);long idle=Long.parseLong(v[4])+(v.length>5?Long.parseLong(v[5]):0);float result=Float.NaN;if(oldTotal>=0&&total>oldTotal&&idle>=oldIdle){float n=100f*(1f-(float)(idle-oldIdle)/(total-oldTotal));if(n>=0&&n<=100)result=n;}else if(oldTotal<0&&total>0){float n=100f*(1f-(float)idle/total);if(n>=0&&n<=100)result=n;} /* first sample: average since boot, so the row is not blank until the second refresh */oldTotal=total;oldIdle=idle;return result;}catch(Exception e){return Float.NaN;}}
        public float app(){long now=android.os.SystemClock.elapsedRealtime(),cpu=android.os.Process.getElapsedCpuTime();float v=Float.NaN;if(oldWall>=0&&now>oldWall&&cpu>=oldApp){v=100f*(cpu-oldApp)/(now-oldWall)/Math.max(1,Runtime.getRuntime().availableProcessors());v=Math.min(100f,Math.max(0f,v));}oldApp=cpu;oldWall=now;return v;}
    }
    public static long currentKhz(int cpu){String c=ROOT+"cpu"+cpu+"/cpufreq/";String p=policy(cpu,policies());long cur=freq(c,p,"cpuinfo_cur_freq");if(cur<0)cur=freq(c,p,"scaling_cur_freq");return cur;}
    /** Fallback when /proc/stat is blocked: one-minute load average normalized to logical CPUs. Lagging average, not instantaneous. */
    public static String loadAverage(){String[] v=read("/proc/loadavg").split("\\s+");if(v.length<1||v[0].length()==0)return NA;try{double one=Double.parseDouble(v[0]);int cores=Math.max(1,Runtime.getRuntime().availableProcessors());return String.format(Locale.US,"%.1f%%",Math.min(100.0,100.0*one/cores));}catch(Exception e){return NA;}}
    public static String percent(float v){return Float.isNaN(v)?NA:String.format(Locale.US,"%.1f%%",v);}
}
