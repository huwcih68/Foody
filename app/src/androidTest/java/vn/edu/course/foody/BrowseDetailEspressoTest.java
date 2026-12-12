package vn.edu.course.foody;

import android.view.View;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.espresso.*;
import androidx.test.espresso.contrib.RecyclerViewActions;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.junit.Test;
import org.junit.runner.RunWith;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.matcher.ViewMatchers.*;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.action.ViewActions.click;

@RunWith(AndroidJUnit4.class)
public class BrowseDetailEspressoTest {
    @Test public void tappingRestaurantOpensItsNameAndBackRestoresSearch() {
        new vn.edu.course.foody.data.FoodyPreferences(androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().getTargetContext()).markNotificationPermissionRequested();
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(a->a.openBrowse("ALL"));
            final String[] expected={null}; final View[] root={null};
            scenario.onActivity(a->root[0]=a.getWindow().getDecorView());
            IdlingResource loaded=new IdlingResource(){
                ResourceCallback callback;
                public String getName(){return "Room restaurant rows laid out";}
                public boolean isIdleNow(){
                    RecyclerView list=root[0].findViewById(R.id.restaurantList);
                    boolean idle=list!=null && list.getAdapter()!=null && list.getAdapter().getItemCount()>0 && list.findViewHolderForAdapterPosition(0)!=null;
                    if(idle && callback!=null)callback.onTransitionToIdle();return idle;
                }
                public void registerIdleTransitionCallback(ResourceCallback c){callback=c;root[0].postOnAnimation(new Runnable(){public void run(){if(!isIdleNow())root[0].postOnAnimation(this);}});}
            };
            IdlingRegistry.getInstance().register(loaded);
            try {
                onView(withId(R.id.restaurantList)).check((v,e)->expected[0]=((TextView)((RecyclerView)v).findViewHolderForAdapterPosition(0).itemView.findViewById(R.id.rowName)).getText().toString());
                onView(withId(R.id.restaurantList)).perform(RecyclerViewActions.actionOnItemAtPosition(0,click()));
            } finally { IdlingRegistry.getInstance().unregister(loaded); }
            // Room is local; Espresso synchronizes UI work and transition completion.
            onView(withId(R.id.detailName)).check(matches(withText(expected[0])));
            onView(withId(R.id.back)).perform(click());
            onView(withId(R.id.search)).check(matches(withText("")));
        }
    }
}
