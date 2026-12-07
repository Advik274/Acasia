package com.acasia.calls;
import android.os.Bundle; import android.content.*; import android.Manifest; import android.provider.Settings; import android.net.Uri; import android.widget.*; import android.view.View;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.button.MaterialButton;
public class MainActivity extends AppCompatActivity {
 private LinearLayout l;
 private void label(String s){TextView t=new TextView(this);t.setText(s);t.setTextSize(16);l.addView(t);}
 private void button(String s,View.OnClickListener action){MaterialButton b=new MaterialButton(this);b.setText(s);b.setOnClickListener(action);l.addView(b);}
 @Override public void onCreate(Bundle b){super.onCreate(b);ScrollView scroll=new ScrollView(this);l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);int p=(int)(24*getResources().getDisplayMetrics().density);l.setPadding(p,p,p,p);scroll.addView(l);setContentView(scroll);
 label("ACASIA v0.3  /  Offline call assistant\n\nGoogle Phone stays your dialer. Microphone access is restricted to verified ringing calls.");
 button("Grant microphone and phone state",v->requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO,Manifest.permission.READ_PHONE_STATE},1));
 label("Optional experimental Android assistant role: replaces your existing digital assistant, not Google Phone. Acasia remains system-bound but does not listen at idle.");
 button("Open default assistant settings",v->{try{startActivity(new Intent(Settings.ACTION_VOICE_INPUT_SETTINGS));}catch(RuntimeException e){startActivity(new Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS));}});
 button("Allow display over other apps",v->startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName()))));
 button("Copy Tasker pairing token",v->{((ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Acasia token",Config.token(this)));Toast.makeText(this,"Copied. Keep token private.",Toast.LENGTH_SHORT).show();});
 var prefs=Config.prefs(this);label("Recognition language");Spinner lang=new Spinner(this);String[] langs={"Hinglish (automatic switching)","English (India)","Hindi (India)"};lang.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,langs));lang.setSelection(prefs.getInt("language",0));l.addView(lang);
 Switch announce=new Switch(this);announce.setText("Announce caller using offline voice");announce.setChecked(prefs.getBoolean("announce",false));l.addView(announce);
 label("Announcement template — use {caller} for name");EditText template=new EditText(this);template.setText(prefs.getString("template","Incoming call from {caller}"));l.addView(template);
 EditText[] fields=new EditText[4];String[] aliases=Config.aliases(this);for(int j=0;j<4;j++){label(Commands.ACTIONS[j]+" phrases (comma separated)");fields[j]=new EditText(this);fields[j].setText(aliases[j]);l.addView(fields[j]);}
 button("Save settings",v->{var e=prefs.edit().putInt("language",lang.getSelectedItemPosition()).putBoolean("announce",announce.isChecked()).putString("template",template.getText().toString());for(int j=0;j<4;j++)e.putString(Commands.ACTIONS[j],fields[j].getText().toString());e.apply();Toast.makeText(this,"Saved",Toast.LENGTH_SHORT).show();});
 label("Text-only command test (never activates microphone or controls calls)");EditText sample=new EditText(this);l.addView(sample);button("Test phrase",v->Toast.makeText(this,Commands.parse(sample.getText().toString(),Config.aliases(this)),Toast.LENGTH_LONG).show());
 button("Check offline recognizer availability",v->Toast.makeText(this,android.speech.SpeechRecognizer.isOnDeviceRecognitionAvailable(this)?"On-device recognizer present; language models must be verified separately":"No on-device recognizer",Toast.LENGTH_LONG).show());
 }
}
