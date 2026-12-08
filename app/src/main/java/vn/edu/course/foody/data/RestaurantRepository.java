package vn.edu.course.foody.data;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.lifecycle.LiveData;

import java.util.List;
import java.util.concurrent.Executor;

public final class RestaurantRepository {
    public interface WriteResult {
        void onComplete(boolean success);
    }
    public interface PublishResult { void onComplete(long id, boolean duplicate, boolean success); }

    public void publish(RestaurantSubmission submission, String owner, PublishResult result) {
        // Freeze mutable draft data before handing it to the serial database executor.
        RestaurantSubmission snapshot = RestaurantSubmission.decode(submission.encode());
        disk.execute(() -> {
            try { long id = dao.publish(snapshot, owner); main.post(() -> result.onComplete(id, false, true)); }
            catch (RestaurantDao.DuplicateRestaurant duplicate) { main.post(() -> result.onComplete(duplicate.id, true, false)); }
            catch (RuntimeException e) { Log.e("FoodyRepository", "Publish failed", e); main.post(() -> result.onComplete(0, false, false)); }
        });
    }

    private final RestaurantDao dao;
    private final Executor disk;
    private final Handler main = new Handler(Looper.getMainLooper());

    public RestaurantRepository(RestaurantDao dao, Executor disk) {
        this.dao = dao;
        this.disk = disk;
    }

    public LiveData<List<RestaurantSummary>> observeAll() {
        return dao.observeAll();
    }

    public LiveData<RestaurantDetails> observeDetails(long id) {
        return dao.observeDetails(id);
    }

    @androidx.annotation.WorkerThread
    public Restaurant pickReminderRestaurant() {
        return dao.pickReminderRestaurant();
    }

    public void addRestaurant(Restaurant restaurant, WriteResult result) {
        write(() -> dao.insert(restaurant), result);
    }

    public void toggleFavorite(long id, WriteResult result) {
        write(() -> dao.toggleFavorite(id), result);
    }

    public void addReview(Review review, WriteResult result) {
        write(() -> dao.insertReview(review), result);
    }

    public void updateCoordinates(long id, double latitude, double longitude, WriteResult result) {
        if (!GeoMath.valid(latitude, longitude)) { result.onComplete(false); return; }
        write(() -> {
            if (dao.updateCoordinates(id, latitude, longitude) != 1)
                throw new IllegalArgumentException("Restaurant missing");
        }, result);
    }

    private void write(Runnable operation, WriteResult result) {
        disk.execute(() -> {
            try {
                operation.run();
                main.post(() -> result.onComplete(true));
            } catch (RuntimeException error) {
                Log.e("FoodyRepository", "Could not write to Room", error);
                main.post(() -> result.onComplete(false));
            }
        });
    }
}
