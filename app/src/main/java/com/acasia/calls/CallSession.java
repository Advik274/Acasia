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
 private final VoiceConfirmation voiceConfirmation=new VoiceConfirmation();
 private final android.app.AppOpsManager.OnOpChangedListener permissions;
 private android.app.AppOpsManager appOps;
 private final Runnable finish;
 private final String callerName;
 private final Handler handler=new Handler(Looper.getMainLooper());
 interface SpeechFactory {SpeechEngine create(Context context,RecognitionListener listener,boolean owner);}
 private final SpeechFactory speechFactory;
 private SpeechEngine recognizer;
 private VoiceLevelView waveform;
 private MaterialButton retry;
 private TextToSpeech tts;
 private TextView status;
 private boolean done,registered,announcementPending,owns,executing,confirmationListening,audioSignal;
 private AnnouncementEngine announcement;
 private long deadline;
 private int automaticRetries;
 private boolean legacySpeech;
 private final BroadcastReceiver stop=new BroadcastReceiver(){public void onReceive(Context c,Intent i){if(Intent.ACTION_SCREEN_OFF.equals(i.getAction())||Config.authorized(c,i))close();}};
 CallSession(Context context,String caller,Runnable finish){this(context,caller,finish,null);}
 CallSession(Context context,String caller,Runnable finish,SpeechFactory factory){this.speechFactory=factory;this.context=context;this.source=CallSessionManager.source(context);this.episode=CallSessionManager.id(context);this.callerName="WHATSAPP".equals(source)?WhatsAppCallProvider.caller():caller;this.finish=finish;monitor="TEST".equals(source)?TestCallProvider.monitor():"WHATSAPP".equals(source)?WhatsAppCallProvider.monitor(context):new CallStateMonitor(context);permissions=(op,pkg)->{if(!done&&context.getPackageName().equals(pkg))handler.post(()->{if(!PermissionManager.has(context,Manifest.permission.RECORD_AUDIO)||(appOps!=null&&appOps.unsafeCheckOpNoThrow(android.app.AppOpsManager.OPSTR_RECORD_AUDIO,android.os.Process.myUid(),context.getPackageName())==android.app.AppOpsManager.MODE_IGNORED)||!verified(context))close();});};lifecycle.offer(episode);cleanup.add(()->{if(appOps!=null){try{appOps.stopWatchingMode(permissions);}finally{appOps=null;}}});cleanup.add(monitor::close);cleanup.add(()->handler.removeCallbacksAndMessages(null));cleanup.add(()->{if(registered){registered=false;context.unregisterReceiver(stop);}});cleanup.add(this::releaseTts);cleanup.add(this::releaseMic);}
 static boolean verified(Context c){String source=CallSessionManager.source(c);return "TEST".equals(source)?TestCallProvider.ringing():"WHATSAPP".equals(source)?WhatsAppCallProvider.ringing(c):"CELLULAR".equals(source)&&SettingsRepository.cellular(c)&&CallStateMonitor.isRinging(c);}
 static void invalidate(){if(current!=null)current.close();}
 LinearLayout view(){return view(false);}
 LinearLayout view(boolean compact){
  LinearLayout l=new LinearLayout(context);l.setOrientation(LinearLayout.VERTICAL);int padding=dp(16);l.setPadding(padding,padding,padding,padding);
  if(!compact){TextView header=new TextView(context);header.setText("TEST".equals(source)?"Acasia · TEST CALL · no real controls":"Acasia · Incoming call");header.setTextSize(16);l.addView(header);}
  status=new TextView(context);status.setTextSize(16);status.setText("Preparing offline assistant");status.setGravity(android.view.Gravity.CENTER);l.addView(status);
  waveform=new VoiceLevelView(context);l.addView(waveform,new LinearLayout.LayoutParams(-1,dp(48)));
  TextView hint=new TextView(context);hint.setText(Config.prefs(context).getBoolean("wake_required",false)?"Say Acasia answer / Acasia call kaat do - on device":"Say Answer / utha le / call kaat do - on device");hint.setGravity(android.view.Gravity.CENTER);hint.setTextSize(12);l.addView(hint);
  LinearLayout row=null;int index=0;
  if(!compact)for(String a:Commands.ACTIONS){
   if(!supported(a))continue;
   if(index++%2==0){row=new LinearLayout(context);row.setOrientation(LinearLayout.HORIZONTAL);l.addView(row);}
   MaterialButton button=new MaterialButton(context);button.setText("SPEAKER".equals(a)?"Speaker":a);button.setTextSize(12);button.setOnClickListener(v->{if("TEST".equals(source))TestTrace.decision(a,"Manual test button");dispatch(a);});row.addView(button,new LinearLayout.LayoutParams(0,dp(48),1));
  }
  LinearLayout footer=new LinearLayout(context);footer.setOrientation(LinearLayout.HORIZONTAL);l.addView(footer);
  retry=new MaterialButton(context);retry.setText("Listen again");retry.setEnabled(false);retry.setOnClickListener(v->{if(allowed()&&recognizer==null&&(!"TEST".equals(source)||TestCallProvider.microphone())){voiceConfirmation.reset();automaticRetries=0;listen();}});footer.addView(retry,new LinearLayout.LayoutParams(0,dp(48),1));
  MaterialButton dismiss=new MaterialButton(context);dismiss.setText("Dismiss");dismiss.setOnClickListener(v->close());footer.addView(dismiss,new LinearLayout.LayoutParams(0,dp(48),1));
  return l;
 }
 private int dp(int n){return Math.round(n*context.getResources().getDisplayMetrics().density);}

 private boolean supported(String a){if("TEST".equals(source))return true;if("WHATSAPP".equals(source))return WhatsAppCallProvider.available(a);String route=CallPolicy.route(SettingsRepository.mode(context),a,NativeCallController.available(context,a));return "NATIVE".equals(route)||("TASKER".equals(route)&&TaskerBridge.installed(context));}
 private boolean allowed(){return CallSessionManager.valid(context,episode)&&CallGate.allows(monitor.ringing(),current==this,done,SystemClock.elapsedRealtime(),deadline);}
 void start(){if(done||current==this)return;if(current!=null){done=true;finish.run();return;}if(!CallSessionManager.open(context,episode)){close();return;}VoiceEnrollment.interrupt();owns=true;context.getSystemService(android.app.NotificationManager.class).cancel(CallSessionManager.NOTICE);current=this;lifecycle.open(episode);deadline=SystemClock.elapsedRealtime()+SettingsRepository.timeout(context)*1000L;try{appOps=context.getSystemService(android.app.AppOpsManager.class);appOps.startWatchingMode(android.app.AppOpsManager.OPSTR_RECORD_AUDIO,context.getPackageName(),permissions);appOps.startWatchingMode(android.app.AppOpsManager.OPSTR_READ_PHONE_STATE,context.getPackageName(),permissions);}catch(RuntimeException e){close();return;}DiagnosticsManager.set(context,"state","RINGING");
 if(!monitor.start(this::close)){close();return;}
 try{IntentFilter filter=new IntentFilter(Config.PREFIX+"STOP");filter.addAction(Intent.ACTION_SCREEN_OFF);ContextCompat.registerReceiver(context,stop,filter,ContextCompat.RECEIVER_EXPORTED);registered=true;}catch(RuntimeException e){close();return;}
 handler.postDelayed(this::close,SettingsRepository.timeout(context)*1000L);
 if(!allowed()){close();return;}
 if(context.checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){status.setText("Microphone permission missing • use buttons");return;}
 if("TEST".equals(source)&&!TestCallProvider.microphone()){status.setText("Overlay preview · microphone OFF");return;}if(AnnouncementEngine.allowed(context,callerName))announce();else listen();}
 private boolean profileMode(){return Config.prefs(context).getBoolean("owner_voice",false)||(Build.VERSION.SDK_INT>=33&&!legacySpeech);}
 private Locale locale(){return Config.prefs(context).getInt("language",0)==2?Locale.forLanguageTag("hi-IN"):Locale.forLanguageTag("en-IN");}
 private void announce(){announcement=new AnnouncementEngine(context);try{if(!announcement.acquire(this::close)){announcement.close();announcement=null;listen();return;}}catch(RuntimeException e){releaseTts();listen();return;}lifecycle.state(SessionPolicy.State.ANNOUNCING);DiagnosticsManager.set(context,"state","ANNOUNCING");announcementPending=true;handler.postDelayed(this::endAnnouncement,4500);try{tts=new TextToSpeech(context,result->handler.post(()->{if(!announcementPending||!allowed())return;if(result!=TextToSpeech.SUCCESS){endAnnouncement();return;}try{
 Voice voice=null;Set<Voice> voices=tts.getVoices();if(voices!=null)for(Voice v:voices)if(!v.isNetworkConnectionRequired()&&(v.getFeatures()==null||!v.getFeatures().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED))&&v.getLocale().getLanguage().equals(AnnouncementEngine.locale(context,locale()).getLanguage())){voice=v;break;}
 if(voice==null||tts.setVoice(voice)!=TextToSpeech.SUCCESS){endAnnouncement();return;}
 tts.setOnUtteranceProgressListener(new UtteranceProgressListener(){public void onStart(String id){}public void onDone(String id){handler.post(()->endAnnouncement());}public void onError(String id){handler.post(()->endAnnouncement());}});
 String caller=callerName;if(caller==null||caller.trim().isEmpty()||caller.startsWith("%"))caller="unknown caller";caller=caller.substring(0,Math.min(caller.length(),100));String text=Config.prefs(context).getString("template","Incoming call from {caller}").replace("{caller}",caller);if(tts.speak(text,TextToSpeech.QUEUE_FLUSH,null,"caller")!=TextToSpeech.SUCCESS)endAnnouncement();
 }catch(RuntimeException e){endAnnouncement();}}));}catch(RuntimeException e){endAnnouncement();}}
 private void endAnnouncement(){if(!announcementPending)return;announcementPending=false;releaseTts();if(allowed())handler.postDelayed(()->{if(allowed())listen();else close();},300);else close();}
 private void releaseTts(){if(announcement!=null){try{announcement.close();}catch(RuntimeException ignored){}announcement=null;}if(tts!=null){TextToSpeech old=tts;tts=null;try{old.stop();}catch(RuntimeException ignored){}try{old.shutdown();}catch(RuntimeException ignored){}}}
 private void listen(){listen(false);}
 private void listen(boolean confirmation){if(retry!=null)retry.setEnabled(false);if(!allowed()){close();return;}try{boolean profile=profileMode();boolean owner=Config.prefs(context).getBoolean("owner_voice",false);if(owner&&(Build.VERSION.SDK_INT<33||VoiceProfileStore.load(context)==null)){status.setText("Voice profile unavailable. Open voice setup or use buttons.");return;}if(!SpeechRecognizer.isOnDeviceRecognitionAvailable(context)){status.setText("Offline recognizer unavailable • use buttons");return;}recognizer=speechFactory!=null?speechFactory.create(context,this,owner):profile?new ProfileSpeechEngine(context,this,owner):new OnDeviceSpeechEngine(context,this);Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);i.putExtra(RecognizerIntent.EXTRA_LANGUAGE,locale().toLanguageTag());i.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true);i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,3);if("TEST".equals(source))i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,true);if(Build.VERSION.SDK_INT>=34)i.putExtra(RecognizerIntent.EXTRA_REQUEST_WORD_CONFIDENCE,true);
 if(Build.VERSION.SDK_INT>=33){ArrayList<String> phrases=new ArrayList<>();for(String aliases:Config.aliases(context))for(String phrase:aliases.split("[,\\n]"))if(!phrase.trim().isEmpty()){phrases.add(phrase.trim());if(Config.prefs(context).getBoolean("wake_required",false))phrases.add("Acasia "+phrase.trim());}i.putStringArrayListExtra(RecognizerIntent.EXTRA_BIASING_STRINGS,phrases);}
 if(Build.VERSION.SDK_INT>=34&&Config.prefs(context).getInt("language",0)==0){i.putExtra(RecognizerIntent.EXTRA_ENABLE_LANGUAGE_SWITCH,RecognizerIntent.LANGUAGE_SWITCH_BALANCED);i.putStringArrayListExtra(RecognizerIntent.EXTRA_LANGUAGE_SWITCH_ALLOWED_LANGUAGES,new ArrayList<>(Arrays.asList("en-IN","hi-IN")));}
 confirmationListening=confirmation;audioSignal=false;status.setText("Starting offline microphone…");lifecycle.state(SessionPolicy.State.LISTENING);DiagnosticsManager.set(context,"state","LISTENING");DiagnosticsManager.set(context,"microphone","Starting");recognizer.start(i);}catch(RuntimeException e){releaseMic();DiagnosticsManager.set(context,"error","On-device speech unavailable");status.setText("Speech unavailable • use buttons");}}
 private void releaseMic(){if(recognizer!=null){SpeechEngine r=recognizer;recognizer=null;try{r.close();}catch(RuntimeException ignored){}DiagnosticsManager.set(context,"microphone","Off");if(waveform!=null)waveform.clear();}}
 private void dispatch(String action){
  if(!allowed()){close();return;}
  if(!supported(action)){releaseMic();status.setText("Action unavailable in this mode · use Phone");return;}
  if(!CallSessionManager.execute(context,episode)||!lifecycle.execute(episode)){close();return;}
  executing=true;done=true;releaseMic();releaseTts();boolean ringing=monitor.ringing();releaseResources();
  if(ringing){String outcome;
   if("SIMULATION".equals(PresentationPolicy.actionTarget(source)))outcome=TestCallProvider.execute(context,action);
   else if("WHATSAPP".equals(source))outcome=WhatsAppCallProvider.execute(context,action);
   else if("TASKER".equals(CallPolicy.route(SettingsRepository.mode(context),action,NativeCallController.available(context,action))))outcome=TaskerBridge.dispatch(context,action)?"Tasker action requested":"Tasker unavailable";
   else outcome=NativeCallController.execute(context,action);
   DiagnosticsManager.set(context,"command",action);DiagnosticsManager.set(context,"error",outcome);Toast.makeText(context,outcome,Toast.LENGTH_LONG).show();
  }
  finish.run();
 }
 void close(){if(done)return;StackTraceElement origin=new Throwable().getStackTrace()[1];DiagnosticsManager.set(context,"cleanup",origin.getClassName()+"."+origin.getMethodName());done=true;releaseResources();finish.run();}
 void dispose(){if(done)return;DiagnosticsManager.set(context,"cleanup","Presentation owner disposed");done=true;releaseResources();}
 private void releaseResources(){
  if(!owns){handler.removeCallbacksAndMessages(null);return;}
  lifecycle.cleanup();voiceConfirmation.cancel();announcementPending=false;
  cleanup.close();
  if(current==this)current=null;
  CallSessionManager.closed(context,episode);
  if(!executing&&"TEST".equals(source)&&TestCallProvider.ringing())TestCallProvider.end(context,"Test assistant finished (dismissed or timed out)");
  DiagnosticsManager.set(context,"microphone","Off");DiagnosticsManager.set(context,"state","IDLE");
 }

 @Override public void onResults(Bundle b){
  if(!allowed()){close();return;}if(recognizer==null)return;boolean profile=recognizer instanceof ProfileSpeechEngine;boolean owner=Config.prefs(context).getBoolean("owner_voice",false);releaseMic();if((profile&&!b.getBoolean(ProfileSpeechEngine.SOURCE_VERIFIED,false))||(owner&&(!profile||!b.getBoolean(ProfileSpeechEngine.OWNER_VERIFIED,false)))){status.setText("Voice/source check failed. No action taken.");if(retry!=null)retry.setEnabled(true);return;}
  ArrayList<String> results=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
  VoiceCommandPolicy.Decision decision=VoiceCommandPolicy.evaluate(results,b.getFloatArray(SpeechRecognizer.CONFIDENCE_SCORES),Config.aliases(context),Config.prefs(context).getBoolean("wake_required",false),WordEvidence.level(b,results==null||results.isEmpty()?"":results.get(0)));
  if("TEST".equals(source))TestTrace.heard(results==null||results.isEmpty()?"":results.get(0),false);
  boolean wasConfirming=voiceConfirmation.awaiting();
  VoiceConfirmation.Outcome outcome=voiceConfirmation.accept(decision,SystemClock.elapsedRealtime(),deadline);
  DiagnosticsManager.set(context,"speech",decision.reason.name()+" / "+outcome.name());
  if("TEST".equals(source)){String candidate=results==null||results.isEmpty()?"NONE":Commands.parse(VoiceCommandPolicy.stripWake(Commands.normalize(results.get(0))),Config.aliases(context));TestTrace.decision("NONE".equals(decision.action)&&!"NONE".equals(candidate)?candidate+" · blocked":decision.action,outcome==VoiceConfirmation.Outcome.CONFIRM?"Repeat the same command once; no action yet":outcome==VoiceConfirmation.Outcome.EXECUTE?"Command accepted":VoiceCommandPolicy.message(decision.reason));}
  if(outcome==VoiceConfirmation.Outcome.EXECUTE){status.setText("Recognized: "+decision.action);dispatch(decision.action);}
  else if(outcome==VoiceConfirmation.Outcome.CONFIRM){
   status.setText("Heard "+decision.action+"; score unavailable. Repeat the same command once to confirm.");
   handler.postDelayed(()->{if(allowed()&&recognizer==null)listen(true);},350);
  }else{status.setText(wasConfirming?"Confirmation changed or expired; no action taken.":VoiceCommandPolicy.message(decision.reason));if(retry!=null)retry.setEnabled(true);if(!wasConfirming&&(decision.reason==VoiceCommandPolicy.Reason.NOT_COMMAND||decision.reason==VoiceCommandPolicy.Reason.EMPTY))retryAutomatically();}
 }

 private void retryAutomatically(){if(automaticRetries>=3||deadline-SystemClock.elapsedRealtime()<2500)return;automaticRetries++;handler.postDelayed(()->{if(allowed()&&recognizer==null){voiceConfirmation.cancel();listen();}},500);}
 @Override public void onError(int error){if(done||recognizer==null)return;boolean enhanced=recognizer instanceof ProfileSpeechEngine;String explanation=enhanced?((ProfileSpeechEngine)recognizer).failureMessage():null;voiceConfirmation.cancel();releaseMic();if(!allowed())close();else{if(enhanced&&error==SpeechRecognizer.ERROR_CLIENT&&!Config.prefs(context).getBoolean("owner_voice",false)&&!legacySpeech){legacySpeech=true;status.setText("Enhanced audio unsupported; trying standard offline recognition.");handler.postDelayed(()->{if(allowed()&&recognizer==null)listen();},300);return;}DiagnosticsManager.set(context,"error","Offline speech error "+error);status.setText(explanation==null?SpeechFeedback.message(error):explanation);if("TEST".equals(source))TestTrace.status(explanation==null?SpeechFeedback.message(error):explanation);if(retry!=null)retry.setEnabled(SpeechFeedback.retryable(error));if(error==6||error==7)retryAutomatically();}}
 public void onReadyForSpeech(Bundle b){if(done||recognizer==null)return;DiagnosticsManager.set(context,"microphone","Active");DiagnosticsManager.set(context,"capture","Recognizer ready");status.setText(confirmationListening?"Repeat the same command once to confirm":"Listening offline - say Answer / utha le"+(Config.prefs(context).getBoolean("owner_voice",false)?" · your voice required":""));} public void onBeginningOfSpeech(){if(!done&&recognizer!=null)DiagnosticsManager.set(context,"capture","Speech onset detected");} public void onRmsChanged(float f){if(!done&&recognizer!=null&&waveform!=null){waveform.level(f);if(!audioSignal&&Float.isFinite(f)&&f>0){audioSignal=true;DiagnosticsManager.set(context,"capture","Audio level received");}}} public void onBufferReceived(byte[] b){} public void onEndOfSpeech(){} public void onPartialResults(Bundle b){if(!done&&"TEST".equals(source)){ArrayList<String> text=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);if(text!=null&&!text.isEmpty())TestTrace.heard(text.get(0),true);}} public void onEvent(int t,Bundle b){if(done||!(recognizer instanceof ProfileSpeechEngine))return;if(t==ProfileSpeechEngine.STATUS){String message=b.getString("message","Listening for your command");status.setText(message);if("TEST".equals(source))TestTrace.status(message);if(message.startsWith("Microphone off"))DiagnosticsManager.set(context,"microphone","Off");}else if(t==ProfileSpeechEngine.TRANSCRIPT&&"TEST".equals(source))TestTrace.heard(b.getString("text",""),false);}
}
