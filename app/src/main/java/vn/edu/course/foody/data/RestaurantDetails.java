package vn.edu.course.foody.data;

import androidx.room.Embedded;
import androidx.room.Relation;

import java.util.List;

public class RestaurantDetails {
    @Embedded public Restaurant restaurant;
    @Relation(parentColumn = "id", entityColumn = "restaurantId")
    public List<Dish> dishes;
    @Relation(parentColumn = "id", entityColumn = "restaurantId")
    public List<Review> reviews;
    @Relation(parentColumn = "id", entityColumn = "restaurantId")
    public RestaurantInfo info;
}
