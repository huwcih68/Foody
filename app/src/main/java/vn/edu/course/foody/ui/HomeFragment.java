package vn.edu.course.foody.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.view.OneShotPreDrawListener;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.fragment.FragmentNavigator;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.concurrent.TimeUnit;

import vn.edu.course.foody.R;

/** Featured dishes and drinks open their matching restaurant details. */
public final class HomeFragment extends Fragment {
    public HomeFragment() { super(R.layout.fragment_home); }

    @Override public void onViewCreated(@NonNull View view, Bundle savedState) {
        if (savedState != null && FoodyMotion.enabled(requireContext())) {
            postponeEnterTransition(500, TimeUnit.MILLISECONDS);
            OneShotPreDrawListener.add(view, this::startPostponedEnterTransition);
        }
        NavController nav = NavHostFragment.findNavController(this);
        BottomNavigationView bottom = view.findViewById(R.id.bottomNav);
        bottom.setSelectedItemId(R.id.tabHome);
        bottom.setOnItemSelectedListener(item -> {
            if (item.getItemId() == R.id.tabHome) return true;
            if (item.getItemId() == R.id.tabProfile) {
                nav.navigate(R.id.profileFragment);
            } else {
                open(nav, item.getItemId() == R.id.tabSaved ? "SAVED" : null);
            }
            return true;
        });
        addCategories(view.findViewById(R.id.homeCategories), nav);
        addTiles(view.findViewById(R.id.homeDishes), nav,
                new long[]{-2, -3, -4, -5},
                new int[]{R.string.figma_burger, R.string.figma_pizza,
                        R.string.figma_local_dish, R.string.figma_cake},
                new int[]{R.string.figma_burger_place, R.string.figma_pizza_place,
                        R.string.figma_local_place, R.string.figma_cake_place});
        addTiles(view.findViewById(R.id.homeDrinks), nav,
                new long[]{-6, -7, -8, -9},
                new int[]{R.string.figma_coffee, R.string.figma_milkshake,
                        R.string.figma_cappuccino, R.string.figma_mango},
                new int[]{R.string.figma_coffee_place, R.string.figma_milkshake_place,
                        R.string.figma_cappuccino_place, R.string.figma_mango_place});
        view.findViewById(R.id.allDishes).setOnClickListener(v -> open(nav, null));
        view.findViewById(R.id.allDrinks).setOnClickListener(v -> open(nav, "CAFE"));
        view.findViewById(R.id.homeSearch).setOnClickListener(v -> open(nav, null));
        view.findViewById(R.id.homeSettings).setOnClickListener(v -> nav.navigate(R.id.profileFragment));
        for (int id : new int[]{R.id.allDishes, R.id.allDrinks,
                R.id.homeSearch, R.id.homeSettings}) {
            FoodyMotion.press(view.findViewById(id));
        }
        if (savedState == null) {
            FoodyMotion.enter(view.findViewById(R.id.homeSettings), -12, 0);
            FoodyMotion.enter(view.findViewById(R.id.homeSearch), 12, 90);
            FoodyMotion.enter(view.findViewById(R.id.homeCategories), 16, 130);
            FoodyMotion.enter(view.findViewById(R.id.homeDishes), 18, 190);
            FoodyMotion.enter(view.findViewById(R.id.homeDrinks), 18, 240);
        }
    }

    private void addCategories(LinearLayout row, NavController nav) {
        int[] photos = {R.drawable.foody_category_local_real,
                R.drawable.foody_category_fast_real, R.drawable.foody_category_drink_real,
                R.drawable.foody_category_breakfast_real, R.drawable.foody_category_lunch_real,
                R.drawable.foody_category_dinner_real};
        int[] labels = {R.string.figma_local, R.string.figma_fast, R.string.figma_drink,
                R.string.figma_breakfast, R.string.figma_lunch, R.string.figma_dinner};
        String[] filters = {"RICE", "OTHER", "CAFE", "NOODLES", "RICE", "OTHER"};
        int margin = dp(12);
        for (int i = 0; i < photos.length; i++) {
            LinearLayout tile = new LinearLayout(requireContext());
            tile.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams tileParams = new LinearLayout.LayoutParams(dp(100), -2);
            tileParams.rightMargin = margin;
            row.addView(tile, tileParams);
            ImageView photo = new ImageView(requireContext());
            photo.setImageResource(photos[i]);
            photo.setScaleType(ImageView.ScaleType.CENTER_CROP);
            photo.setBackgroundResource(R.drawable.figma_category_background);
            photo.setClipToOutline(true);
            tile.addView(photo, new LinearLayout.LayoutParams(dp(100), dp(100)));
            TextView label = new TextView(requireContext());
            label.setText(labels[i]);
            label.setTextSize(14);
            label.setTextColor(requireContext().getColor(R.color.figma_ink));
            label.setGravity(android.view.Gravity.CENTER);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = dp(8);
            tile.addView(label, lp);
            String filter = filters[i];
            tile.setOnClickListener(v -> open(nav, filter));
            tile.setContentDescription(getString(labels[i]));
            FoodyMotion.press(tile);
        }
    }

    private void addTiles(LinearLayout row, NavController nav, long[] restaurantIds,
                          int[] titles, int[] subtitles) {
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (int i = 0; i < restaurantIds.length; i++) {
            View tile = inflater.inflate(R.layout.item_home_tile, row, false);
            long restaurantId = restaurantIds[i];
            ImageView photo = tile.findViewById(R.id.tilePhoto);
            photo.setImageResource(RestaurantPresentation.photo(restaurantId));
            photo.setTransitionName(RestaurantPresentation.nameForTransition(restaurantId));
            ((TextView) tile.findViewById(R.id.tileTitle)).setText(titles[i]);
            ((TextView) tile.findViewById(R.id.tileSubtitle)).setText(subtitles[i]);
            tile.setContentDescription(getString(titles[i]) + ", " + getString(subtitles[i]));
            tile.setOnClickListener(v -> openDetail(nav, restaurantId, photo));
            row.addView(tile);
        }
    }

    private void openDetail(NavController nav, long restaurantId, ImageView photo) {
        if (nav.getCurrentDestination() == null ||
                nav.getCurrentDestination().getId() != R.id.homeFragment) return;
        Bundle args = new Bundle();
        args.putLong("restaurantId", restaurantId);
        if (FoodyMotion.enabled(photo.getContext()) && photo.getVisibility() == View.VISIBLE) {
            args.putBoolean("sharedPhoto", true);
            FragmentNavigator.Extras extras = new FragmentNavigator.Extras.Builder()
                    .addSharedElement(photo, RestaurantPresentation.nameForTransition(restaurantId))
                    .build();
            nav.navigate(R.id.homeToDetail, args, null, extras);
        } else {
            nav.navigate(R.id.homeToDetail, args);
        }
    }

    private void open(NavController nav, String filter) {
        if (nav.getCurrentDestination() == null ||
                nav.getCurrentDestination().getId() != R.id.homeFragment) return;
        Bundle args = new Bundle();
        if (filter != null) args.putString("initialFilter", filter);
        nav.navigate(R.id.homeToBrowse, args);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
