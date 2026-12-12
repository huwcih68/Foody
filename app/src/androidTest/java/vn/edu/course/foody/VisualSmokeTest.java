package vn.edu.course.foody;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Build;
import android.os.SystemClock;
import android.view.View;
import android.view.WindowManager;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.io.File;
import java.io.FileOutputStream;
import java.util.function.Predicate;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class VisualSmokeTest {
    @Test public void captureHomeBrowseSavedAndDetail() throws Exception {
        new vn.edu.course.foody.data.FoodyPreferences(InstrumentationRegistry.getInstrumentation().getTargetContext()).markNotificationPermissionRequested();
        // MIUI permits the developer shell to foreground the target, while blocking background
        // activity launches from instrumentation. This changes no device security setting.
        try(android.os.ParcelFileDescriptor fd=InstrumentationRegistry.getInstrumentation().getUiAutomation()
                .executeShellCommand("am start -W -n vn.edu.course.foody/.MainActivity")) {
            try(java.io.FileInputStream in=new java.io.FileInputStream(fd.getFileDescriptor())) {
                byte[] bytes=new byte[1024]; while(in.read(bytes)!=-1) { }
            }
        }
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(a->{a.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON|WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON|WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED);if(Build.VERSION.SDK_INT>=27){a.setTurnScreenOn(true);a.setShowWhenLocked(true);}});
            await(scenario,a->a.findViewById(R.id.homeFeature)!=null && a.findViewById(R.id.homeFeature).isShown());
            capture("home");
            scenario.onActivity(a->a.openBrowse("ALL"));
            await(scenario,a->{androidx.recyclerview.widget.RecyclerView l=a.findViewById(R.id.restaurantList);return l!=null && l.getChildCount()>0;});capture("browse");
            scenario.onActivity(a->{androidx.recyclerview.widget.RecyclerView l=a.findViewById(R.id.restaurantList);l.getChildAt(0).performClick();});
            await(scenario,a->a.findViewById(R.id.detailName)!=null && a.findViewById(R.id.detailName).isShown());capture("detail");
            scenario.onActivity(a->a.findViewById(R.id.back).performClick());
            await(scenario,a->a.findViewById(R.id.restaurantList)!=null);capture("back");
            scenario.onActivity(a->{androidx.recyclerview.widget.RecyclerView l=a.findViewById(R.id.restaurantList);l.getChildAt(0).findViewById(R.id.rowFavorite).performClick();});
            await(scenario,a->{androidx.recyclerview.widget.RecyclerView l=a.findViewById(R.id.restaurantList);return l.getChildCount()>0 && l.getChildAt(0).findViewById(R.id.rowFavorite).isSelected();});
            scenario.onActivity(a->a.openBrowse("SAVED"));
            await(scenario,a->{androidx.recyclerview.widget.RecyclerView l=a.findViewById(R.id.restaurantList);return l!=null && l.getChildCount()>0;});capture("saved");
            scenario.onActivity(a->{vn.edu.course.foody.ui.LiquidBottomNavigationView bar=a.findViewById(R.id.bottomNav);
                bar.setSelectedItemId(R.id.tabHome);bar.setSelectedItemId(R.id.tabProfile);bar.setSelectedItemId(R.id.tabBrowse);bar.setSelectedItemId(R.id.tabSaved);});
            scenario.onActivity(a->{androidx.recyclerview.widget.RecyclerView l=a.findViewById(R.id.restaurantList);l.getChildAt(0).findViewById(R.id.rowFavorite).performClick();});
            await(scenario,a->a.findViewById(R.id.empty).getVisibility()==View.VISIBLE);
            scenario.onActivity(a->a.openBrowse("ALL"));
            scenario.onActivity(a->androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO));
            await(scenario,a->{androidx.recyclerview.widget.RecyclerView l=a.findViewById(R.id.restaurantList);return l!=null && l.getChildCount()>0;});capture("light");
            scenario.onActivity(a->androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_YES));
            await(scenario,a->{androidx.recyclerview.widget.RecyclerView l=a.findViewById(R.id.restaurantList);return l!=null && l.getChildCount()>0;});capture("dark");
            scenario.onActivity(a->androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM));
        }
    }
    private void capture(String name)throws Exception{
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        Bitmap image=InstrumentationRegistry.getInstrumentation().getUiAutomation().takeScreenshot();assertNotNull(image);
        File dir=new File(InstrumentationRegistry.getInstrumentation().getTargetContext().getExternalFilesDir(null),"qa");dir.mkdirs();
        try(FileOutputStream out=new FileOutputStream(new File(dir,name+".png"))){image.compress(Bitmap.CompressFormat.PNG,100,out);}image.recycle();
    }
    private void await(ActivityScenario<MainActivity> scenario,Predicate<MainActivity> check){
        long end=SystemClock.elapsedRealtime()+20000;boolean[] ready={false};
        while(SystemClock.elapsedRealtime()<end){scenario.onActivity(a->ready[0]=check.test(a));if(ready[0])return;InstrumentationRegistry.getInstrumentation().waitForIdleSync();}
        scenario.onActivity(a->{androidx.recyclerview.widget.RecyclerView l=a.findViewById(R.id.restaurantList);
            if(l!=null)android.util.Log.e("FoodyQA","list height="+l.getHeight()+" rows="+(l.getAdapter()==null?-1:l.getAdapter().getItemCount()));});
        try{capture("failed");}catch(Exception ignored){}
        fail("Expected UI was not ready");
    }
}
