package vn.edu.course.foody;

import android.app.Application;

import androidx.room.Room;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import vn.edu.course.foody.data.FoodyDatabase;
import vn.edu.course.foody.data.FoodyPreferences;
import vn.edu.course.foody.data.RestaurantRepository;

public final class FoodyApplication extends Application {
    private final ExecutorService disk = Executors.newSingleThreadExecutor();
    private RestaurantRepository repository;
    private FoodyPreferences preferences;

    @Override
    public void onCreate() {
        super.onCreate();
        FoodyDatabase database = Room.databaseBuilder(this, FoodyDatabase.class, "foody.db")
                .addCallback(FoodyDatabase.SAMPLE_DATA)
                .build();
        repository = new RestaurantRepository(database.restaurantDao(), disk);
        preferences = new FoodyPreferences(this);
    }

    public RestaurantRepository repository() {
        return repository;
    }

    public FoodyPreferences preferences() {
        return preferences;
    }
}
