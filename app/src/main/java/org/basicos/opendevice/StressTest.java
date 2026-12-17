package org.basicos.opendevice;

import android.content.Context;
import android.os.Build;
import android.os.PowerManager;
import android.opengl.GLES20;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.microedition.khronos.egl.*;
import org.basicos.opendevice.hardware.CpuDetails;

/**
 * Short, bounded stress tests. Each run stops after SECONDS, or earlier if the
 * platform reports a Critical (or worse) thermal status or the user leaves the screen.
 * Results are device-local measurements, not standardized scores.
 */
final class StressTest {
    static final int SECONDS = 20;
    private static final int THERMAL_STOP = 4; // PowerManager.THERMAL_STATUS_CRITICAL
    private static final int SIZE = 1024;
    private static volatile boolean abort;
    private static volatile long sink;

    interface Done { void onResult(String text); }

    static void abort(){ abort = true; }

    private static int thermal(Context c){
        if(Build.VERSION.SDK_INT<29)return -1;
        PowerManager pm=(PowerManager)c.getSystemService(Context.POWER_SERVICE);
        return pm==null?-1:pm.getCurrentThermalStatus();
    }
    private static String thermalName(int s){
        String[] names={"None","Light","Moderate","Severe","Critical","Emergency","Shutdown"};
        return s>=0&&s<names.length?names[s]:"Unavailable";
    }
    private static String l(boolean tr,String en,String tur){return tr?tur:en;}

    /** CPU: one busy integer loop per logical core, throughput sampled once per second. */
    static void cpu(final Context ctx,final boolean tr,final Done done){
        abort=false;
        new Thread(()->{
            final int n=Math.max(1,Runtime.getRuntime().availableProcessors());
            final long[] counts=new long[n];
            final boolean[] running={true};
            final List<Thread> workers=new ArrayList<>();
            int startThermal=thermal(ctx);
            for(int i=0;i<n;i++){
                final int id=i;
                Thread w=new Thread(()->{
                    long x=id+1,c=0;
                    while(running[0]){
                        for(int k=0;k<10000;k++)x=(x^k)*1664525+1013904223;
                        counts[id]=++c;
                    }
                    sink=x;
                });
                workers.add(w);
                w.start();
            }
            List<Long> perSecond=new ArrayList<>();
            double minMHz=Double.MAX_VALUE,maxMHz=0;
            long prev=0;int endThermal=startThermal;boolean stoppedHot=false;
            for(int s=0;s<SECONDS&&!abort;s++){
                try{Thread.sleep(1000);}catch(InterruptedException e){break;}
                long total=0;for(long c:counts)total+=c;
                perSecond.add(total-prev);prev=total;
                Map<String,String> m=new java.util.LinkedHashMap<>();
                CpuDetails.frequencies(m);
                double sum=0;int cores=0;
                for(int i=0;i<n;i++){
                    String v=m.get("CPU "+i);
                    if(v==null)continue;
                    String digits=v.replaceAll("[^0-9]","");
                    if(digits.isEmpty())continue;
                    sum+=Double.parseDouble(digits);cores++;
                }
                if(cores>0){double avg=sum/cores;minMHz=Math.min(minMHz,avg);maxMHz=Math.max(maxMHz,avg);}
                endThermal=thermal(ctx);
                if(endThermal>=THERMAL_STOP){stoppedHot=true;break;}
            }
            running[0]=false;
            for(Thread w:workers)try{w.join(2000);}catch(InterruptedException ignored){}
            done.onResult(cpuReport(tr,n,perSecond,minMHz,maxMHz,startThermal,endThermal,stoppedHot,abort));
        }).start();
    }

