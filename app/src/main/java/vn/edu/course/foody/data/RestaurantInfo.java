package vn.edu.course.foody.data;

import androidx.annotation.NonNull;
import androidx.room.*;

@Entity(tableName = "restaurant_info", foreignKeys = @ForeignKey(entity = Restaurant.class,
        parentColumns = "id", childColumns = "restaurantId", onDelete = ForeignKey.CASCADE),
        indices = @Index(value = "submissionId", unique = true))
public final class RestaurantInfo {
    @PrimaryKey public final long restaurantId;
    @NonNull public final String submissionId;
    @NonNull public final String ownerId;
    @NonNull public final String payload;
    public final long createdAt;
    public RestaurantInfo(long restaurantId, @NonNull String submissionId, @NonNull String ownerId,
                          @NonNull String payload, long createdAt) {
        this.restaurantId = restaurantId; this.submissionId = submissionId; this.ownerId = ownerId;
        this.payload = payload; this.createdAt = createdAt;
    }
}
