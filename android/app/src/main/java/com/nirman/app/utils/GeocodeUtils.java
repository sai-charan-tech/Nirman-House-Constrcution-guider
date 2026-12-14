package com.nirman.app.utils;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

/**
 * Free, no-API-key forward geocoding using the public OpenStreetMap Nominatim search API —
 * the same service the Flutter sibling app's search bar would use with flutter_map. Used by
 * MapFragment's search field so typing "Gachibowli" (or any place name) actually moves the
 * real map there, instead of the old build's hardcoded "Hyderabad" search-bar label.
 *
 * Nominatim's usage policy requires a real identifying User-Agent on every request (it
 * silently blocks the default OkHttp UA), which is set below.
 */
public final class GeocodeUtils {
    private static final String TAG = "NIRMAN_Geocode";
    private static final String NOMINATIM_URL = "https://nominatim.openstreetmap.org/search";
    private static final OkHttpClient client = new OkHttpClient();
    private static final ExecutorService executor = Executors.newSingleThreadExecutor();
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());

    private GeocodeUtils() { }

    public static class GeoResult {
        public final double lat;
        public final double lon;
        public final String displayName;

        public GeoResult(double lat, double lon, String displayName) {
            this.lat = lat;
            this.lon = lon;
            this.displayName = displayName;
        }
    }

    public interface Callback {
        void onResult(GeoResult result);
        void onError(String message);
    }

    /** Biases results toward Hyderabad/Telangana since that's the only region NIRMAN's backend covers. */
    public static void search(String query, Callback callback) {
        if (query == null || query.trim().isEmpty()) {
            callback.onError("Enter a place to search.");
            return;
        }
        executor.execute(() -> {
            try {
                String q = query.trim();
                if (!q.toLowerCase().contains("hyderabad") && !q.toLowerCase().contains("telangana")) {
                    q = q + ", Hyderabad, Telangana, India";
                }
                String url = NOMINATIM_URL + "?format=json&limit=1&q=" + java.net.URLEncoder.encode(q, "UTF-8");
                Request request = new Request.Builder()
                        .url(url)
                        .header("User-Agent", "NIRMAN-Android/1.0 (construction-risk-assessment)")
                        .build();
                try (Response response = client.newCall(request).execute()) {
                    if (!response.isSuccessful() || response.body() == null) {
                        postError(callback, "Search failed (HTTP " + response.code() + ").");
                        return;
                    }
                    String body = response.body().string();
                    JSONArray arr = new JSONArray(body);
                    if (arr.length() == 0) {
                        postError(callback, "No results found for \"" + query + "\".");
                        return;
                    }
                    JSONObject first = arr.getJSONObject(0);
                    double lat = first.getDouble("lat");
                    double lon = first.getDouble("lon");
                    String displayName = first.optString("display_name", query);
                    GeoResult result = new GeoResult(lat, lon, displayName);
                    mainHandler.post(() -> callback.onResult(result));
                }
            } catch (IOException e) {
                Log.e(TAG, "Network error during geocode search", e);
                postError(callback, "Could not reach the search service. Check your internet connection.");
            } catch (Exception e) {
                Log.e(TAG, "Geocode parse error", e);
                postError(callback, "Search failed. Try a different query.");
            }
        });
    }

    private static void postError(Callback callback, String message) {
        mainHandler.post(() -> callback.onError(message));
    }
}
