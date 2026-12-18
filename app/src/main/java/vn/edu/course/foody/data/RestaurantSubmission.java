package vn.edu.course.foody.data;

import org.json.JSONArray;
import org.json.JSONObject;
import java.text.Normalizer;
import java.util.*;

/** Transport/draft model, deliberately independent from Room and from a future API client. */
public final class RestaurantSubmission {
    public static final int PHOTO_LIMIT = 10;
    public String id = UUID.randomUUID().toString();
    public String name = "", address = "", phone = "", category = "", cuisine = "", description = "";
    public String signatureDishes = "", city = "", ward = "", website = "", minPrice = "", maxPrice = "", holidays = "";
    public String coverPhoto = "";
    public final ArrayList<String> photos = new ArrayList<>();
    public int openingMinutes = 480, closingMinutes = 1320, days = 127, facilities = 0, step = 0;
    public boolean allDay;

    public String fullAddress() {
        StringBuilder result = new StringBuilder(address.trim());
        if (!ward.trim().isEmpty()) result.append(", ").append(ward.trim());
        if (!city.trim().isEmpty()) result.append(", ").append(city.trim());
        return result.toString();
    }
    public String cover() { return photos.contains(coverPhoto) ? coverPhoto : photos.isEmpty() ? "" : photos.get(0); }
    public String cleanPhone() { return phone.trim().replaceAll("[- .()]", ""); }
    public boolean validPhone() { return cleanPhone().isEmpty() || cleanPhone().matches("\\+?[0-9]{7,15}"); }
    public boolean validPrices() {
        if (minPrice.isEmpty() && maxPrice.isEmpty()) return true;
        if (!minPrice.matches("[0-9]{1,9}") || !maxPrice.matches("[0-9]{1,9}")) return false;
        return Long.parseLong(minPrice) <= Long.parseLong(maxPrice);
    }
    public boolean validHours() {
        return days != 0 && openingMinutes >= 0 && openingMinutes < 1440 && closingMinutes >= 0 && closingMinutes < 1440
                && (allDay || openingMinutes != closingMinutes);
    }
    public String normalizedWebsite() {
        String value = website.trim();
        if (value.isEmpty()) return "";
        return value.contains("://") ? value : "https://" + value;
    }
    public boolean validWebsite() {
        if (website.trim().isEmpty()) return true;
        try {
            java.net.URI uri = new java.net.URI(normalizedWebsite());
            int port = uri.getPort();
            return ("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))
                    && uri.getHost() != null && uri.getHost().contains(".") && uri.getUserInfo() == null
                    && !uri.getRawAuthority().endsWith(":")
                    && (port == -1 || (port > 0 && port <= 65535));
        } catch (Exception e) { return false; }
    }
    public static String normalized(String value) {
        return Normalizer.normalize(value.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").replace('\u0111', 'd').trim().replaceAll("\\s+", " ");
    }
    public String encode() {
        try {
            JSONObject o = new JSONObject();
            o.put("formVersion", 2);
            o.put("id", id).put("name", name).put("address", address).put("phone", phone).put("category", category)
                    .put("cuisine", cuisine).put("description", description).put("signatureDishes", signatureDishes)
                    .put("city", city).put("ward", ward).put("website", website).put("minPrice", minPrice)
                    .put("maxPrice", maxPrice).put("holidays", holidays).put("coverPhoto", cover())
                    .put("photos", new JSONArray(photos)).put("openingMinutes", openingMinutes).put("closingMinutes", closingMinutes)
                    .put("days", days).put("facilities", facilities).put("step", step).put("allDay", allDay);
            return o.toString();
        } catch (org.json.JSONException impossible) { throw new IllegalStateException(impossible); }
    }
    public static RestaurantSubmission decode(String encoded) {
        RestaurantSubmission d = new RestaurantSubmission();
        if (encoded == null || encoded.isEmpty()) return d;
        try {
            JSONObject o = new JSONObject(encoded);
            String id = o.optString("id"); if (id.matches("[a-fA-F0-9-]{36}")) d.id = id;
            d.name = o.optString("name"); d.address = o.optString("address"); d.phone = o.optString("phone");
            d.category = o.optString("category"); d.cuisine = o.optString("cuisine"); d.description = o.optString("description");
            d.signatureDishes = o.optString("signatureDishes"); d.city = o.optString("city"); d.ward = o.optString("ward");
            d.website = o.optString("website"); d.minPrice = o.optString("minPrice"); d.maxPrice = o.optString("maxPrice");
            d.holidays = o.optString("holidays"); d.coverPhoto = o.optString("coverPhoto");
            d.openingMinutes = o.optInt("openingMinutes", 480); d.closingMinutes = o.optInt("closingMinutes", 1320);
            d.days = o.optInt("days", 127); d.facilities = o.optInt("facilities"); d.step = Math.max(0, Math.min(4, o.optInt("step")));
            if (o.optInt("formVersion", 1) < 2) d.step = new int[]{0, 1, 3, 4}[Math.min(3, d.step)];
            d.allDay = o.optBoolean("allDay");
            JSONArray photos = o.optJSONArray("photos");
            if (photos != null) for (int i = 0; i < Math.min(PHOTO_LIMIT, photos.length()); i++) {
                String uri = photos.optString(i); if (uri.startsWith("content://")) d.photos.add(uri);
            }
        } catch (org.json.JSONException ignored) { /* A damaged draft never changes published Room data. */ }
        return d;
    }
}
