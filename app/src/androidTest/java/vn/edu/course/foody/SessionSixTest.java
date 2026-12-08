package vn.edu.course.foody;

import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import androidx.navigation.fragment.NavHostFragment;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.*;
import org.junit.runner.RunWith;
import java.util.function.Predicate;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class SessionSixTest {
    @Before public void prepare() { new vn.edu.course.foody.data.FoodyPreferences(InstrumentationRegistry.getInstrumentation().getTargetContext()).markNotificationPermissionRequested(); }
    @Test public void mapAndLabRemainUsableWithoutLocationAndSurviveRotation() {
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(a -> ((NavHostFragment)a.getSupportFragmentManager().findFragmentById(R.id.main)).getNavController().navigate(R.id.sessionFragment));
            await(scenario,a -> a.findViewById(R.id.mapMyPosition)!=null);
            scenario.onActivity(a -> {assertTrue(a.findViewById(R.id.mapMyPosition).isEnabled());assertNotNull(a.findViewById(R.id.mapLookup));});
            screenshot("map");
            scenario.recreate();await(scenario,a -> a.findViewById(R.id.mapMyPosition)!=null);
            scenario.onActivity(a -> ((com.google.android.material.navigation.NavigationView)a.findViewById(R.id.sessionNavigation)).getMenu().performIdentifierAction(R.id.sessionDistance,0));
            await(scenario,a -> find(a.getWindow().getDecorView(),"Tính toàn bộ")!=null);
            scenario.onActivity(a -> find(a.getWindow().getDecorView(),"Tính toàn bộ").performClick());
            scenario.onActivity(a -> assertNotNull(findContaining(a.getWindow().getDecorView(),"Bước 7 / 7")));
            scenario.onActivity(a -> {
                View target=findContaining(a.getWindow().getDecorView(),"Bước 7 / 7");
                View parent=target;
                while(parent.getParent() instanceof View) { if(parent instanceof ScrollView) { ((ScrollView)parent).fullScroll(View.FOCUS_DOWN);break; } parent=(View)parent.getParent(); }
            });
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            screenshot("distance");
            scenario.onActivity(a -> find(a.getWindow().getDecorView(),"Previous Step · Bước trước").performClick());
            scenario.onActivity(a -> assertNotNull(findContaining(a.getWindow().getDecorView(),"Bước 6 / 7")));
            scenario.recreate();await(scenario,a -> findContaining(a.getWindow().getDecorView(),"Bước 6 / 7")!=null);
            scenario.onActivity(a -> find(a.getWindow().getDecorView(),"Restart · Bắt đầu lại").performClick());
            scenario.onActivity(a -> assertNotNull(findContaining(a.getWindow().getDecorView(),"Sẵn sàng")));
            scenario.onActivity(a -> find(a.getWindow().getDecorView(),"Play · Chạy từng bước").performClick());
            await(scenario,a -> findContaining(a.getWindow().getDecorView(),"Bước 1 / 7")!=null);
            scenario.onActivity(a -> find(a.getWindow().getDecorView(),"Pause · Tạm dừng").performClick());
            scenario.onActivity(a -> assertNotNull(find(a.getWindow().getDecorView(),"Play · Chạy từng bước")));
            scenario.onActivity(a -> ((com.google.android.material.navigation.NavigationView)a.findViewById(R.id.sessionNavigation)).getMenu().performIdentifierAction(R.id.sessionQuiz,0));
            await(scenario,a -> findContaining(a.getWindow().getDecorView(),"1. Android 13")!=null);
        }
    }
    private static void screenshot(String name) {
        android.graphics.Bitmap bitmap=InstrumentationRegistry.getInstrumentation().getUiAutomation().takeScreenshot();
        if(bitmap==null)return;
        try(java.io.OutputStream out=new java.io.FileOutputStream(new java.io.File(InstrumentationRegistry.getInstrumentation().getTargetContext().getExternalFilesDir(null),"session6-"+name+".png"))) { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out); }
        catch(java.io.IOException e) {throw new AssertionError(e);} finally {bitmap.recycle();}
    }
    private static View find(View v,String label) { if(v instanceof TextView && ((TextView)v).getText().toString().equals(label))return v;if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++){View found=find(((ViewGroup)v).getChildAt(i),label);if(found!=null)return found;}return null; }
    private static View findContaining(View v,String label) { if(v instanceof TextView && ((TextView)v).getText().toString().contains(label))return v;if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++){View found=findContaining(((ViewGroup)v).getChildAt(i),label);if(found!=null)return found;}return null; }
    private static void await(ActivityScenario<MainActivity> s,Predicate<MainActivity> check) { long end=SystemClock.elapsedRealtime()+15000;do{boolean[] ok={false};s.onActivity(a->ok[0]=check.test(a));if(ok[0])return;SystemClock.sleep(100);}while(SystemClock.elapsedRealtime()<end);fail("Screen did not reach expected state"); }
}
