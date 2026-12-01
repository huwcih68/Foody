package vn.edu.course.foody.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "reviews",
        foreignKeys = @ForeignKey(entity = Restaurant.class, parentColumns = "id",
                childColumns = "restaurantId", onDelete = ForeignKey.CASCADE),
        indices = @Index("restaurantId"))
public class Review {
    @PrimaryKey(autoGenerate = true)
    public final long id;
    public final long restaurantId;
    public final int rating;
    @NonNull public final String comment;

    public Review(long id, long restaurantId, int rating, @NonNull String comment) {
        this.id = id;
        this.restaurantId = restaurantId;
        this.rating = rating;
        this.comment = comment;
    }
}
