package com.acasia.calls;
import android.Manifest;
import android.content.*;
import android.os.*;
import android.provider.Settings;
import android.net.Uri;
import android.speech.*;
import android.service.voice.VoiceInteractionService;
import android.view.*;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.view.*;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.color.DynamicColors;
import java.util.*;

public class SettingsActivity extends AppCompatActivity {
 private LinearLayout root,section;
 private TextView diagnostics;
 private SpeechRecognizer probe;
 private final rikka.shizuku.Shizuku.OnRequestPermissionResultListener shizukuPermission=(code,result)->{if(code==42){DiagnosticsManager.set(this,"shizuku",result==android.content.pm.PackageManager.PERMISSION_GRANTED?"Authorized":"Authorization declined");refreshDiagnostics();}};
 private final rikka.shizuku.Shizuku.OnBinderReceivedListener shizukuReady=()->runOnUiThread(this::refreshDiagnostics);
 private int dp(int n){return (int)(n*getResources().getDisplayMetrics().density);}
 private void group(String title){MaterialCardView card=new MaterialCardView(this);LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.setMargins(0,dp(8),0,dp(8));card.setLayoutParams(cp);card.setRadius(dp(24));section=new LinearLayout(this);section.setOrientation(LinearLayout.VERTICAL);section.setPadding(dp(20),dp(16),dp(20),dp(16));card.addView(section);root.addView(card);TextView h=label(title);h.setTextSize(22);}
 private TextView label(String s){TextView t=new TextView(this);t.setText(s);t.setTextSize(15);t.setPadding(0,dp(6),0,dp(6));section.addView(t);return t;}
 private void button(String s,View.OnClickListener listener){MaterialButton b=new MaterialButton(this);b.setText(s);b.setOnClickListener(listener);section.addView(b,new LinearLayout.LayoutParams(-1,-2));}
 private SwitchCompat toggle(String title,String key,boolean fallback){SwitchCompat s=new SwitchCompat(this);s.setText(title);s.setChecked(Config.prefs(this).getBoolean(key,fallback));s.setOnCheckedChangeListener((b,on)->{Config.prefs(this).edit().putBoolean(key,on).apply();CallSession.invalidate();});section.addView(s);return s;}
 private EditText field(String title,String value){label(title);EditText e=new EditText(this);e.setText(value);e.setSingleLine(false);section.addView(e);return e;}
 private Spinner choice(String title,String[] values,int selected){label(title);Spinner s=new Spinner(this);s.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,values));s.setSelection(Math.max(0,Math.min(selected,values.length-1)));section.addView(s);return s;}
 private void open(String action){try{startActivity(new Intent(action));}catch(RuntimeException e){Toast.makeText(this,"Settings unavailable",Toast.LENGTH_SHORT).show();}}
 @Override public void onCreate(Bundle state){DynamicColors.applyToActivityIfAvailable(this);super.onCreate(state);rikka.shizuku.Shizuku.addRequestPermissionResultListener(shizukuPermission);rikka.shizuku.Shizuku.addBinderReceivedListenerSticky(shizukuReady);
  ScrollView scroll=new ScrollView(this);root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(16),dp(16),dp(16),dp(16));scroll.addView(root);setContentView(AppNavigation.wrap(this,scroll,"SETTINGS"));
  ViewCompat.setOnApplyWindowInsetsListener(scroll,(v,insets)->{androidx.core.graphics.Insets bars=insets.getInsets(WindowInsetsCompat.Type.systemBars());v.setPadding(bars.left,bars.top,bars.right,bars.bottom);return insets;});
  var prefs=Config.prefs(this);
  group("Settings");label("Offline call assistant\nGoogle Phone stays your dialer. No audio is stored. Microphone off while idle.");
  group("General");toggle("Enable Acasia","enabled",true);
  String[] modes={"NATIVE","TASKER","HYBRID"};Spinner mode=choice("Automation mode",new String[]{"Native Android","Tasker","Hybrid"},Arrays.asList(modes).indexOf(SettingsRepository.mode(this)));
  button("Save automation mode",v->{CallSession.invalidate();prefs.edit().putString("mode",modes[mode.getSelectedItemPosition()]).apply();Toast.makeText(this,"Mode saved",Toast.LENGTH_SHORT).show();});
  label("Native answer/decline use Android's legacy APIs. Speaker and silence require Tasker support. Hybrid falls back only before an action is attempted.");
  button("Grant call and microphone permissions",v->requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO,Manifest.permission.READ_PHONE_STATE,Manifest.permission.ANSWER_PHONE_CALLS},1));
  button("Enable assistant notifications",v->{if(Build.VERSION.SDK_INT>=33)requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},2);else open(Settings.ACTION_APP_NOTIFICATION_SETTINGS);});
  button("Select default digital assistant",v->open(Settings.ACTION_VOICE_INPUT_SETTINGS));
  label("Select Acasia for automatic system assistant windows. Android can restrict display while locked. Without this role, use the incoming notification. Display-over-apps permission enables the persistent call overlay. Android may hide it on protected screens. A microphone foreground service runs only for the bounded incoming session.");
  button("Allow overlay above Phone",v->startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName()))));
  group("Optional Shizuku assistance");label("Authorize Acasia to grant only its required call permissions and help launch the restricted call panel while locked. Your PIN stays enabled; no general shell access is exposed.");button("Authorize Acasia in Shizuku",v->ShizukuBridge.request(this));button("Grant required Acasia permissions via Shizuku",v->ShizukuBridge.grant(this));toggle("Use authorized Shizuku for locked call launching","shizuku_launch",true);
  group("Testing · no second phone needed");label("Use the built-in simulated call screen to preview the overlay, try optional offline microphone recognition, and simulate answer, decline, missed calls and duplicate events. No real call controls are used.");button("Open call test lab",v->AppNavigation.open(this,TestCallActivity.class));
  group("Supported applications");toggle("Cellular calls","cellular",true);toggle("WhatsApp calls · experimental","whatsapp",false);
  label("Notification access is optional, and needed only for WhatsApp. Acasia examines only WhatsApp incoming CallStyle metadata and its provided actions. Messages and unrelated apps are ignored. Notification access itself is a broad Android permission.");
  button("Configure notification access",v->open(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
  group("Voice recognition");button("Set up or check my voice profile",v->AppNavigation.open(this,VoiceProfileActivity.class));label("Say Answer, utha le, call kaat do or another configured phrase directly. Optional voice matching uses the same microphone audio as Android offline recognition. Exact unambiguous commands act once; no repeat confirmation or wake phrase is required.");Spinner language=choice("Command language",new String[]{"Hinglish / automatic English–Hindi","English (India)","Hindi (India)"},prefs.getInt("language",0));
  toggle("Optional wake phrase: require Acasia before commands","wake_required",false);label("Off by default: direct words such as Answer and utha le work without saying Acasia or assistant. Exact configured phrases only. An exact unambiguous command can act even when recognition confidence is unavailable. Voice-profile setup is optional; it is not a guarantee against noise, other speakers or recordings.");
  label("Engine: Android on-device only. No cloud fallback. Hinglish switching depends on installed offline models and recognizer support.");
  EditText timeout=field("Session timeout · 5–30 seconds",Integer.toString(SettingsRepository.timeout(this)));timeout.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
  button("Save voice settings",v->{try{int sec=Integer.parseInt(timeout.getText().toString());if(sec<5||sec>30)throw new NumberFormatException();CallSession.invalidate();prefs.edit().putInt("language",language.getSelectedItemPosition()).putInt("timeout",sec).apply();Toast.makeText(this,"Voice settings saved",Toast.LENGTH_SHORT).show();}catch(NumberFormatException e){timeout.setError("Enter 5–30");}});
  button("Check installed offline languages",v->checkModels());
  button("Open system voice settings",v->open(Settings.ACTION_VOICE_INPUT_SETTINGS));
  if((getApplicationInfo().flags&android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE)!=0){
   String[] values={"auto","shared","standard"};Spinner engine=choice("Debug engine comparison · matching off only",new String[]{"Automatic · current then fallback","Current supplied-audio · no fallback","Standard on-device recognizer"},Math.max(0,Arrays.asList(values).indexOf(prefs.getString("debug_speech_engine","auto"))));
   label("Compare in Voice lab before real calls. An enabled voice profile always uses shared audio; this switch cannot bypass it. The automatic default is unchanged.");
   button("Save debug engine",v->{CallSession.invalidate();prefs.edit().putString("debug_speech_engine",values[engine.getSelectedItemPosition()]).apply();Toast.makeText(this,"Debug engine saved",Toast.LENGTH_SHORT).show();});
  }

  group("Custom commands");EditText[] aliases=new EditText[4];String[] saved=Config.aliases(this);for(int i=0;i<4;i++)aliases[i]=field(Commands.ACTIONS[i]+" · comma separated; edit or delete phrases",saved[i]);
  button("Save command phrases",v->{CallSession.invalidate();var edit=prefs.edit();for(int i=0;i<4;i++)edit.putString(Commands.ACTIONS[i],aliases[i].getText().toString());edit.apply();Toast.makeText(this,"Commands saved",Toast.LENGTH_SHORT).show();});
  button("Reset command phrases",v->{CallSession.invalidate();var edit=prefs.edit();for(int i=0;i<4;i++){edit.remove(Commands.ACTIONS[i]);aliases[i].setText(Commands.DEFAULTS[i]);}edit.apply();});
  EditText sample=field("Test a phrase · no microphone or call action","");button("Test phrase",v->{VoiceCommandPolicy.Decision match=VoiceCommandPolicy.evaluate(Collections.singletonList(sample.getText().toString()),new float[]{1},Config.aliases(this),Config.prefs(this).getBoolean("wake_required",false));Toast.makeText(this,match.action+" · "+(match.reason==VoiceCommandPolicy.Reason.ACCEPTED?"Text matches; speech confidence is not tested":VoiceCommandPolicy.message(match.reason)),Toast.LENGTH_LONG).show();});
  group("Caller announcements");toggle("Announce callers with installed offline voice","announce",false);toggle("Headphones only","headphones_only",false);
  EditText template=field("Template · include {caller}",prefs.getString("template","Incoming call from {caller}"));
  String[] tags={"match","en-IN","hi-IN"};Spinner announcement=choice("Announcement language",new String[]{"Match recognition","English (India)","Hindi (India)"},Arrays.asList(tags).indexOf(prefs.getString("announcement_language","match")));
  EditText exclusions=field("Do not announce these caller names · comma separated",prefs.getString("announcement_exclusions",""));
  label("Names are available from Tasker or supported WhatsApp metadata. Native cellular calls use Unknown caller; no call-log or contacts permission is requested.");
  button("Save announcements",v->{prefs.edit().putString("template",template.getText().toString()).putString("announcement_language",tags[announcement.getSelectedItemPosition()]).putString("announcement_exclusions",exclusions.getText().toString()).apply();Toast.makeText(this,"Announcements saved",Toast.LENGTH_SHORT).show();});
  group("Privacy");label("Local-only processing · no INTERNET permission\nNo recordings, caller history, phone numbers, raw speech transcripts or private notifications are saved. Diagnostics retain the last 20 call/test episodes as bounded technical metadata, plus latest status. No caller identity or speech content is included.");button("Clear local diagnostics",v->{DiagnosticsManager.clear(this);refreshDiagnostics();});
  group("Optional Tasker bridge");label("Keep your existing authenticated v0.3 profiles. Choose Tasker or Hybrid mode. Use Native mode if you do not have Tasker.");button("Copy private Tasker pairing token",v->{((ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Acasia token",Config.token(this)));Toast.makeText(this,"Copied; keep private and clear after pairing",Toast.LENGTH_LONG).show();});
  group("About Acasia");label("Version 0.4.5 · experimental debug build\nOpen source · MIT licensed");button("Project and source code",v->{try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/Advik274/Acasia")));}catch(RuntimeException e){Toast.makeText(this,"Open github.com/Advik274/Acasia",Toast.LENGTH_LONG).show();}});
  group("Diagnostics");button("View recent call diagnostics",v->AppNavigation.open(this,DiagnosticsActivity.class));diagnostics=label("");button("Refresh diagnostics",v->{CellularCallProvider.event(this);refreshDiagnostics();});refreshDiagnostics();
 }
 private void checkModels(){
  if(!SpeechRecognizer.isOnDeviceRecognitionAvailable(this)){Toast.makeText(this,"No on-device recognizer available",Toast.LENGTH_LONG).show();return;}
  if(Build.VERSION.SDK_INT<33){Toast.makeText(this,"Recognizer exists; installed-language query requires Android 13",Toast.LENGTH_LONG).show();return;}
  releaseProbe();try{probe=SpeechRecognizer.createOnDeviceSpeechRecognizer(this);Intent request=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE,"hi-IN");probe.checkRecognitionSupport(request,getMainExecutor(),new RecognitionSupportCallback(){public void onSupportResult(RecognitionSupport s){Toast.makeText(SettingsActivity.this,"Installed offline: "+s.getInstalledOnDeviceLanguages(),Toast.LENGTH_LONG).show();releaseProbe();}public void onError(int code){Toast.makeText(SettingsActivity.this,"Model query unavailable: "+code,Toast.LENGTH_LONG).show();releaseProbe();}});}catch(RuntimeException e){releaseProbe();Toast.makeText(this,"Offline model query failed",Toast.LENGTH_LONG).show();}
 }
 private void releaseProbe(){if(probe!=null){SpeechRecognizer old=probe;probe=null;old.destroy();}}
 private void refreshDiagnostics(){if(diagnostics==null)return;StringBuilder b=new StringBuilder();for(String permission:new String[]{Manifest.permission.READ_PHONE_STATE,Manifest.permission.ANSWER_PHONE_CALLS,Manifest.permission.RECORD_AUDIO})b.append(permission.substring(permission.lastIndexOf('.')+1)).append(": ").append(PermissionManager.has(this,permission)?"granted":"missing").append('\n');b.append("Shizuku: ").append(ShizukuBridge.status()).append("\n");b.append("Selected assistant: ").append(VoiceInteractionService.isActiveService(this,new ComponentName(this,AcasiaAssistantService.class))).append("\nTasker installed: ").append(TaskerBridge.installed(this)).append("\nOn-device recognizer: ").append(SpeechRecognizer.isOnDeviceRecognitionAvailable(this));for(String key:new String[]{"event","state","command","error","microphone","overlay","cleanup","keyguard","capture","engine","source_check","audio_processing","speech","speaker","shizuku"})b.append('\n').append(key).append(": ").append(DiagnosticsManager.get(this,key));diagnostics.setText(b.toString());}
 @Override protected void onResume(){super.onResume();CellularCallProvider.event(this);refreshDiagnostics();}
 @Override protected void onDestroy(){rikka.shizuku.Shizuku.removeRequestPermissionResultListener(shizukuPermission);rikka.shizuku.Shizuku.removeBinderReceivedListener(shizukuReady);super.onDestroy();}
 @Override protected void onStop(){releaseProbe();super.onStop();}
}
