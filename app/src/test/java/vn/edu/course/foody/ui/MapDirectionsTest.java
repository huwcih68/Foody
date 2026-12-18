package vn.edu.course.foody.ui;

import org.junit.Test;

import java.net.URI;
import java.net.URLDecoder;

import vn.edu.course.foody.data.Restaurant;

import static org.junit.Assert.*;

public class MapDirectionsTest {
    private Restaurant place(String address) {
        return new Restaurant(-2, "Quán", address, "", "other", false);
    }

    @Test public void usesLatitudeLongitudeInOrderWithoutLocaleFormatting() {
        Restaurant place = place("Address");
        place.latitude = 10.7788;
        place.longitude = 106.7136;
        assertEquals("https://www.google.com/maps/dir/?api=1&destination=10.7788%2C106.7136",
                MapDirections.url(place));
    }

    @Test public void incompleteOrInvalidCoordinatesFallBackToAddress() {
        Restaurant place = place(" 12/3 B  ");
        String expected = "https://www.google.com/maps/dir/?api=1&destination=12%2F3%20B";
        assertEquals(expected, MapDirections.url(place));
        place.latitude = 10.0;
        assertEquals(expected, MapDirections.url(place));
        place.longitude = Double.NaN;
        assertEquals(expected, MapDirections.url(place));
        place.longitude = 181.0;
        assertEquals(expected, MapDirections.url(place));
        place.longitude = 10.0;
        place.latitude = 106.0;
        assertEquals(expected, MapDirections.url(place));
    }

    @Test public void preservesUnicodeAndEncodesReservedCharacters() throws Exception {
        String address = "Đường 3/2, A+B #4 &origin=other? 100%";
        for (String url : new String[]{MapDirections.searchUrl(address), MapDirections.url(place(address))}) {
            URI uri = new URI(url);
            assertEquals("https", uri.getScheme());
            assertEquals("www.google.com", uri.getHost());
            assertNull(uri.getRawFragment());
            String[] parts = uri.getRawQuery().split("&");
            assertEquals(2, parts.length);
            assertEquals("api=1", parts[0]);
            assertEquals(address, URLDecoder.decode(parts[1].split("=", 2)[1], "UTF-8"));
        }
        assertTrue(MapDirections.searchUrl(address).startsWith("https://www.google.com/maps/search/?api=1&query="));
    }

    @Test public void rejectsMissingAndOversizedDestinations() {
        assertNull(MapDirections.url(place("  ")));
        assertNull(MapDirections.searchUrl(""));
        assertNull(MapDirections.searchUrl("Đ".repeat(500)));
    }
}
