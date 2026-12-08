package com.acasia.calls;

import android.Manifest;
import android.os.Bundle;
import android.view.WindowManager;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.color.DynamicColors;
import java.util.*;

/** Explicit local enrollment with three consistent samples and a held-out fourth check. */
public final class VoiceProfileActivity extends AppCompatActivity {
    private VoiceEnrollmentState enrollment;
    private List<float[]> samples;
    private VoiceEnrollment recording;
    private TextView status,prompt,meter;
    private MaterialButton record,enable,different;
    private boolean checking,visible;
    private com.google.android.material.progressindicator.LinearProgressIndicator progress;
    private com.google.android.material.progressindicator.LinearProgressIndicator audioLevel;
    private int generation;
    @Override public void onCreate(Bundle state){
        DynamicColors.applyToActivityIfAvailable(this);super.onCreate(state);
        enrollment=new ViewModelProvider(this).get(VoiceEnrollmentState.class);samples=enrollment.samples;
        LinearLayout root=ScreenUi.column(this);setContentView(AppNavigation.focused(this,ScreenUi.scroll(this,root)));ScreenUi.button(root,"‹ Back",true,this::finish);
        label(root,"Your voice · experimental",24);
        label(root,"Optional, on-device speaker matching for direct English/Hindi call commands. It can reject other voices, but may also miss yours in noise. Similar or recorded voices can match. This does not unlock your phone.",16);
        label(root,"Record three short samples, then a fourth check. Read in your normal voice; tap Finish when done, or recording stops at eight seconds. Audio is discarded. Only a voice fingerprint is saved privately. Leaving pauses the current sample and keeps completed samples in memory until you close setup.",16);
        LinearLayout captureCard=ScreenUi.card(root);progress=new com.google.android.material.progressindicator.LinearProgressIndicator(this);progress.setMax(4);captureCard.addView(progress);status=label(captureCard,"",17);prompt=label(captureCard,"",20);
        LinearLayout manage=ScreenUi.column(this);manage.setVisibility(android.view.View.GONE);
        meter=label(captureCard,"Microphone off",15);audioLevel=new com.google.android.material.progressindicator.LinearProgressIndicator(this);audioLevel.setMax(100);captureCard.addView(audioLevel);
        record=button(captureCard,"Record sample",()->{if(recording!=null){recording.finish();record.setEnabled(false);show("Finishing this sample…");}else begin(false);});
        different=button(captureCard,"Different phrase",()->{enrollment.differentPhrase();updatePrompt();});
        button(manage,"Check my saved voice · no call action",()->begin(true));
        button(captureCard,"Start enrollment again",()->{reset();show("Ready for a new profile. Existing saved profile stays until all four samples pass.");});
        enable=button(root,"Use my voice profile for direct commands",()->{
            if(android.os.Build.VERSION.SDK_INT<33){show("Voice matching during calls requires Android 13 or newer.");return;}if(VoiceProfileStore.load(this)==null){show("Record a profile first.");return;}
            CallSession.invalidate();Config.prefs(this).edit().remove("voice_engine").putBoolean("wake_required",false).putBoolean("owner_voice",true).apply();show("Voice matching enabled. Say Answer, utha le or call kaat do directly during a call/test.");
        });
        button(manage,"Turn off voice matching",()->{CallSession.invalidate();Config.prefs(this).edit().putBoolean("owner_voice",false).apply();show("Voice matching off. Direct configured commands still work with Android offline recognition.");});
        button(manage,"Delete saved voice profile",()->{reset();CallSession.invalidate();VoiceProfileStore.delete(this);show("Voice profile deleted; matching disabled.");});
        label(root,"No wake phrase is needed. Use Answer, utha le, call kaat do, Decline or your saved aliases. English/Hindi recognition depends on installed offline language models. Voice matching requires Android 13+ and a compatible supplied-audio recognizer; unsupported input fails closed. Short words give less speaker evidence and may be rejected when voice matching is enabled. Similar or replayed voices can match; keep manual buttons available.",15);
        ScreenUi.button(root,"Manage saved voice",true,()->manage.setVisibility(manage.getVisibility()==android.view.View.VISIBLE?android.view.View.GONE:android.view.View.VISIBLE));root.addView(manage);
        updatePrompt();show(samples.isEmpty()?(VoiceProfileStore.load(this)==null?"No voice profile saved.":"A voice profile is saved on this device."):samples.size()+" completed samples kept. Continue with the next phrase.");
    }
    private TextView label(LinearLayout root,String text,int size){TextView t=new TextView(this);t.setText(text);t.setTextSize(size);t.setPadding(0,16,0,16);root.addView(t);return t;}
    private MaterialButton button(LinearLayout root,String title,Runnable action){MaterialButton b=new MaterialButton(this);b.setText(title);b.setOnClickListener(v->action.run());root.addView(b);return b;}
    private void updatePrompt(){if(progress!=null)progress.setProgressCompat(samples.size(),true);prompt.setText("Sample "+(samples.size()+1)+" of 4 · read the whole phrase:\n\n“"+enrollment.prompt()+"”");record.setText(samples.size()==3?"Record final check and save profile":"Record sample "+(samples.size()+1));}
    private void show(String message){status.setText(message);enable.setEnabled(VoiceProfileStore.load(this)!=null);}
    private void begin(boolean check){
        if(recording!=null)return;
        if(!PermissionManager.has(this,Manifest.permission.RECORD_AUDIO)||!PermissionManager.has(this,Manifest.permission.READ_PHONE_STATE)){requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO,Manifest.permission.READ_PHONE_STATE},14);show("Grant permissions, then tap Record again.");return;}
        if(!CellularCallProvider.snapshot(this).idle()||CallSession.verified(this)){show("End active calls and call tests before recording.");return;}
        if(check&&VoiceProfileStore.load(this)==null){show("Record a profile first.");return;}
        checking=check;int attempt=++generation;
        show("Preparing the local voice model. Wait for Listening, then read the phrase.");record.setEnabled(false);different.setEnabled(false);getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        recording=new VoiceEnrollment(this,(embedding,error)->{
            if(attempt!=generation||!visible){if(embedding!=null)Arrays.fill(embedding,0);return;}
            recording=null;record.setEnabled(true);different.setEnabled(true);updatePrompt();meter.setText("Microphone off");audioLevel.setProgressCompat(0,false);getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            try{
                if(error!=null){show(error);return;}
                if(checking){show(VoiceProfilePolicy.matches(VoiceProfileStore.load(this),embedding)?"Saved voice matched this sample. This is not a noise or security guarantee.":"Voice did not match. Try a quiet room or record your profile again.");return;}
                if(samples.size()<3){
                    if(samples.stream().anyMatch(sample->!VoiceProfilePolicy.matches(sample,embedding))){show("Samples did not match consistently. Repeat this sample in a quiet room.");return;}
                    samples.add(embedding.clone());show("Sample accepted. Tap Record for the next phrase.");updatePrompt();
                }else{
                    float[] average=VoiceProfilePolicy.average(samples);
                    try{
                        if(average==null||!VoiceProfilePolicy.matches(average,embedding)){show("Final check did not match. Repeat it or start enrollment again.");return;}
                        VoiceProfileStore.save(this,average);reset();progress.setProgressCompat(4,true);prompt.setText("Your voice profile is saved on this device.");show("Profile saved locally. Tap Use my profile to enable matching for direct commands.");
                    }finally{if(average!=null)Arrays.fill(average,0);}
                }
            }catch(java.io.IOException e){show("Could not save the profile. Existing profile was preserved; try again.");}
            finally{if(embedding!=null)Arrays.fill(embedding,0);}
        },(seconds,rms,peak)->{
            if(attempt!=generation||!visible)return;
            record.setEnabled(true);record.setText("Finish sample");
            int level=(int)Math.max(0,Math.min(100,(20*Math.log10(rms+1e-8)+60)*2));audioLevel.setProgressCompat(level,false);
            meter.setText(String.format(Locale.ROOT,"Listening · %.1f / 8 s · %s",seconds,peak>.98f?"Too loud — move back":rms>VoiceProfilePolicy.AUDIO_FLOOR?"Audio detected":"Quiet / waiting for speech"));
            status.setText("Read the phrase naturally, then tap Finish. You do not need to shout.");
        });
        try{recording.start();}catch(RuntimeException e){recording.close();recording=null;record.setEnabled(true);different.setEnabled(true);updatePrompt();getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);show("Another voice operation is active. Try again shortly.");}
    }
    private boolean stopSample(){generation++;boolean interrupted=recording!=null;if(recording!=null){recording.close();recording=null;}getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);if(record!=null){record.setEnabled(true);different.setEnabled(true);updatePrompt();meter.setText("Microphone off");audioLevel.setProgressCompat(0,false);}return interrupted;}
    private void reset(){stopSample();enrollment.reset();updatePrompt();}
    @Override protected void onResume(){super.onResume();visible=true;}
    @Override protected void onPause(){visible=false;if(stopSample())show("Recording paused. Completed samples are kept; retry this phrase when ready.");super.onPause();}
    @Override protected void onDestroy(){stopSample();super.onDestroy();}
}