    private static String cpuReport(boolean tr,int n,List<Long> per,double minMHz,double maxMHz,int startT,int endT,boolean hot,boolean cancelled){
        StringBuilder b=new StringBuilder();
        long total=0;for(long v:per)total+=v;
        b.append(l(tr,"Threads: ","İş parçacığı: ")).append(n).append('\n');
        b.append(l(tr,"Duration: ","Süre: ")).append(per.size()).append(" s\n");
        b.append(l(tr,"Total iterations: ","Toplam işlem: ")).append(String.format(Locale.US,"%.1f M",total/1e6)).append('\n');
        if(per.size()>=6){
            double first=0,last=0;
            for(int i=0;i<3;i++)first+=per.get(i);
            for(int i=per.size()-3;i<per.size();i++)last+=per.get(i);
            double drop=first>0?100.0*(1-last/first):0;
            b.append(l(tr,"First 3 s vs last 3 s: ","İlk 3 sn / son 3 sn: ")).append(String.format(Locale.US,"%.1f%% drop",drop)).append('\n');
        }
        if(maxMHz>0)b.append(l(tr,"Average core clock: ","Ortalama çekirdek frekansı: ")).append(String.format(Locale.US,"%.0f – %.0f MHz",minMHz,maxMHz)).append('\n');
        else b.append(l(tr,"Core clock: ","Çekirdek frekansı: ")).append(l(tr,"Unavailable","Kullanılamıyor")).append('\n');
        b.append(l(tr,"Thermal status: ","Termal durum: ")).append(thermalName(startT)).append(" → ").append(thermalName(endT)).append('\n');
        if(hot)b.append(l(tr,"Stopped early: critical thermal status.","Erken durdu: kritik termal durum.")).append('\n');
        if(cancelled)b.append(l(tr,"Stopped by leaving the test.","Test kapatıldığı için durduruldu.")).append('\n');
        return b.toString();
    }

    /** GPU: offscreen EGL pbuffer, heavy per-pixel shader drawn repeatedly with glFinish per frame. */
    static void gpu(final Context ctx,final boolean tr,final Done done){
        abort=false;
        new Thread(()->done.onResult(runGpu(ctx,tr))).start();
    }

    private static final String VS="attribute vec4 p;void main(){gl_Position=p;}";
    private static final String FS="precision highp float;uniform float t;"+
        "void main(){vec2 uv=gl_FragCoord.xy/"+SIZE+".0;float a=0.0;"+
        "for(int i=0;i<64;i++){a+=sin(uv.x*float(i)+t)*cos(uv.y*float(i)-t);}"+
        "gl_FragColor=vec4(fract(abs(a)),0.5,0.5,1.0);}";

    private static int shader(int type,String src){
        int s=GLES20.glCreateShader(type);GLES20.glShaderSource(s,src);GLES20.glCompileShader(s);
        int[] ok=new int[1];GLES20.glGetShaderiv(s,GLES20.GL_COMPILE_STATUS,ok,0);
        return ok[0]==0?-1:s;
    }

