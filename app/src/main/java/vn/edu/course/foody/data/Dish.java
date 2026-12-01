package vn.edu.course.foody.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "dishes",
        foreignKeys = @ForeignKey(entity = Restaurant.class, parentColumns = "id",
                childColumns = "restaurantId", onDelete = ForeignKey.CASCADE),
        indices = @Index("restaurantId"))
public class Dish {
    @PrimaryKey(autoGenerate = true)
    public final long id;
    public final long restaurantId;
    @NonNull public final String name;
    public final int price;

    public Dish(long id, long restaurantId, @NonNull String name, int price) {
        this.id = id;
        this.restaurantId = restaurantId;
        this.name = name;
        this.price = price;
    }
}
