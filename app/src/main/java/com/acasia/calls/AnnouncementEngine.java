package com.acasia.calls;
import android.content.Context;
import android.media.*;
import java.util.Locale;

final class AnnouncementEngine implements AutoCloseable {
    private final AudioManager audio;
    private AudioFocusRequest request;
    AnnouncementEngine(Context c){audio=c.getSystemService(AudioManager.class);}
    static Locale locale(Context c,Locale fallback){String tag=Config.prefs(c).getString("announcement_language","match");return "match".equals(tag)?fallback:Locale.forLanguageTag(tag);}
    static boolean allowed(Context c,String caller){
        if(!Config.prefs(c).getBoolean("announce",false))return false;
        for(String name:Config.prefs(c).getString("announcement_exclusions","").split("[,\\n]"))if(!name.trim().isEmpty()&&name.trim().equalsIgnoreCase(caller))return false;
        if(!Config.prefs(c).getBoolean("headphones_only",false))return true;
        for(AudioDeviceInfo d:c.getSystemService(AudioManager.class).getDevices(AudioManager.GET_DEVICES_OUTPUTS)){
            int t=d.getType();if(t==AudioDeviceInfo.TYPE_WIRED_HEADPHONES||t==AudioDeviceInfo.TYPE_WIRED_HEADSET||t==AudioDeviceInfo.TYPE_BLUETOOTH_A2DP||t==AudioDeviceInfo.TYPE_BLUETOOTH_SCO||t==AudioDeviceInfo.TYPE_USB_HEADSET||t==AudioDeviceInfo.TYPE_BLE_HEADSET)return true;
        }
        return false;
    }
    boolean acquire(Runnable lost){
        request=new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK).setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANT).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()).setOnAudioFocusChangeListener(change->{if(change<0)lost.run();}).build();
        return audio.requestAudioFocus(request)==AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
    }
    public void close(){if(request!=null){AudioFocusRequest old=request;request=null;audio.abandonAudioFocusRequest(old);}}
}
