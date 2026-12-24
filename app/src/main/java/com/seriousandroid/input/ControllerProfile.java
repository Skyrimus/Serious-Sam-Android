package com.seriousandroid.input;

import android.content.Context;
import android.util.AtomicFile;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** JSON versionado y portable. Ambos motores comparten el perfil del mando. */
public final class ControllerProfile {
    public static final String[] ACTIONS = {"Fire", "Use", "Jump", "Crouch", "Reload", "PrevWeapon", "NextWeapon", "Flip", "SeriousBomb", "Computer", "Tab", "DropMoney", "ZoomIn", "ZoomOut", "Pause", "Console"};
    public static final String[] AXES = {"MoveX", "MoveY", "LookX", "LookY"};
    public static final class Binding {
        public final int key, axis, direction;
        Binding(int key, int axis, int direction) { this.key=key; this.axis=axis; this.direction=direction; }
        public String label() { return axis >= 0 ? MotionEvent.axisToString(axis)+(direction<0?" −":" +") : key>=0?KeyEvent.keyCodeToString(key):"—"; }
    }
    public final Map<String,Binding> buttons = new LinkedHashMap<>();
    public final Map<String,Binding> axes = new LinkedHashMap<>();
    public int deadZone = -1, sensitivity = -1; // hereda los ajustes del port si no se establece un valor
    public static ControllerProfile defaults() {
        ControllerProfile p = new ControllerProfile();
        int[] keys={KeyEvent.KEYCODE_BUTTON_R1,KeyEvent.KEYCODE_BUTTON_R2,KeyEvent.KEYCODE_BUTTON_A,KeyEvent.KEYCODE_BUTTON_B,
            KeyEvent.KEYCODE_BUTTON_X,KeyEvent.KEYCODE_DPAD_LEFT,KeyEvent.KEYCODE_DPAD_RIGHT,KeyEvent.KEYCODE_BUTTON_L1,
            KeyEvent.KEYCODE_BUTTON_Y,KeyEvent.KEYCODE_BACK,-1,-1,KeyEvent.KEYCODE_BUTTON_L2,-1,KeyEvent.KEYCODE_BUTTON_START,KeyEvent.KEYCODE_BUTTON_SELECT};
        for(int i=0;i<ACTIONS.length;i++) p.buttons.put(ACTIONS[i],new Binding(keys[i],-1,1));
        p.buttons.put("Use",new Binding(KeyEvent.KEYCODE_BUTTON_R2,MotionEvent.AXIS_RTRIGGER,1));
        p.buttons.put("ZoomIn",new Binding(KeyEvent.KEYCODE_BUTTON_L2,MotionEvent.AXIS_LTRIGGER,1));
        p.buttons.put("PrevWeapon",new Binding(KeyEvent.KEYCODE_DPAD_LEFT,MotionEvent.AXIS_HAT_X,-1));
        p.buttons.put("NextWeapon",new Binding(KeyEvent.KEYCODE_DPAD_RIGHT,MotionEvent.AXIS_HAT_X,1));
        int[] ids={MotionEvent.AXIS_X,MotionEvent.AXIS_Y,MotionEvent.AXIS_Z,MotionEvent.AXIS_RZ};
        for(int i=0;i<AXES.length;i++) p.axes.put(AXES[i],new Binding(-1,ids[i],1));
        return p;
    }
    private static File file(Context c,InputDevice d) {
        String id=d.getVendorId()+"-"+d.getProductId();
        if(d.getVendorId()==0 && d.getProductId()==0) id+="-"+Integer.toHexString(d.getName().hashCode());
        return new File(new File(c.getFilesDir(),"controller-profiles"),id+".json");
    }
    public static ControllerProfile load(Context c,InputDevice d) {
        try { return parse(new String(new AtomicFile(file(c,d)).readFully(),StandardCharsets.UTF_8)); }
        catch (Exception e) { return defaults(); }
    }
    public void save(Context c,InputDevice d) throws IOException,JSONException {
        File path=file(c,d); if(!path.getParentFile().isDirectory() && !path.getParentFile().mkdirs()) throw new IOException("Profile directory unavailable");
        AtomicFile f=new AtomicFile(path); FileOutputStream out=f.startWrite();
        try { out.write(json().getBytes(StandardCharsets.UTF_8)); f.finishWrite(out); }
        catch(Exception e) { f.failWrite(out); throw e; }
    }
    private static JSONObject encode(Map<String,Binding> map) throws JSONException {
        JSONObject result=new JSONObject();
        for(Map.Entry<String,Binding> e:map.entrySet()) { Binding b=e.getValue(); result.put(e.getKey(),new JSONObject().put("key",b.key).put("axis",b.axis).put("direction",b.direction)); }
        return result;
    }
    public String json() throws JSONException { return new JSONObject().put("version",1).put("deadZone",deadZone).put("sensitivity",sensitivity).put("buttons",encode(buttons)).put("axes",encode(axes)).toString(2); }
    public static ControllerProfile parse(String json) throws JSONException {
        JSONObject root=new JSONObject(json); if(root.getInt("version")!=1) throw new JSONException("Unsupported profile version");
        ControllerProfile p=defaults(); p.deadZone=root.optInt("deadZone",-1); p.sensitivity=root.optInt("sensitivity",-1);
        if(p.deadZone < -1 || p.deadZone>95 || p.sensitivity < -1 || p.sensitivity>200) throw new JSONException("Invalid calibration");
        decode(root.getJSONObject("buttons"),p.buttons,false); decode(root.getJSONObject("axes"),p.axes,true); return p;
    }
    private static void decode(JSONObject obj, Map<String,Binding> target, boolean axes) throws JSONException {
        for(String action:target.keySet()) {
            JSONObject b=obj.getJSONObject(action); int key=b.getInt("key"),axis=b.getInt("axis"),dir=b.getInt("direction");
            if(key < -1 || key>KeyEvent.getMaxKeyCode() || axis < -1 || axis>63 || (dir!=1 && dir!=-1) || (axes && key!=-1) || ((action.equals("Pause")||action.equals("Console"))&&axis!=-1)) throw new JSONException("Invalid binding: "+action);
            target.put(action,new Binding(key,axis,dir));
        }
    }
    public static float axisValue(MotionEvent event,int axis) {
        if(axis<0 || event.getDevice()==null) return 0;
        InputDevice.MotionRange r=event.getDevice().getMotionRange(axis,event.getSource());
        if(r==null && (axis==MotionEvent.AXIS_LTRIGGER||axis==MotionEvent.AXIS_RTRIGGER)) {
            axis=axis==MotionEvent.AXIS_LTRIGGER?MotionEvent.AXIS_BRAKE:MotionEvent.AXIS_GAS;
            r=event.getDevice().getMotionRange(axis,event.getSource());
        }
        if(r==null) return 0;
        float v=event.getAxisValue(axis);
        if(axis==MotionEvent.AXIS_LTRIGGER || axis==MotionEvent.AXIS_RTRIGGER || axis==MotionEvent.AXIS_BRAKE || axis==MotionEvent.AXIS_GAS) {
            float span=r.getMax()-r.getMin(); return span>0?Math.max(0,Math.min(1,(v-r.getMin())/span)):0;
        }
        float span=v<0?-r.getMin():r.getMax(); return span>0?Math.max(-1,Math.min(1,v/span)):0;
    }
}
