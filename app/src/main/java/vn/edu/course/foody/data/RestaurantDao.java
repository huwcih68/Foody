package vn.edu.course.foody.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Transaction;

import java.util.List;

@Dao
public interface RestaurantDao {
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

    @Insert
    long insert(Restaurant restaurant);

    @Insert
    void insertReview(Review review);

    @Query("UPDATE restaurants SET favorite = NOT favorite WHERE id = :id")
    void toggleFavorite(long id);
}
