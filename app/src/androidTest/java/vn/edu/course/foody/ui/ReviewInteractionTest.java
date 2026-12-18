package vn.edu.course.foody.ui;

import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;

import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.InputStream;
import java.io.OutputStream;
import java.util.Collections;
import java.util.function.Predicate;

import vn.edu.course.foody.MainActivity;
import vn.edu.course.foody.R;
import vn.edu.course.foody.data.ContributionPhotos;

import static org.junit.Assert.*;

/** Uses a temporary provider URI and never publishes the test review. */
@RunWith(AndroidJUnit4.class)
public class ReviewInteractionTest {
    @Test public void interruptedRatingAndPhotoPreviewPreserveTheDraft() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        new vn.edu.course.foody.data.FoodyPreferences(context).markNotificationPermissionRequested();
        Uri uri = ContributionPhotos.createCamera(context);
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            try (InputStream input = context.getResources().openRawResource(R.drawable.foody_com_tam);
                 OutputStream output = context.getContentResolver().openOutputStream(uri)) {
                assertNotNull(output);
                byte[] buffer = new byte[8192];
                for (int n; (n = input.read(buffer)) != -1; ) output.write(buffer, 0, n);
            }
            await(scenario, a -> a.findViewById(R.id.homeSearch) != null);
            scenario.onActivity(a -> {
                Bundle args = new Bundle();
                args.putLong("restaurantId", 2L);
                host(a).getNavController().navigate(R.id.reviewFragment, args);
            });
            await(scenario, a -> a.findViewById(R.id.rating) != null);
            scenario.onActivity(a -> {
                LinearLayout stars = a.findViewById(R.id.rating);
                assertTrue(stars.getParent() instanceof LiquidGlassLayout);
                stars.getChildAt(4).performClick();
                stars.getChildAt(1).performClick();
                a.<EditText>findViewById(R.id.reviewComment).setText("Ghi chú");
                new ViewModelProvider(review(a)).get(ReviewViewModel.class)
                        .addPhotos(Collections.singletonList(uri.toString()));
            });
            scenario.recreate();
            await(scenario, a -> a.findViewById(R.id.reviewPhotos) != null
                    && a.<ViewGroup>findViewById(R.id.reviewPhotos).getChildCount() == 1);
            scenario.onActivity(a -> {
                ViewGroup tile = (ViewGroup) a.<ViewGroup>findViewById(R.id.reviewPhotos).getChildAt(0);
                tile.getChildAt(0).performClick();
                tile.getChildAt(0).performClick();
                assertEquals(1, review(a).getChildFragmentManager().getFragments().size());
            });
            await(scenario, a -> preview(a).requireDialog().<ImageView>findViewById(R.id.main).getDrawable() != null);
            scenario.onActivity(a -> {
                preview(a).dismissNow();
                LinearLayout stars = a.findViewById(R.id.rating);
                assertTrue(stars.getChildAt(1).isSelected());
                assertFalse(stars.getChildAt(4).isSelected());
                assertEquals("Ghi chú", a.<EditText>findViewById(R.id.reviewComment).getText().toString());
                ViewGroup photos = a.findViewById(R.id.reviewPhotos);
                ((ViewGroup) photos.getChildAt(0)).getChildAt(1).performClick();
                assertEquals(0, photos.getChildCount());
            });
        } finally {
            ContributionPhotos.deleteCamera(context, uri.toString());
        }
    }

    private static NavHostFragment host(MainActivity activity) {
        return (NavHostFragment) activity.getSupportFragmentManager().findFragmentById(R.id.main);
    }

    private static ReviewFragment review(MainActivity activity) {
        return (ReviewFragment) host(activity).getChildFragmentManager().getPrimaryNavigationFragment();
    }

    private static PhotoPreviewDialog preview(MainActivity activity) {
        FragmentManager manager = review(activity).getChildFragmentManager();
        return (PhotoPreviewDialog) manager.getFragments().get(0);
    }

    private static void await(ActivityScenario<MainActivity> scenario, Predicate<MainActivity> condition) {
        long end = SystemClock.elapsedRealtime() + 15000;
        boolean[] ready = {false};
        do {
            scenario.onActivity(a -> ready[0] = condition.test(a));
            if (ready[0]) return;
            SystemClock.sleep(60);
        } while (SystemClock.elapsedRealtime() < end);
        fail("Review draft or preview was not ready");
    }
}
