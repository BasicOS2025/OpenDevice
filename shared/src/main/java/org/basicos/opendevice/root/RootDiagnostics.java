package org.basicos.opendevice.root;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.LinkedHashMap;
import java.util.Map;

/** A bounded, read-only root probe; no user-supplied shell commands, no retained shell. */
public final class RootDiagnostics {
    public interface Callback { void onFinished(); }
    private static final String NA="Unavailable";
    private static final String[] KEYS={"CPU online cores","CPU possible cores","CPU kernel statistics","GPU busy percentage","GPU clock (raw Hz)","Battery cycle count","Battery full charge (raw uAh)","Battery design capacity (raw uAh)","Battery resistance (raw)","Swap total (kB)","Swap free (kB)","ZRAM statistics (raw)","SELinux mode","Thermal zones (raw values)"};
    private static final String[] PATHS={"/sys/devices/system/cpu/online","/sys/devices/system/cpu/possible","/proc/stat","/sys/class/kgsl/kgsl-3d0/gpu_busy_percentage","/sys/class/kgsl/kgsl-3d0/gpuclk","/sys/class/power_supply/battery/cycle_count","/sys/class/power_supply/battery/charge_full","/sys/class/power_supply/battery/charge_full_design","/sys/class/power_supply/battery/resistance","/proc/meminfo","/proc/meminfo","/sys/block/zram0/mm_stat","/sys/fs/selinux/enforce",""};
    private boolean granted,busy;
    private int generation;
    private Process process;
    private String status="Locked — permission required";
    private final LinkedHashMap<String,String> data=new LinkedHashMap<String,String>();
    public synchronized boolean isGranted(){return granted;}
    public synchronized boolean isBusy(){return busy;}
    public synchronized Map<String,String> snapshot(){
        LinkedHashMap<String,String> out=new LinkedHashMap<String,String>();
        out.put("Root status",status);
        if(granted)out.putAll(data);
        return out;
    }
    public synchronized void lock(){
        generation++;granted=false;busy=false;data.clear();status="Locked — permission required";
        if(process!=null){process.destroy();process=null;}
    }
    public synchronized boolean start(final Callback callback){
        if(busy)return false;
        busy=true;granted=false;data.clear();status="Requesting superuser permission…";
        final int token=++generation;
        new Thread(new Runnable(){public void run(){probe(token,callback);}},"OpenDevice-root").start();
        return true;
    }
    private static String script(){
        StringBuilder s=new StringBuilder("u=$(id -u 2>/dev/null); [ \"$u\" = 0 ] || exit 13; echo OPENDEVICE_ROOT_OK; ");
        for(int i=0;i<PATHS.length;i++){
            s.append("printf 'OD").append(i).append("='; ");
            if(i==9||i==10)s.append("grep '^").append(i==9?"SwapTotal:":"SwapFree:").append("' /proc/meminfo 2>/dev/null | head -n 1; ");
            else if(i==13)s.append("for z in /sys/class/thermal/thermal_zone*; do [ -r \"$z/temp\" ] || continue; printf '%s:' \"$(cat \"$z/type\" 2>/dev/null)\"; tr '\\n' ' ' < \"$z/temp\"; printf '; '; done; echo; ");
            else if(i==2)s.append("head -n 1 /proc/stat 2>/dev/null; ");
            else s.append("if [ -r '").append(PATHS[i]).append("' ]; then cat '").append(PATHS[i]).append("' 2>/dev/null; else echo; fi; ");
        }
        return s.toString();
    }
    private void probe(final int token,Callback callback){
        Process p=null;boolean ok=false;String failure="Root unavailable or permission denied";final LinkedHashMap<String,String> found=new LinkedHashMap<String,String>();
        try{
            p=new ProcessBuilder("su","-c",script()).redirectErrorStream(true).start();
            synchronized(this){if(token!=generation){p.destroy();return;}process=p;}
            final Process watched=p;
            Thread watchdog=new Thread(new Runnable(){public void run(){try{Thread.sleep(30000);}catch(InterruptedException e){return;}synchronized(RootDiagnostics.this){if(token==generation&&busy&&process==watched){watched.destroy();}}}},"OpenDevice-root-timeout");
            watchdog.setDaemon(true);watchdog.start();
            try{
                BufferedReader reader=new BufferedReader(new InputStreamReader(p.getInputStream()));
                String line;int bytes=0;boolean confirmed=false;
                try{while((line=reader.readLine())!=null){bytes+=line.length()+1;if(bytes>32768){p.destroy();throw new java.io.IOException("Output limit");}if("OPENDEVICE_ROOT_OK".equals(line.trim()))confirmed=true;else if(confirmed&&line.startsWith("OD")){int sep=line.indexOf('=');if(sep>2)try{int i=Integer.parseInt(line.substring(2,sep));if(i>=0&&i<KEYS.length){String value=line.substring(sep+1).trim();if(i==12)value="1".equals(value)?"Enforcing":"0".equals(value)?"Permissive":value;found.put(KEYS[i],value.length()==0?NA:value);}}catch(NumberFormatException ignored){}}}}finally{reader.close();}
                ok=confirmed&&p.waitFor()==0;
            }finally{watchdog.interrupt();}
        }catch(Exception e){failure="Root unavailable, denied, or timed out";}
        finally{if(p!=null)p.destroy();}
        synchronized(this){if(token!=generation)return;process=null;busy=false;granted=ok;data.clear();status=ok?"Granted — read-only snapshot":failure;if(ok)for(String key:KEYS)data.put(key,found.containsKey(key)?found.get(key):NA);}
        callback.onFinished();
    }
}
