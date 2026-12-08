package com.acasia.calls;
import android.content.Context;
import android.graphics.Typeface;
import android.widget.*;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

final class ScreenUi {
    static int dp(Context c,int value){return Math.round(value*c.getResources().getDisplayMetrics().density);}
    static LinearLayout column(Context c){LinearLayout out=new LinearLayout(c);out.setOrientation(LinearLayout.VERTICAL);return out;}
    static LinearLayout[] responsivePair(LinearLayout parent){Context c=parent.getContext();boolean wide=c.getResources().getConfiguration().screenWidthDp>=600;LinearLayout row=new LinearLayout(c);row.setOrientation(wide?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);parent.addView(row,new LinearLayout.LayoutParams(-1,-2));LinearLayout[] columns={column(c),column(c)};for(int i=0;i<2;i++){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(wide?0:-1,-2,wide?1:0);if(wide)p.setMargins(i==0?0:dp(c,8),0,i==0?dp(c,8):0,0);row.addView(columns[i],p);}return columns;}
    static TextView text(LinearLayout parent,String value,int sp,boolean bold){TextView text=new TextView(parent.getContext());text.setText(value);text.setTextSize(sp);if(bold)text.setTypeface(Typeface.DEFAULT,Typeface.BOLD);text.setPadding(0,dp(parent.getContext(),4),0,dp(parent.getContext(),4));parent.addView(text,new LinearLayout.LayoutParams(-1,-2));return text;}
    static LinearLayout card(LinearLayout parent){Context c=parent.getContext();MaterialCardView card=new MaterialCardView(c);card.setRadius(dp(c,24));LinearLayout.LayoutParams layout=new LinearLayout.LayoutParams(-1,-2);layout.setMargins(0,dp(c,8),0,dp(c,8));parent.addView(card,layout);LinearLayout inner=column(c);inner.setPadding(dp(c,20),dp(c,18),dp(c,20),dp(c,18));card.addView(inner);return inner;}
    static MaterialButton button(LinearLayout parent,String label,boolean outlined,Runnable action){Context c=parent.getContext();MaterialButton button=new MaterialButton(c,null,outlined?com.google.android.material.R.attr.materialButtonOutlinedStyle:com.google.android.material.R.attr.materialButtonStyle);button.setText(label);button.setAllCaps(false);button.setMinHeight(dp(c,52));button.setOnClickListener(v->action.run());parent.addView(button,new LinearLayout.LayoutParams(-1,-2));return button;}
    static ScrollView scroll(Context c,LinearLayout body){ScrollView scroll=new ScrollView(c);scroll.setFillViewport(true);body.setPadding(dp(c,20),dp(c,16),dp(c,20),dp(c,20));scroll.addView(body,new ScrollView.LayoutParams(-1,-2));return scroll;}
}
