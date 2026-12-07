package com.acasia.calls;
import android.Manifest;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.*;
import android.speech.*;
import android.speech.tts.*;
import android.widget.*;
import androidx.core.content.ContextCompat;
import com.google.android.material.button.MaterialButton;
import java.util.*;

/** Shared, main-thread session. Exactly one active controller across both UI routes. */
final class CallSession implements RecognitionListener {
 private static CallSession current;
 private final Context context;
 private final CallMonitor monitor;
 private final String episode,source;
 private final SessionPolicy lifecycle=new SessionPolicy();
 private final CleanupStack cleanup=new CleanupStack();
 private final android.app.AppOpsManager.OnOpChangedListener permissions;
 private android.app.AppOpsManager appOps;
 private final Runnable finish;
 private final String callerName;
 private final Handler handler=new Handler(Looper.getMainLooper());
 private SpeechEngine recognizer;
 private ProgressBar waveform;
 private TextToSpeech tts;
 private TextView status;
 private boolean done,registered,announcementPending,owns;
 private AnnouncementEngine announcement;
 private long deadline;
 private final BroadcastReceiver stop=new BroadcastReceiver(){public void onReceive(Context c,Intent i){if(Intent.ACTION_SCREEN_OFF.equals(i.getAction())||Config.authorized(c,i))close();}};
 CallSession(Context context,String caller,Runnable finish){this.context=context;this.source=CallSessionManager.source(context);this.episode=CallSessionManager.id(context);this.callerName="WHATSAPP".equals(source)?WhatsAppCallProvider.caller():caller;this.finish=finish;monitor="WHATSAPP".equals(source)?WhatsAppCallProvider.monitor(context):new CallStateMonitor(context);permissions=(op,pkg)->{if(!done&&context.getPackageName().equals(pkg))handler.post(()->{if(!PermissionManager.has(context,Manifest.permission.RECORD_AUDIO)||(appOps!=null&&appOps.unsafeCheckOpNoThrow(android.app.AppOpsManager.OPSTR_RECORD_AUDIO,android.os.Process.myUid(),context.getPackageName())==android.app.AppOpsManager.MODE_IGNORED)||!verified(context))close();});};lifecycle.offer(episode);cleanup.add(()->{if(appOps!=null){try{appOps.stopWatchingMode(permissions);}finally{appOps=null;}}});cleanup.add(monitor::close);cleanup.add(()->handler.removeCallbacksAndMessages(null));cleanup.add(()->{if(registered){registered=false;context.unregisterReceiver(stop);}});cleanup.add(this::releaseTts);cleanup.add(this::releaseMic);}
 static boolean verified(Context c){return "WHATSAPP".equals(CallSessionManager.source(c))?WhatsAppCallProvider.ringing(c):SettingsRepository.cellular(c)&&CallStateMonitor.isRinging(c);}
 static void invalidate(){if(current!=null)current.close();}
 LinearLayout view(){LinearLayout l=new LinearLayout(context);l.setOrientation(LinearLayout.VERTICAL);int p=(int)(20*context.getResources().getDisplayMetrics().density);l.setPadding(p,p,p,p);
 status=new TextView(context);status.setTextSize(20);status.setText("Acasia · Offline processing\n"+("WHATSAPP".equals(source)?"WhatsApp "+(WhatsAppCallProvider.video()?"video":"voice")+" · ":"Cellular · ")+(callerName==null?"Unknown caller":callerName));l.addView(status);waveform=new ProgressBar(context,null,android.R.attr.progressBarStyleHorizontal);waveform.setMax(100);l.addView(waveform);
 for(String a:Commands.ACTIONS){MaterialButton button=new MaterialButton(context);button.setText(a.equals("SPEAKER")?"Answer on speaker":a);button.setEnabled(supported(a));button.setOnClickListener(v->dispatch(a));l.addView(button);}
 MaterialButton cancel=new MaterialButton(context);cancel.setText("Dismiss assistant");cancel.setOnClickListener(v->close());l.addView(cancel);return l;}
 private boolean supported(String a){if("WHATSAPP".equals(source))return WhatsAppCallProvider.available(a);String route=CallPolicy.route(SettingsRepository.mode(context),a,NativeCallController.available(context,a));return "NATIVE".equals(route)||("TASKER".equals(route)&&TaskerBridge.installed(context));}
 private boolean allowed(){return CallSessionManager.valid(context,episode)&&CallGate.allows(monitor.ringing(),current==this,done,SystemClock.elapsedRealtime(),deadline);}
 void start(){if(done||current==this)return;if(current!=null){done=true;finish.run();return;}if(!CallSessionManager.open(context,episode)){close();return;}owns=true;context.getSystemService(android.app.NotificationManager.class).cancel(CallSessionManager.NOTICE);current=this;lifecycle.open(episode);deadline=SystemClock.elapsedRealtime()+SettingsRepository.timeout(context)*1000L;try{appOps=context.getSystemService(android.app.AppOpsManager.class);appOps.startWatchingMode(android.app.AppOpsManager.OPSTR_RECORD_AUDIO,context.getPackageName(),permissions);appOps.startWatchingMode(android.app.AppOpsManager.OPSTR_READ_PHONE_STATE,context.getPackageName(),permissions);}catch(RuntimeException e){close();return;}DiagnosticsManager.set(context,"state","RINGING");
 if(!monitor.start(this::close)){close();return;}
 try{IntentFilter filter=new IntentFilter(Config.PREFIX+"STOP");filter.addAction(Intent.ACTION_SCREEN_OFF);ContextCompat.registerReceiver(context,stop,filter,ContextCompat.RECEIVER_EXPORTED);registered=true;}catch(RuntimeException e){close();return;}
 handler.postDelayed(this::close,SettingsRepository.timeout(context)*1000L);
 if(!allowed()){close();return;}
 if(context.checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){status.setText("Microphone permission missing • use buttons");return;}
 if(AnnouncementEngine.allowed(context,callerName))announce();else listen();}
 private Locale locale(){return Config.prefs(context).getInt("language",0)==2?Locale.forLanguageTag("hi-IN"):Locale.forLanguageTag("en-IN");}
 private void announce(){announcement=new AnnouncementEngine(context);try{if(!announcement.acquire(this::close)){announcement.close();announcement=null;listen();return;}}catch(RuntimeException e){releaseTts();listen();return;}lifecycle.state(SessionPolicy.State.ANNOUNCING);DiagnosticsManager.set(context,"state","ANNOUNCING");announcementPending=true;handler.postDelayed(this::endAnnouncement,4500);try{tts=new TextToSpeech(context,result->handler.post(()->{if(!announcementPending||!allowed())return;if(result!=TextToSpeech.SUCCESS){endAnnouncement();return;}try{
 Voice voice=null;Set<Voice> voices=tts.getVoices();if(voices!=null)for(Voice v:voices)if(!v.isNetworkConnectionRequired()&&(v.getFeatures()==null||!v.getFeatures().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED))&&v.getLocale().getLanguage().equals(AnnouncementEngine.locale(context,locale()).getLanguage())){voice=v;break;}
 if(voice==null||tts.setVoice(voice)!=TextToSpeech.SUCCESS){endAnnouncement();return;}
 tts.setOnUtteranceProgressListener(new UtteranceProgressListener(){public void onStart(String id){}public void onDone(String id){handler.post(()->endAnnouncement());}public void onError(String id){handler.post(()->endAnnouncement());}});
 String caller=callerName;if(caller==null||caller.trim().isEmpty()||caller.startsWith("%"))caller="unknown caller";caller=caller.substring(0,Math.min(caller.length(),100));String text=Config.prefs(context).getString("template","Incoming call from {caller}").replace("{caller}",caller);if(tts.speak(text,TextToSpeech.QUEUE_FLUSH,null,"caller")!=TextToSpeech.SUCCESS)endAnnouncement();
 }catch(RuntimeException e){endAnnouncement();}}));}catch(RuntimeException e){endAnnouncement();}}
 private void endAnnouncement(){if(!announcementPending)return;announcementPending=false;releaseTts();if(allowed())handler.postDelayed(()->{if(allowed())listen();else close();},300);else close();}
 private void releaseTts(){if(announcement!=null){try{announcement.close();}catch(RuntimeException ignored){}announcement=null;}if(tts!=null){TextToSpeech old=tts;tts=null;try{old.stop();}catch(RuntimeException ignored){}try{old.shutdown();}catch(RuntimeException ignored){}}}
 private void listen(){if(!allowed()){close();return;}try{if(!SpeechRecognizer.isOnDeviceRecognitionAvailable(context)){status.setText("Offline recognizer unavailable • use buttons");return;}recognizer=new OnDeviceSpeechEngine(context,this);Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);i.putExtra(RecognizerIntent.EXTRA_LANGUAGE,locale().toLanguageTag());i.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true);i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,3);
 if(Build.VERSION.SDK_INT>=34&&Config.prefs(context).getInt("language",0)==0){i.putExtra(RecognizerIntent.EXTRA_ENABLE_LANGUAGE_SWITCH,RecognizerIntent.LANGUAGE_SWITCH_BALANCED);i.putStringArrayListExtra(RecognizerIntent.EXTRA_LANGUAGE_SWITCH_ALLOWED_LANGUAGES,new ArrayList<>(Arrays.asList("en-IN","hi-IN")));}
 status.setText("Acasia • Listening offline\nSay a command or tap an action");lifecycle.state(SessionPolicy.State.LISTENING);DiagnosticsManager.set(context,"state","LISTENING");DiagnosticsManager.set(context,"microphone","Active");recognizer.start(i);}catch(RuntimeException e){releaseMic();DiagnosticsManager.set(context,"error","On-device speech unavailable");status.setText("Speech unavailable • use buttons");}}
 private void releaseMic(){if(recognizer!=null){SpeechEngine r=recognizer;recognizer=null;try{r.close();}catch(RuntimeException ignored){}DiagnosticsManager.set(context,"microphone","Off");if(waveform!=null)waveform.setProgress(0);}}
 private void dispatch(String action){
  if(!allowed()){close();return;}
  if(!supported(action)){releaseMic();status.setText("Action unavailable in this mode · use Phone");return;}
  if(!CallSessionManager.execute(context,episode)||!lifecycle.execute(episode)){close();return;}
  done=true;releaseMic();releaseTts();boolean ringing=monitor.ringing();releaseResources();
  if(ringing){String outcome;
   if("WHATSAPP".equals(source))outcome=WhatsAppCallProvider.execute(context,action);
   else if("TASKER".equals(CallPolicy.route(SettingsRepository.mode(context),action,NativeCallController.available(context,action))))outcome=TaskerBridge.dispatch(context,action)?"Tasker action requested":"Tasker unavailable";
   else outcome=NativeCallController.execute(context,action);
   DiagnosticsManager.set(context,"command",action);DiagnosticsManager.set(context,"error",outcome);Toast.makeText(context,outcome,Toast.LENGTH_LONG).show();
  }
  finish.run();
 }
 void close(){if(done)return;done=true;releaseResources();finish.run();}
 void dispose(){if(done)return;done=true;releaseResources();}
 private void releaseResources(){
  if(!owns){handler.removeCallbacksAndMessages(null);return;}
  lifecycle.cleanup();announcementPending=false;
  cleanup.close();
  if(current==this)current=null;
  CallSessionManager.closed(context,episode);
  DiagnosticsManager.set(context,"microphone","Off");DiagnosticsManager.set(context,"state","IDLE");
 }

 @Override public void onResults(Bundle b){if(!allowed()){close();return;}if(recognizer==null)return;releaseMic();ArrayList<String> r=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);String action=Commands.recognized(r,b.getFloatArray(SpeechRecognizer.CONFIDENCE_SCORES),Config.aliases(context));if(!action.equals("NONE")){status.setText("Recognized: "+action);dispatch(action);}else status.setText("Uncertain or ambiguous command · use buttons");}
 @Override public void onError(int error){if(done||recognizer==null)return;releaseMic();if(!allowed())close();else {DiagnosticsManager.set(context,"error","Offline speech error "+error);status.setText("Offline speech error "+error+" • use buttons");}}
 public void onReadyForSpeech(Bundle b){} public void onBeginningOfSpeech(){} public void onRmsChanged(float f){if(!done&&recognizer!=null&&waveform!=null)waveform.setProgress(Math.max(0,Math.min(100,(int)((f+2)*8))));} public void onBufferReceived(byte[] b){} public void onEndOfSpeech(){} public void onPartialResults(Bundle b){} public void onEvent(int t,Bundle b){}
}
