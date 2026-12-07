package com.acasia.calls;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import com.google.android.material.color.MaterialColors;

/** RMS-driven waveform; no repeating animation or background timer. */
final class VoiceLevelView extends View {
    private final float[] levels = new float[36];
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    VoiceLevelView(Context c) { super(c);setContentDescription("Microphone level");paint.setColor(MaterialColors.getColor(this,com.google.android.material.R.attr.colorPrimary));paint.setStrokeCap(Paint.Cap.ROUND); }
    void level(float rms) {System.arraycopy(levels,1,levels,0,levels.length-1);levels[levels.length-1]=Math.max(0,Math.min(1,(rms+2)/14));invalidate();}
    void clear() {java.util.Arrays.fill(levels,0);invalidate();}
    @Override protected void onDraw(Canvas c) {super.onDraw(c);float width=getWidth()*.74f,start=(getWidth()-width)/2,step=width/levels.length;paint.setStrokeWidth(Math.max(2,step*.32f));for(int i=0;i<levels.length;i++){float h=4+levels[i]*getHeight()*.75f;c.drawLine(start+i*step,(getHeight()-h)/2,start+i*step,(getHeight()+h)/2,paint);}}
}
