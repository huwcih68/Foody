package vn.edu.course.foody.ui;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import androidx.annotation.Nullable;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;

import vn.edu.course.foody.data.GeoMath;
import vn.edu.course.foody.data.Restaurant;

/** Google Maps universal URLs also work in a browser, independently of the embedded SDK key. */
final class MapDirections {
    private static final String BASE = "https://www.google.com/maps/";
    private static final String MAPS_PACKAGE = "com.google.android.apps.maps";

    private MapDirections() { }

    static boolean hasPoint(Restaurant place) {
        return place.latitude != null && place.longitude != null
                && GeoMath.valid(place.latitude, place.longitude);
    }

    @Nullable static String url(Restaurant place) {
        // A stored street address is a better fallback than geocoding a sample business name.
        String destination = hasPoint(place)
                ? place.latitude + "," + place.longitude : place.address.trim();
        return encodedUrl("dir/?api=1&destination=", destination);
    }

    @Nullable static String searchUrl(String address) {
        return encodedUrl("search/?api=1&query=", address.trim());
    }

    @Nullable private static String encodedUrl(String action, String value) {
        if (value.isEmpty()) return null;
        try {
            String link = BASE + action + URLEncoder.encode(value, "UTF-8").replace("+", "%20");
            return link.length() <= 2048 ? link : null;
        } catch (UnsupportedEncodingException impossible) {
            throw new AssertionError(impossible);
        }
    }

    static boolean search(Context context, String address) {
        return launch(context, searchUrl(address));
    }

    static boolean open(Context context, Restaurant place) {
        return launch(context, url(place));
    }

    private static boolean launch(Context context, @Nullable String url) {
        if (url == null) return false;
        Uri uri = Uri.parse(url);
        try {
            context.startActivity(new Intent(Intent.ACTION_VIEW, uri).setPackage(MAPS_PACKAGE));
            return true;
        } catch (ActivityNotFoundException | SecurityException unavailable) {
            try {
                context.startActivity(new Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE));
                return true;
            } catch (ActivityNotFoundException | SecurityException noBrowser) {
                return false;
            }
        }
    }
}
