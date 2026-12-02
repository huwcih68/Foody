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
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.FragmentNavigator;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.concurrent.TimeUnit;
import java.util.ArrayList;
import java.util.List;

import vn.edu.course.foody.data.RestaurantSummary;

import vn.edu.course.foody.R;

/** Featured dishes and drinks open their matching restaurant details. */
public final class HomeFragment extends Fragment {
    private CircularCarouselView carousel;
    private int renderedCategory = Integer.MIN_VALUE;
    private List<Long> renderedIds = new ArrayList<>();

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
        HomeViewModel model = new ViewModelProvider(this).get(HomeViewModel.class);
        carousel = view.findViewById(R.id.homeCategories);
        List<CircularCarouselView.Item> categories = new ArrayList<>();
        for (HomeViewModel.Category category : HomeViewModel.Category.values()) {
            categories.add(new CircularCarouselView.Item(category.photo, getText(category.label)));
        }
        carousel.setItems(categories);
        carousel.restoreSelection(model.selectedCategory());
        carousel.setOnItemSelectedListener(model::selectCategory);
        view.findViewById(R.id.homeCategoryAll).setOnClickListener(v -> {
            carousel.restoreSelection(-1);
            model.selectCategory(-1);
        });
        renderedCategory = Integer.MIN_VALUE;
        renderedIds = new ArrayList<>();
        model.state().observe(getViewLifecycleOwner(), state -> renderRestaurants(view, nav, state));
        view.findViewById(R.id.allDishes).setOnClickListener(v -> open(nav, model.filterName()));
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

    @Override public void onResume() {
        super.onResume();
        if (carousel != null) carousel.setHostActive(true);
    }

    @Override public void onPause() {
        if (carousel != null) carousel.setHostActive(false);
        super.onPause();
    }

    @Override public void onDestroyView() {
        if (carousel != null) {
            carousel.setHostActive(false);
            carousel.setOnItemSelectedListener(null);
            carousel = null;
        }
        View root = getView();
        if (root != null) {
            root.findViewById(R.id.homeDishes).animate().cancel();
            root.findViewById(R.id.homeDrinks).animate().cancel();
        }
        super.onDestroyView();
    }

    private void renderRestaurants(View root, NavController nav, HomeViewModel.State state) {
        List<Long> ids = new ArrayList<>();
        if (state.category >= 0) for (RestaurantSummary row : state.restaurants) ids.add(row.restaurant.id);
        if (renderedCategory == state.category && renderedIds.equals(ids)) return;
        boolean animate = renderedCategory != Integer.MIN_VALUE && FoodyMotion.enabled(root.getContext());
        renderedCategory = state.category;
        renderedIds = ids;
        boolean drinks = state.category >= 0 && HomeViewModel.Category.values()[state.category].filter
                == BrowseViewModel.Filter.CAFE;
        root.findViewById(R.id.homeDishesSection).setVisibility(drinks ? View.GONE : View.VISIBLE);
        root.findViewById(R.id.homeDishesScroll).setVisibility(drinks ? View.GONE : View.VISIBLE);
        root.findViewById(R.id.homeDrinksSection).setVisibility(state.category < 0 || drinks ? View.VISIBLE : View.GONE);
        root.findViewById(R.id.homeDrinksScroll).setVisibility(state.category < 0 || drinks ? View.VISIBLE : View.GONE);
        root.findViewById(R.id.homeCategoryAll).setSelected(state.category < 0);
        updateRow(root.findViewById(R.id.homeDishes), animate, () -> {
            LinearLayout row = root.findViewById(R.id.homeDishes);
            row.removeAllViews();
            if (state.category < 0) {
                addTiles(row, nav, new long[]{-2, -3, -4, -5},
                        new int[]{R.string.figma_burger, R.string.figma_pizza, R.string.figma_local_dish, R.string.figma_cake},
                        new int[]{R.string.figma_burger_place, R.string.figma_pizza_place, R.string.figma_local_place, R.string.figma_cake_place});
            } else if (!drinks) addFilteredTiles(row, nav, state.restaurants);
        });
        updateRow(root.findViewById(R.id.homeDrinks), animate, () -> {
            LinearLayout row = root.findViewById(R.id.homeDrinks);
            row.removeAllViews();
            if (state.category < 0) {
                addTiles(row, nav, new long[]{-6, -7, -8, -9},
                        new int[]{R.string.figma_coffee, R.string.figma_milkshake, R.string.figma_cappuccino, R.string.figma_mango},
                        new int[]{R.string.figma_coffee_place, R.string.figma_milkshake_place, R.string.figma_cappuccino_place, R.string.figma_mango_place});
            } else if (drinks) addFilteredTiles(row, nav, state.restaurants);
        });
    }

    private void updateRow(LinearLayout row, boolean animate, Runnable bind) {
        row.animate().cancel();
        if (!animate || row.getVisibility() != View.VISIBLE || !row.isShown()) {
            bind.run(); row.setAlpha(1); row.setTranslationY(0); return;
        }
        row.animate().alpha(0).translationY(-dp(6)).setStartDelay(0).setDuration(100)
                .withEndAction(() -> {
                    bind.run();
                    if (row.getParent() instanceof android.widget.HorizontalScrollView)
                        ((android.widget.HorizontalScrollView) row.getParent()).scrollTo(0, 0);
                    row.setTranslationY(dp(10));
                    row.animate().alpha(1).translationY(0).setDuration(260)
                            .setInterpolator(new android.view.animation.PathInterpolator(.2f, 0, 0, 1)).start();
                }).start();
    }

    private void addFilteredTiles(LinearLayout row, NavController nav, List<RestaurantSummary> restaurants) {
        if (restaurants.isEmpty()) {
            TextView empty = new TextView(requireContext());
            empty.setText(R.string.empty);
            empty.setTextColor(requireContext().getColor(R.color.figma_muted));
            empty.setTextSize(16);
            empty.setPadding(0, dp(24), dp(16), dp(24));
            row.addView(empty);
            return;
        }
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (RestaurantSummary summary : restaurants) {
            View tile = inflater.inflate(R.layout.item_home_tile, row, false);
            ImageView photo = tile.findViewById(R.id.tilePhoto);
            int image = RestaurantPresentation.photo(summary.restaurant.id);
            photo.setImageResource(image);
            photo.setTransitionName(RestaurantPresentation.nameForTransition(summary.restaurant.id));
            if (image == 0) photo.setContentDescription(getString(R.string.no_photo));
            ((TextView) tile.findViewById(R.id.tileTitle)).setText(summary.restaurant.name);
            ((TextView) tile.findViewById(R.id.tileSubtitle)).setText(summary.restaurant.address);
            tile.setContentDescription(summary.restaurant.name + ", " + summary.restaurant.address);
            tile.setOnClickListener(v -> openDetail(nav, summary.restaurant.id, photo));
            row.addView(tile);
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
        if (FoodyMotion.enabled(photo.getContext()) && photo.getVisibility() == View.VISIBLE
                && photo.getDrawable() != null) {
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
