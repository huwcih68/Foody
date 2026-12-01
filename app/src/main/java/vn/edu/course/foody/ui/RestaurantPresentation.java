package vn.edu.course.foody.ui;

import android.content.Context;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.core.content.ContextCompat;

import java.text.NumberFormat;

import vn.edu.course.foody.R;

final class RestaurantPresentation {
    private RestaurantPresentation() {}

    @DrawableRes
    static int photo(long restaurantId) {
        if (restaurantId == 3) return R.drawable.foody_hero;
        if (restaurantId == 2) return R.drawable.foody_com_tam;
        if (restaurantId == 1) return R.drawable.foody_ca_phe;
        return 0;
    }

    static String nameForTransition(long restaurantId) {
        return "restaurant_photo_" + restaurantId;
    }

    static void bindPhoto(ImageView image, View placeholder, long restaurantId) {
        int resource = photo(restaurantId);
        image.setImageResource(resource);
        image.setVisibility(resource == 0 ? View.INVISIBLE : View.VISIBLE);
        placeholder.setVisibility(resource == 0 ? View.VISIBLE : View.GONE);
        image.setTransitionName(resource == 0 ? null : nameForTransition(restaurantId));
    }

    static void bindHours(TextView view, long restaurantId) {
        if (restaurantId == 3) view.setText("06:30 – 21:00");
        else if (restaurantId == 2) view.setText("09:00 – 21:00");
        else if (restaurantId == 1) view.setText("07:00 – 22:00");
        else view.setText(R.string.unknown_hours);
    }

    static void bindScore(TextView view, double average, int count) {
        Context context = view.getContext();
        view.setTextColor(ContextCompat.getColor(context,
                count == 0 ? R.color.foody_muted : R.color.foody_accent));
        if (count == 0) {
            view.setText(R.string.no_rating);
            view.setContentDescription(null);
            return;
        }
        NumberFormat format = NumberFormat.getNumberInstance(
                context.getResources().getConfiguration().getLocales().get(0));
        format.setMinimumFractionDigits(1);
        format.setMaximumFractionDigits(1);
        String score = format.format(average);
        view.setText(context.getString(R.string.rating_summary, score, count));
        view.setContentDescription(context.getResources().getQuantityString(
                R.plurals.rating_summary_description, count, score, count));
    }
}
