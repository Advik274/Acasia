package com.acasia.calls;

import android.os.Bundle;
import android.content.*;
import androidx.appcompat.app.AppCompatActivity;

/** Local, explicit view/copy of redacted recent call metadata. */
public final class DiagnosticsActivity extends AppCompatActivity {
    @Override public void onCreate(Bundle saved){
        com.google.android.material.color.DynamicColors.applyToActivityIfAvailable(this);super.onCreate(saved);
        var root=ScreenUi.column(this);ScreenUi.button(root,"‹ Back",true,this::finish);
        ScreenUi.text(root,"Recent call diagnostics",26,true);ScreenUi.text(root,"Last 20 episodes, including sandbox tests. Up to 96 events per episode. No audio, transcripts, caller names or numbers. Times are local metadata, not verified call outcomes.",15,false);
        var text=ScreenUi.text(root,DiagnosticsManager.report(this),13,false);text.setTypeface(android.graphics.Typeface.MONOSPACE);text.setTextIsSelectable(true);
        ScreenUi.button(root,"Refresh",true,()->text.setText(DiagnosticsManager.report(this)));
        ScreenUi.button(root,"Copy redacted diagnostics",true,()->{getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Acasia diagnostics",DiagnosticsManager.report(this)));android.widget.Toast.makeText(this,"Redacted diagnostics copied",android.widget.Toast.LENGTH_SHORT).show();});
        setContentView(AppNavigation.focused(this,ScreenUi.scroll(this,root)));
    }
}
