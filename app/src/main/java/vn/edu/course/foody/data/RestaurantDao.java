package vn.edu.course.foody.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Transaction;

import java.util.List;

@Dao
public interface RestaurantDao {
    @Query("SELECT * FROM restaurants")
    List<Restaurant> readAll();

    @Query("SELECT * FROM restaurant_info WHERE submissionId = :submissionId LIMIT 1")
    RestaurantInfo findSubmission(String submissionId);

    @Insert void insertInfo(RestaurantInfo info);

    @Query("DELETE FROM restaurants WHERE id = :id AND EXISTS (SELECT 1 FROM restaurant_info WHERE restaurantId = :id AND ownerId = :owner)")
    int deleteOwned(long id, String owner);

    final class DuplicateRestaurant extends RuntimeException {
        public final long id;
        public DuplicateRestaurant(long id) { super("Possible duplicate restaurant"); this.id = id; }
    }

    @Transaction
    default long publish(RestaurantSubmission submission, String owner) {
        RestaurantInfo prior = findSubmission(submission.id);
        if (prior != null) {
            if (!prior.ownerId.equals(owner)) throw new SecurityException("Submission owner mismatch");
            return prior.restaurantId;
        }
        if (submission.name.trim().isEmpty() || submission.address.trim().isEmpty() || submission.photos.isEmpty()
                || submission.photos.size() > RestaurantSubmission.PHOTO_LIMIT
                || !java.util.Arrays.asList("noodles", "rice", "cafe", "other").contains(submission.category)
                || !submission.validPhone() || !submission.validPrices()
                || !submission.validHours() || !submission.validWebsite()) throw new IllegalArgumentException("Invalid contribution");
        String name = RestaurantSubmission.normalized(submission.name);
        String address = RestaurantSubmission.normalized(submission.fullAddress());
        for (Restaurant row : readAll()) if (name.equals(RestaurantSubmission.normalized(row.name))
                && address.equals(RestaurantSubmission.normalized(row.address))) throw new DuplicateRestaurant(row.id);
        Restaurant row = new Restaurant(0, submission.name.trim(), submission.fullAddress(),
                submission.cleanPhone(), submission.category, false);
        row.coverPhoto = submission.cover();
        long id = insert(row);
        insertInfo(new RestaurantInfo(id, submission.id, owner, submission.encode(), System.currentTimeMillis()));
        return id;
    }
    // Blocking query for WorkManager only. Pick a favourite if any exist.
    @Query("SELECT * FROM restaurants ORDER BY favorite DESC, RANDOM() LIMIT 1")
    Restaurant pickReminderRestaurant();

    @Query("SELECT restaurants.*, COALESCE(AVG(reviews.rating), 0) AS ratingAverage, "
            + "COUNT(reviews.id) AS ratingCount FROM restaurants "
            + "LEFT JOIN reviews ON reviews.restaurantId = restaurants.id "
            + "GROUP BY restaurants.id ORDER BY restaurants.id DESC")
    LiveData<List<RestaurantSummary>> observeAll();

    @Transaction
    @Query("SELECT * FROM restaurants WHERE id = :id")
    LiveData<RestaurantDetails> observeDetails(long id);

    @Query("UPDATE restaurants SET latitude = :latitude, longitude = :longitude WHERE id = :id")
    int updateCoordinates(long id, double latitude, double longitude);

    @Insert
    long insert(Restaurant restaurant);

    @Insert
    void insertReview(Review review);

    @Query("UPDATE restaurants SET favorite = NOT favorite WHERE id = :id")
    void toggleFavorite(long id);
}