    private static String runGpu(Context ctx,boolean tr){
        EGL10 egl=(EGL10)EGLContext.getEGL();
        EGLDisplay display=EGL10.EGL_NO_DISPLAY;EGLContext context=EGL10.EGL_NO_CONTEXT;EGLSurface surface=EGL10.EGL_NO_SURFACE;
        int startT=thermal(ctx);
        try{
            display=egl.eglGetDisplay(EGL10.EGL_DEFAULT_DISPLAY);
            if(!egl.eglInitialize(display,new int[2]))return l(tr,"EGL init failed.","EGL başlatılamadı.");
            EGLConfig[] configs=new EGLConfig[1];int[] count=new int[1];
            int[] attr={EGL10.EGL_SURFACE_TYPE,EGL10.EGL_PBUFFER_BIT,0x3040,4,EGL10.EGL_NONE};
            if(!egl.eglChooseConfig(display,attr,configs,1,count)||count[0]==0)return l(tr,"No EGL config.","EGL yapılandırması yok.");
            context=egl.eglCreateContext(display,configs[0],EGL10.EGL_NO_CONTEXT,new int[]{0x3098,2,EGL10.EGL_NONE});
            surface=egl.eglCreatePbufferSurface(display,configs[0],new int[]{EGL10.EGL_WIDTH,SIZE,EGL10.EGL_HEIGHT,SIZE,EGL10.EGL_NONE});
            if(!egl.eglMakeCurrent(display,surface,surface,context))return l(tr,"Could not make context current.","Bağlam etkinleştirilemedi.");

            int vs=shader(GLES20.GL_VERTEX_SHADER,VS),fs=shader(GLES20.GL_FRAGMENT_SHADER,FS);
            if(vs<0||fs<0)return l(tr,"Shader compile failed on this GPU.","Shader bu GPU'da derlenemedi.");
            int prog=GLES20.glCreateProgram();GLES20.glAttachShader(prog,vs);GLES20.glAttachShader(prog,fs);GLES20.glLinkProgram(prog);
            GLES20.glUseProgram(prog);
            int loc=GLES20.glGetAttribLocation(prog,"p"),uni=GLES20.glGetUniformLocation(prog,"t");
            FloatBuffer quad=ByteBuffer.allocateDirect(8*4).order(ByteOrder.nativeOrder()).asFloatBuffer();
            quad.put(new float[]{-1,-1,1,-1,-1,1,1,1});quad.position(0);
            GLES20.glVertexAttribPointer(loc,2,GLES20.GL_FLOAT,false,0,quad);
            GLES20.glEnableVertexAttribArray(loc);
            GLES20.glViewport(0,0,SIZE,SIZE);

            long begin=System.nanoTime(),deadline=begin+SECONDS*1_000_000_000L;
            long frames=0;int endT=startT;boolean hot=false;
            while(!abort&&System.nanoTime()<deadline){
                GLES20.glUniform1f(uni,frames*0.01f);
                GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP,0,4);
                GLES20.glFinish();
                frames++;
                if(frames%30==0){endT=thermal(ctx);if(endT>=THERMAL_STOP){hot=true;break;}}
            }
            double sec=Math.max(1,System.nanoTime()-begin)/1e9;
            endT=thermal(ctx);
            StringBuilder b=new StringBuilder();
            b.append(l(tr,"Renderer: ","Renderer: ")).append(GLES20.glGetString(GLES20.GL_RENDERER)).append('\n');
            b.append(l(tr,"Resolution: ","Çözünürlük: ")).append(SIZE).append(" × ").append(SIZE).append('\n');
            b.append(l(tr,"Duration: ","Süre: ")).append(String.format(Locale.US,"%.1f s",sec)).append('\n');
            b.append(l(tr,"Frames: ","Kare: ")).append(frames).append('\n');
            b.append(l(tr,"Average FPS: ","Ortalama FPS: ")).append(String.format(Locale.US,"%.1f",frames/sec)).append('\n');
            b.append(l(tr,"Thermal status: ","Termal durum: ")).append(thermalName(startT)).append(" → ").append(thermalName(endT)).append('\n');
            if(hot)b.append(l(tr,"Stopped early: critical thermal status.","Erken durdu: kritik termal durum.")).append('\n');
            if(abort)b.append(l(tr,"Stopped by leaving the test.","Test kapatıldığı için durduruldu.")).append('\n');
            return b.toString();
        }catch(Exception e){
            return l(tr,"GPU stress failed: ","GPU stres testi başarısız: ")+e.getClass().getSimpleName();
        }finally{
            if(display!=EGL10.EGL_NO_DISPLAY){
                egl.eglMakeCurrent(display,EGL10.EGL_NO_SURFACE,EGL10.EGL_NO_SURFACE,EGL10.EGL_NO_CONTEXT);
                if(surface!=EGL10.EGL_NO_SURFACE)egl.eglDestroySurface(display,surface);
                if(context!=EGL10.EGL_NO_CONTEXT)egl.eglDestroyContext(display,context);
                egl.eglTerminate(display);
            }
        }
    }
}
