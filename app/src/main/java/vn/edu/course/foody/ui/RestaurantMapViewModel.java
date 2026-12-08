package vn.edu.course.foody.ui;

import android.Manifest;
import android.app.Application;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.os.Handler;
import android.os.Looper;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.google.android.gms.location.CurrentLocationRequest;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import vn.edu.course.foody.FoodyApplication;
import vn.edu.course.foody.R;
import vn.edu.course.foody.data.Restaurant;
import vn.edu.course.foody.data.RestaurantRepository;
import vn.edu.course.foody.data.RestaurantSummary;

public final class RestaurantMapViewModel extends AndroidViewModel {
    final RestaurantRepository repository;
    final LiveData<List<RestaurantSummary>> places;
    final MutableLiveData<Location> position = new MutableLiveData<>();
    final MutableLiveData<String> status = new MutableLiveData<>("");
    final MutableLiveData<Boolean> busy = new MutableLiveData<>(false);
    double radiusKm;
    private final ExecutorService geocoding = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private CancellationTokenSource locationTask;
    private volatile boolean cleared;
    private volatile int lookupGeneration;
    public RestaurantMapViewModel(@NonNull Application app) {
        super(app); repository = ((FoodyApplication) app).repository(); places = repository.observeAll();
    }
    boolean permitted() {
        return ContextCompat.checkSelfPermission(getApplication(), Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(getApplication(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }
    @android.annotation.SuppressLint("MissingPermission")
    void locate() {
        if (!permitted()) { position.setValue(null); return; }
        cancelLocation();
        CancellationTokenSource task = new CancellationTokenSource(); locationTask = task;
        status.setValue(getApplication().getString(R.string.map_locating));
        try {
            LocationServices.getFusedLocationProviderClient(getApplication()).getCurrentLocation(
                    new CurrentLocationRequest.Builder().setPriority(Priority.PRIORITY_BALANCED_POWER_ACCURACY)
                            .setMaxUpdateAgeMillis(0).setDurationMillis(15000).build(), task.getToken())
                    .addOnSuccessListener(fix -> {
                        if (cleared || locationTask != task || !permitted()) return;
                        locationTask = null; position.setValue(fix);
                        status.setValue(fix == null ? getApplication().getString(R.string.map_no_fix)
                                : getApplication().getString(R.string.map_fix, fix.getLatitude(), fix.getLongitude(), fix.getAccuracy()));
                    }).addOnFailureListener(error -> {
                        if (!cleared && locationTask == task) {
                            locationTask = null; status.setValue(getApplication().getString(R.string.map_no_fix));
                        }
                    });
        } catch (SecurityException e) { position.setValue(null); status.setValue(getApplication().getString(R.string.map_denied)); }
    }
    void cancelLocation() { if (locationTask != null) { locationTask.cancel(); locationTask = null; } }
    // Geocoder đồng bộ chạy trên executor, bao gồm Android trước API 33.
    void lookup(List<Restaurant> rows) {
        if (Boolean.TRUE.equals(busy.getValue()) || rows.isEmpty()) return;
        if (!Geocoder.isPresent()) { status.setValue(getApplication().getString(R.string.map_lookup_failed)); return; }
        busy.setValue(true); int generation = ++lookupGeneration;
        geocoding.execute(() -> {
            int failures = 0;
            Geocoder coder = new Geocoder(getApplication(), Locale.getDefault());
            for (int i = 0; i < rows.size() && !Thread.currentThread().isInterrupted(); i++) {
                if (generation != lookupGeneration) break;
                Restaurant row = rows.get(i); final int index = i + 1;
                main.post(() -> { if (!cleared && generation == lookupGeneration) status.setValue(getApplication().getString(R.string.map_geocoding, index, rows.size())); });
                try {
                    @SuppressWarnings("deprecation")
                    List<Address> found = coder.getFromLocationName(row.address + ", Việt Nam", 1);
                    if (found == null || found.isEmpty()) { failures++; continue; }
                    Address address = found.get(0);
                    if (!address.hasLatitude() || !address.hasLongitude()) { failures++; continue; }
                    main.post(() -> {
                        if (!cleared && generation == lookupGeneration) repository.updateCoordinates(row.id, address.getLatitude(), address.getLongitude(), ok -> {
                            if (!ok && !cleared) status.setValue(getApplication().getString(R.string.error_save));
                        });
                    });
                } catch (Exception error) { failures++; }
            }
            final int failed = failures;
            main.post(() -> { if (!cleared && generation == lookupGeneration) {
                busy.setValue(false); status.setValue(failed > 0 ? getApplication().getString(R.string.map_lookup_failed) : "Đã cập nhật tọa độ.");
            }});
        });
    }
    @Override protected void onCleared() { cleared = true; lookupGeneration++; cancelLocation(); geocoding.shutdownNow(); }
}
