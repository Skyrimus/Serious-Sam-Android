package com.seriousandroid.graphics;

import android.content.Context;
import android.content.SharedPreferences;
import com.seriousandroid.GameRuntime;
import com.seriousandroid.R;
import org.json.*;
import java.util.Locale;

/** Mide intervalos reales de cuadros del motor, sin menús ni segundo plano. */
public final class PerformanceEvaluator {
    private static boolean armed,foreground;
    private static long duration;
    private static int frames,slow60,slow30,target,discard;
    private static Context context;
    private PerformanceEvaluator() {}
    public static synchronized void arm(Context c,int fps){context=c.getApplicationContext();target=fps;duration=0;frames=slow60=slow30=0;discard=1;armed=true;}
    public static synchronized void foreground(boolean active){foreground=active;if(active)discard=1;}
    public static synchronized boolean running(){return armed;}
    public static synchronized void cancel(){armed=false;}
    public static synchronized void sample(long ns,int count,int late60,int late30){
        if(!armed||!foreground||ns<=0||count<=0)return;
        if(discard>0){discard--;return;}
        duration+=ns;frames+=count;slow60+=late60;slow30+=late30;
        if(duration<30_000_000_000L)return;
        armed=false;
        double fps=frames*1e9/duration, late=100.0*(target==30?slow30:slow60)/frames;
        SharedPreferences p=GameRuntime.preferences(context);String current=p.getString("port_preset","custom");
        String recommendation;
        if(fps>=target*.9&&late<=10) recommendation="keep";
        else if(target==30) recommendation="low";
        else if("performance".equals(current)||"low".equals(current)) recommendation="low";
        else if("balanced".equals(current)) recommendation="performance";
        else recommendation="balanced";
        try {String result=new JSONObject().put("fps",fps).put("late",late).put("target",target).put("seconds",duration/1e9).put("frames",frames).put("preset",current).put("recommendation",recommendation).toString();
            p.edit().putString("port_benchmark_result",result).apply();} catch(JSONException ignored) {}
    }
    public static synchronized String result(Context c){
        if(armed)return c.getString(R.string.gfx_testing,Math.min(30,(int)(duration/1e9)));
        try {JSONObject o=new JSONObject(GameRuntime.preferences(c).getString("port_benchmark_result",""));
            String rec=o.getString("recommendation");GraphicsPresets.Preset p=GraphicsPresets.find(c,rec);
            return c.getString(R.string.gfx_result,o.getDouble("fps"),o.getInt("target"),o.getDouble("late"),o.getDouble("seconds"),p==null?c.getString(R.string.gfx_keep):p.label(c));
        }catch(Exception e){return c.getString(R.string.gfx_no_result);}
    }
    public static String recommended(Context c){try{return new JSONObject(GameRuntime.preferences(c).getString("port_benchmark_result","")).getString("recommendation");}catch(Exception e){return "keep";}}
}
