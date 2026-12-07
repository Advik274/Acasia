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
 private final CallStateMonitor monitor;
 private final Runnable finish;
 private final String callerName;
 private final Handler handler=new Handler(Looper.getMainLooper());
 private SpeechRecognizer recognizer;
 private TextToSpeech tts;
 private TextView status;
 private boolean done,registered,announcementPending;
 private long deadline;
 private final BroadcastReceiver stop=new BroadcastReceiver(){public void onReceive(Context c,Intent i){if(Intent.ACTION_SCREEN_OFF.equals(i.getAction())||Config.authorized(c,i))close();}};
 CallSession(Context context,String caller,Runnable finish){this.context=context;this.callerName=caller;this.finish=finish;monitor=new CallStateMonitor(context);}
 LinearLayout view(){LinearLayout l=new LinearLayout(context);l.setOrientation(LinearLayout.VERTICAL);int p=(int)(20*context.getResources().getDisplayMetrics().density);l.setPadding(p,p,p,p);
 status=new TextView(context);status.setTextSize(20);status.setText("Acasia • Incoming call\nPreparing offline assistant");l.addView(status);
 for(String a:Commands.ACTIONS){MaterialButton button=new MaterialButton(context);button.setText(a.equals("SPEAKER")?"Answer on speaker":a);button.setOnClickListener(v->dispatch(a));l.addView(button);}
 MaterialButton cancel=new MaterialButton(context);cancel.setText("Dismiss assistant");cancel.setOnClickListener(v->close());l.addView(cancel);return l;}
 private boolean allowed(){return CallGate.allows(monitor.ringing(),current==this,done,SystemClock.elapsedRealtime(),deadline);}
 void start(){if(done||current==this)return;if(current!=null){close();return;}current=this;deadline=SystemClock.elapsedRealtime()+18000;
 if(!monitor.start(this::close)){close();return;}
 try{IntentFilter filter=new IntentFilter(Config.PREFIX+"STOP");filter.addAction(Intent.ACTION_SCREEN_OFF);ContextCompat.registerReceiver(context,stop,filter,ContextCompat.RECEIVER_EXPORTED);registered=true;}catch(RuntimeException e){close();return;}
 handler.postDelayed(this::close,18000);
 if(!allowed()){close();return;}
 if(context.checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){status.setText("Microphone permission missing • use buttons");return;}
 if(Config.prefs(context).getBoolean("announce",false))announce();else listen();}
 private Locale locale(){return Config.prefs(context).getInt("language",0)==2?Locale.forLanguageTag("hi-IN"):Locale.forLanguageTag("en-IN");}
 private void announce(){announcementPending=true;handler.postDelayed(this::endAnnouncement,4500);try{tts=new TextToSpeech(context,result->handler.post(()->{if(!announcementPending||!allowed())return;if(result!=TextToSpeech.SUCCESS){endAnnouncement();return;}try{
 Voice voice=null;Set<Voice> voices=tts.getVoices();if(voices!=null)for(Voice v:voices)if(!v.isNetworkConnectionRequired()&&(v.getFeatures()==null||!v.getFeatures().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED))&&v.getLocale().getLanguage().equals(locale().getLanguage())){voice=v;break;}
 if(voice==null||tts.setVoice(voice)!=TextToSpeech.SUCCESS){endAnnouncement();return;}
 tts.setOnUtteranceProgressListener(new UtteranceProgressListener(){public void onStart(String id){}public void onDone(String id){handler.post(()->endAnnouncement());}public void onError(String id){handler.post(()->endAnnouncement());}});
 String caller=callerName;if(caller==null||caller.trim().isEmpty()||caller.startsWith("%"))caller="unknown caller";caller=caller.substring(0,Math.min(caller.length(),100));String text=Config.prefs(context).getString("template","Incoming call from {caller}").replace("{caller}",caller);if(tts.speak(text,TextToSpeech.QUEUE_FLUSH,null,"caller")!=TextToSpeech.SUCCESS)endAnnouncement();
 }catch(RuntimeException e){endAnnouncement();}}));}catch(RuntimeException e){endAnnouncement();}}
 private void endAnnouncement(){if(!announcementPending)return;announcementPending=false;releaseTts();if(allowed())listen();else close();}
 private void releaseTts(){if(tts!=null){TextToSpeech old=tts;tts=null;try{old.stop();}catch(RuntimeException ignored){}try{old.shutdown();}catch(RuntimeException ignored){}}}
 private void listen(){if(!allowed()){close();return;}try{if(!SpeechRecognizer.isOnDeviceRecognitionAvailable(context)){status.setText("Offline recognizer unavailable • use buttons");return;}recognizer=SpeechRecognizer.createOnDeviceSpeechRecognizer(context);recognizer.setRecognitionListener(this);Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);i.putExtra(RecognizerIntent.EXTRA_LANGUAGE,locale().toLanguageTag());i.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true);i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,3);
 if(Build.VERSION.SDK_INT>=34&&Config.prefs(context).getInt("language",0)==0){i.putExtra(RecognizerIntent.EXTRA_ENABLE_LANGUAGE_SWITCH,RecognizerIntent.LANGUAGE_SWITCH_BALANCED);i.putStringArrayListExtra(RecognizerIntent.EXTRA_LANGUAGE_SWITCH_ALLOWED_LANGUAGES,new ArrayList<>(Arrays.asList("en-IN","hi-IN")));}
 status.setText("Acasia • Listening offline\nSay a command or tap an action");recognizer.startListening(i);}catch(RuntimeException e){releaseMic();status.setText("Speech unavailable • use buttons");}}
 private void releaseMic(){if(recognizer!=null){SpeechRecognizer r=recognizer;recognizer=null;try{r.cancel();}catch(RuntimeException ignored){}try{r.destroy();}catch(RuntimeException ignored){}}}
 private void dispatch(String action){if(!allowed()){close();return;}done=true;releaseMic();releaseTts();boolean stillRinging=monitor.ringing();releaseResources();if(stillRinging){Intent i=new Intent(Config.PREFIX+action).setPackage(Config.TASKER).putExtra("token",Config.token(context));try{context.sendBroadcast(i);}catch(RuntimeException ignored){}}finish.run();}
 void close(){if(done)return;done=true;releaseResources();finish.run();}
 void dispose(){if(done)return;done=true;releaseResources();}
 private void releaseResources(){announcementPending=false;handler.removeCallbacksAndMessages(null);releaseMic();releaseTts();monitor.close();if(registered){registered=false;try{context.unregisterReceiver(stop);}catch(RuntimeException ignored){}}if(current==this)current=null;}
 @Override public void onResults(Bundle b){if(!allowed()){close();return;}if(recognizer==null)return;releaseMic();ArrayList<String> r=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);String phrase=r==null||r.isEmpty()?"":r.get(0);String action=Commands.parse(phrase,Config.aliases(context));if(!action.equals("NONE"))dispatch(action);else status.setText("No exact match • use buttons");}
 @Override public void onError(int error){if(done||recognizer==null)return;releaseMic();if(!allowed())close();else status.setText("Offline speech error "+error+" • use buttons");}
 public void onReadyForSpeech(Bundle b){} public void onBeginningOfSpeech(){} public void onRmsChanged(float f){} public void onBufferReceived(byte[] b){} public void onEndOfSpeech(){} public void onPartialResults(Bundle b){} public void onEvent(int t,Bundle b){}
}
