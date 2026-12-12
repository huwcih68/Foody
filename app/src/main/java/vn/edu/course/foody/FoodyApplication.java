package vn.edu.course.foody;

import android.app.Application;

import androidx.room.Room;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import vn.edu.course.foody.data.FoodyDatabase;
import vn.edu.course.foody.data.FoodyPreferences;
import vn.edu.course.foody.data.RestaurantRepository;
import vn.edu.course.foody.reminders.RestaurantReminders;

public final class FoodyApplication extends Application {
    private final ExecutorService disk = Executors.newSingleThreadExecutor();
    private RestaurantRepository repository;
    private FoodyPreferences preferences;

    @Override
    public void onCreate() {
        super.onCreate();
        if (BuildConfig.DEBUG) {
            android.os.StrictMode.setThreadPolicy(new android.os.StrictMode.ThreadPolicy.Builder()
                    .detectDiskReads().detectDiskWrites().detectNetwork().penaltyLog().build());
            android.os.StrictMode.setVmPolicy(new android.os.StrictMode.VmPolicy.Builder()
                    .detectActivityLeaks().detectLeakedClosableObjects().penaltyLog().build());
        }
        preferences = new FoodyPreferences(this);
        FoodyDatabase database = Room.databaseBuilder(this, FoodyDatabase.class, "foody.db")
                .addMigrations(FoodyDatabase.MIGRATION_1_2, FoodyDatabase.MIGRATION_2_3,
                        FoodyDatabase.MIGRATION_3_4, FoodyDatabase.MIGRATION_4_5, FoodyDatabase.MIGRATION_5_6, FoodyDatabase.MIGRATION_6_7)
                .addCallback(FoodyDatabase.CATALOG_DATA)
                .build();
        repository = new RestaurantRepository(database.restaurantDao(), disk);
        RestaurantReminders.createChannel(this);
        RestaurantReminders.syncSchedule(this);
    }

    public RestaurantRepository repository() {
        return repository;
    }

    public FoodyPreferences preferences() {
        return preferences;
    }

    boolean isNewInstall() {
        return !getDatabasePath("foody.db").exists();
    }
}
