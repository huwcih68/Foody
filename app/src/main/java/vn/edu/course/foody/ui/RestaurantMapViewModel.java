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
    double radiusKm;
    private CancellationTokenSource locationTask;
    private volatile boolean cleared;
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
        android.location.LocationManager manager = (android.location.LocationManager) getApplication().getSystemService(android.content.Context.LOCATION_SERVICE);
        if (manager != null && !androidx.core.location.LocationManagerCompat.isLocationEnabled(manager)) {
            status.setValue(getApplication().getString(R.string.map_gps_off)); return;
        }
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
    @Override protected void onCleared() { cleared = true; cancelLocation(); }
}
