package vn.edu.course.foody.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "restaurants")
public class Restaurant {
    @PrimaryKey(autoGenerate = true)
    public final long id;
    @NonNull public final String name;
    @NonNull public final String address;
    @NonNull public final String phone;
    @NonNull public final String category;
    public final boolean favorite;
    @androidx.room.ColumnInfo(defaultValue = "''")
    @NonNull public String coverPhoto = "";

    public Double latitude;
    public Double longitude;

    public Restaurant(long id, @NonNull String name, @NonNull String address,
                      @NonNull String phone, @NonNull String category, boolean favorite) {
        this.id = id;
        this.name = name;
        this.address = address;
        this.phone = phone;
        this.category = category;
        this.favorite = favorite;
    }
}
