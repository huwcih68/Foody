package vn.edu.course.foody.data;

import androidx.room.Embedded;

public final class RestaurantSummary {
    @Embedded public Restaurant restaurant;
    public double ratingAverage;
    public int ratingCount;
}
