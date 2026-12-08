package com.acasia.calls;
import android.app.Activity;
import android.content.Intent;
import android.view.*;
import android.widget.LinearLayout;
import androidx.core.view.*;
import com.google.android.material.bottomnavigation.BottomNavigationView;

final class AppNavigation {
    private static void systemBars(Activity activity,View view){
        boolean light=com.google.android.material.color.MaterialColors.isColorLight(com.google.android.material.color.MaterialColors.getColor(view,com.google.android.material.R.attr.colorSurface));
        view.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
            public void onViewAttachedToWindow(View attached){attached.removeOnAttachStateChangeListener(this);attached.post(()->{WindowInsetsController controller=attached.getWindowInsetsController();if(controller!=null){int flags=WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;controller.setSystemBarsAppearance(light?flags:0,flags);}});}
            public void onViewDetachedFromWindow(View detached){}
        });
    }
    static void open(Activity activity,Class<?> target){activity.startActivity(new Intent(activity,target).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT|Intent.FLAG_ACTIVITY_SINGLE_TOP));}
    static View focused(Activity activity,View content){android.widget.FrameLayout root=new android.widget.FrameLayout(activity);root.addView(content);systemBars(activity,root);ViewCompat.setOnApplyWindowInsetsListener(root,(v,insets)->{androidx.core.graphics.Insets b=insets.getInsets(WindowInsetsCompat.Type.systemBars());v.setPadding(b.left,b.top,b.right,b.bottom);return WindowInsetsCompat.CONSUMED;});return root;}
    static View wrap(Activity activity,View content,String selected){
        LinearLayout root=new LinearLayout(activity);root.setOrientation(LinearLayout.VERTICAL);root.addView(content,new LinearLayout.LayoutParams(-1,0,1));systemBars(activity,root);
        BottomNavigationView nav=new BottomNavigationView(activity);
        nav.getMenu().add(0,1,0,"Home").setIcon(R.drawable.ic_home);nav.getMenu().add(0,2,1,"Voice lab").setIcon(R.drawable.ic_mic);nav.getMenu().add(0,3,2,"Settings").setIcon(R.drawable.ic_controls);
        nav.setSelectedItemId("HOME".equals(selected)?1:"LAB".equals(selected)?2:3);
        nav.setOnItemSelectedListener(item->{int id=item.getItemId();if(id==nav.getSelectedItemId())return true;Class<?> target=id==1?MainActivity.class:id==2?TestCallActivity.class:SettingsActivity.class;activity.startActivity(new Intent(activity,target).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT|Intent.FLAG_ACTIVITY_SINGLE_TOP));return false;});
        root.addView(nav,new LinearLayout.LayoutParams(-1,-2));ViewCompat.setOnApplyWindowInsetsListener(root,(v,insets)->{androidx.core.graphics.Insets bars=insets.getInsets(WindowInsetsCompat.Type.systemBars());v.setPadding(bars.left,bars.top,bars.right,bars.bottom);return WindowInsetsCompat.CONSUMED;});return root;
    }
}
