package vn.edu.course.foody.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Transaction;

import java.util.List;

@Dao
public interface RestaurantDao {
    @Query("SELECT * FROM restaurants ORDER BY id DESC")
    LiveData<List<Restaurant>> observeAll();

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
