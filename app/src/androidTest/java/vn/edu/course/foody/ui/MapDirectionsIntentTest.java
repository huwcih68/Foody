package vn.edu.course.foody.ui;

import android.content.ActivityNotFoundException;
import android.content.ContextWrapper;
import android.content.Intent;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.List;

import vn.edu.course.foody.data.Restaurant;

import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class MapDirectionsIntentTest {
    // Inspect the platform Intents without opening another app or transmitting a location.
    private static final class RecordingContext extends ContextWrapper {
        final List<Intent> attempts = new ArrayList<>();
        final boolean maps, browser;

        RecordingContext(boolean maps, boolean browser) {
            super(ApplicationProvider.getApplicationContext());
            this.maps = maps;
            this.browser = browser;
        }

        @Override public void startActivity(Intent intent) {
            attempts.add(intent);
            if (!maps && intent.getPackage() != null) throw new ActivityNotFoundException();
            if (!browser && intent.getPackage() == null) throw new SecurityException();
        }
    }

    @Test public void availableMapsHandlesSearchDirectly() {
        RecordingContext context = new RecordingContext(true, true);
        assertTrue(MapDirections.search(context, "12A/4 Nguyễn Du"));
        assertEquals(1, context.attempts.size());
        Intent maps = context.attempts.get(0);
        assertEquals("com.google.android.apps.maps", maps.getPackage());
        assertEquals("12A/4 Nguyễn Du", maps.getData().getQueryParameter("query"));
    }

    @Test public void missingMapsFallsBackToTheSameHttpsDestination() {
        RecordingContext context = new RecordingContext(false, true);
        Restaurant place = new Restaurant(3, "Phở Nhà Mộc", "28 Nguyễn Du, Quận 1", "", "noodles", false);
        assertTrue(MapDirections.open(context, place));
        assertEquals(2, context.attempts.size());
        Intent browser = context.attempts.get(1);
        assertNull(browser.getPackage());
        assertTrue(browser.hasCategory(Intent.CATEGORY_BROWSABLE));
        assertEquals(Intent.ACTION_VIEW, browser.getAction());
        assertEquals(context.attempts.get(0).getData(), browser.getData());
        assertEquals("https", browser.getScheme());
        assertEquals(place.address, browser.getData().getQueryParameter("destination"));
    }

    @Test public void noHandlerOrEmptyAddressIsRecoverable() {
        RecordingContext context = new RecordingContext(false, false);
        assertFalse(MapDirections.search(context, ""));
        assertTrue(context.attempts.isEmpty());
        assertFalse(MapDirections.search(context, "28 Nguyễn Du, Quận 1"));
        assertEquals(2, context.attempts.size());
    }
}
