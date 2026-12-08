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

    static void bindPhoto(ImageView image, View placeholder, vn.edu.course.foody.data.Restaurant restaurant) {
        image.setTag(null);
        if (restaurant.coverPhoto.isEmpty()) { bindPhoto(image, placeholder, restaurant.id); return; }
        image.setVisibility(View.VISIBLE); placeholder.setVisibility(View.GONE);
        image.setTransitionName(nameForTransition(restaurant.id));
        vn.edu.course.foody.data.ContributionPhotos.load(image, restaurant.coverPhoto, 1000);
    }

    @DrawableRes
    static int photo(long restaurantId) {
        if (restaurantId == 3) return R.drawable.foody_pho_real;
        if (restaurantId == 2) return R.drawable.foody_com_tam;
        if (restaurantId == 1) return R.drawable.foody_ca_phe;
        if (restaurantId == -1) return R.drawable.foody_chay_real;
        if (restaurantId == -2) return R.drawable.foody_burger_real;
        if (restaurantId == -3) return R.drawable.foody_pizza_real;
        if (restaurantId == -4) return R.drawable.foody_com_bep_viet_real;
        if (restaurantId == -5) return R.drawable.foody_cake_real;
        if (restaurantId == -6) return R.drawable.foody_coffee_hy_vong_real;
        if (restaurantId == -7) return R.drawable.foody_milkshake_real;
        if (restaurantId == -8) return R.drawable.foody_cappuccino_real;
        if (restaurantId == -9) return R.drawable.foody_mango_real;
        if (restaurantId == -10) return R.drawable.foody_bun_bo_real;
        if (restaurantId == -11) return R.drawable.foody_pho_sang_real;
        if (restaurantId == -12) return R.drawable.foody_com_co_ba_real;
        if (restaurantId == -13) return R.drawable.foody_bun_bo_hem_real;
        if (restaurantId == -14) return R.drawable.foody_coffee_ban_cong_real;
        if (restaurantId == -15) return R.drawable.foody_cake_cuoi_hem_real;
        if (restaurantId == -16) return R.drawable.foody_burger_bep_nho_real;
        if (restaurantId == -17) return R.drawable.figma_dish_burger;
        if (restaurantId == -18) return R.drawable.figma_dish_cake;
        if (restaurantId == -19) return R.drawable.figma_dish_local;
        if (restaurantId == -20) return R.drawable.figma_dish_pizza;
        if (restaurantId == -21) return R.drawable.figma_drink_cappuccino;
        if (restaurantId == -22) return R.drawable.figma_drink_coffee;
        if (restaurantId == -23) return R.drawable.figma_drink_mango;
        if (restaurantId == -24) return R.drawable.figma_drink_milkshake;
        if (restaurantId == -25) return R.drawable.figma_category_local;
        if (restaurantId == -26) return R.drawable.figma_category_lunch;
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
        bindStar(view, count > 0);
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

    static void bindStar(TextView view, boolean visible) {
        android.graphics.drawable.Drawable star = visible
                ? ContextCompat.getDrawable(view.getContext(), R.drawable.ic_foody_star_full).mutate() : null;
        if (star != null) {
            int size = Math.round(view.getTextSize());
            star.setBounds(0, 0, size, size);
            star.setTint(view.getContext().getColor(R.color.foody_primary));
        }
        view.setCompoundDrawablesRelative(star, null, null, null);
        view.setCompoundDrawablePadding(Math.round(4 * view.getResources().getDisplayMetrics().density));
    }
}
