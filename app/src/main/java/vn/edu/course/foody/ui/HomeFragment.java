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



import java.util.concurrent.TimeUnit;
import java.util.ArrayList;
import java.util.List;

import vn.edu.course.foody.data.RestaurantSummary;

import vn.edu.course.foody.R;

/** Featured dishes and drinks open their matching restaurant details. */
public final class HomeFragment extends Fragment {
    private CircularCarouselView carousel;
    private int renderedCategory = Integer.MIN_VALUE;
    private final int[] horizontalOffsets = new int[3];

    public HomeFragment() { super(R.layout.fragment_home); }

    @Override public void onViewCreated(@NonNull View view, Bundle savedState) {
        if (savedState != null && FoodyMotion.enabled(requireContext())) {
            postponeEnterTransition(500, TimeUnit.MILLISECONDS);
            OneShotPreDrawListener.add(view, this::startPostponedEnterTransition);
        }
        NavController nav = NavHostFragment.findNavController(this);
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
        android.widget.ScrollView scroll = view.findViewById(R.id.homeScroll);
        scroll.setOnScrollChangeListener((v, x, y, ox, oy) -> {
            ImageView cover = view.findViewById(R.id.homeFeaturePhoto);
            cover.setTranslationY(FoodyMotion.enabled(v.getContext()) ? Math.min(dp(28), y * .12f) : 0);
        });
        renderedCategory = Integer.MIN_VALUE;
        if (savedState != null) {
            int[] restored = savedState.getIntArray("homeHorizontalOffsets");
            if (restored != null) System.arraycopy(restored, 0, horizontalOffsets, 0, Math.min(3, restored.length));
        }
        model.state().observe(getViewLifecycleOwner(), state -> renderRestaurants(view, nav, state));
        view.findViewById(R.id.allDishes).setOnClickListener(v -> open(nav, model.filterName()));
        view.findViewById(R.id.allDrinks).setOnClickListener(v -> open(nav, model.filterName()));
        view.findViewById(R.id.homeSearch).setOnClickListener(v ->
                ((vn.edu.course.foody.MainActivity) requireActivity()).openSearch());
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
            captureScroll(root);
            root.findViewById(R.id.homeDishes).animate().cancel();
            root.findViewById(R.id.homeDrinks).animate().cancel();
        }
        super.onDestroyView();
    }

    @Override public void onSaveInstanceState(@NonNull Bundle out) {
        if (getView() != null) captureScroll(getView());
        out.putIntArray("homeHorizontalOffsets", horizontalOffsets);
        super.onSaveInstanceState(out);
    }

    private void captureScroll(View root) {
        int[] ids = {R.id.homeDishes, R.id.homeDrinks, R.id.homeSaved};
        for (int i = 0; i < ids.length; i++)
            horizontalOffsets[i] = ((View) root.findViewById(ids[i]).getParent()).getScrollX();
    }

    private void renderRestaurants(View root, NavController nav, HomeViewModel.State state) {
        root.findViewById(R.id.homeLoading).setVisibility(state.loading ? View.VISIBLE : View.GONE);
        root.findViewById(R.id.homeScroll).setVisibility(state.loading ? View.GONE : View.VISIBLE);
        if (state.loading) return;
        List<RestaurantSummary> ranked = new ArrayList<>(state.restaurants);
        ranked.sort((a, b) -> Double.compare(b.ratingAverage, a.ratingAverage));
        List<RestaurantSummary> recent = new ArrayList<>(state.restaurants);
        recent.sort((a, b) -> Long.compare(b.restaurant.id, a.restaurant.id));
        List<RestaurantSummary> saved = new ArrayList<>();
        for (RestaurantSummary row : state.restaurants) if (row.restaurant.favorite) saved.add(row);
        boolean animate = renderedCategory != Integer.MIN_VALUE && renderedCategory != state.category;
        if (animate) java.util.Arrays.fill(horizontalOffsets, 0);
        renderedCategory = state.category;
        root.findViewById(R.id.homeCategoryAll).setSelected(state.category < 0);
        updateRow(root.findViewById(R.id.homeDishes), animate, () -> {
            LinearLayout row = root.findViewById(R.id.homeDishes); row.removeAllViews();
            addFilteredTiles(row, nav, ranked.subList(0, Math.min(6, ranked.size())));
        });
        updateRow(root.findViewById(R.id.homeDrinks), animate, () -> {
            LinearLayout row = root.findViewById(R.id.homeDrinks); row.removeAllViews();
            addFilteredTiles(row, nav, recent.subList(0, Math.min(6, recent.size())));
        });
        LinearLayout savedRow = root.findViewById(R.id.homeSaved); savedRow.removeAllViews();
        root.findViewById(R.id.homeSavedSection).setVisibility(saved.isEmpty() ? View.GONE : View.VISIBLE);
        addFilteredTiles(savedRow, nav, saved.subList(0, Math.min(6, saved.size())));
        int[] rowIds = {R.id.homeDishes, R.id.homeDrinks, R.id.homeSaved};
        for (int i = 0; i < rowIds.length; i++) {
            final int offset = horizontalOffsets[i];
            android.widget.HorizontalScrollView container = (android.widget.HorizontalScrollView) root.findViewById(rowIds[i]).getParent();
            container.post(() -> { if (container.isAttachedToWindow()) container.scrollTo(offset, 0); });
        }
        View feature = root.findViewById(R.id.homeFeature);
        feature.setVisibility(ranked.isEmpty() ? View.GONE : View.VISIBLE);
        if (!ranked.isEmpty()) {
            RestaurantSummary best = ranked.get(0);
            ImageView photo = root.findViewById(R.id.homeFeaturePhoto);
            photo.setTag(null);
            photo.setImageResource(RestaurantPresentation.photo(best.restaurant.id));
            if (!best.restaurant.coverPhoto.isEmpty()) vn.edu.course.foody.data.ContributionPhotos.load(photo, best.restaurant.coverPhoto, 900);

            ((TextView) root.findViewById(R.id.homeFeatureName)).setText(best.restaurant.name);
            feature.setContentDescription(getString(R.string.home_featured) + ", " + best.restaurant.name);
            feature.setOnClickListener(v -> openDetail(nav, best.restaurant.id, photo));
            FoodyMotion.press(feature);
        }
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
            FoodyTypography.apply(empty);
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
            photo.setTag(null);
            photo.setImageResource(image);
            if (!summary.restaurant.coverPhoto.isEmpty()) vn.edu.course.foody.data.ContributionPhotos.load(photo, summary.restaurant.coverPhoto, 600);

            if (image == 0) photo.setContentDescription(getString(R.string.no_photo));
            ((TextView) tile.findViewById(R.id.tileTitle)).setText(summary.restaurant.name);
            RestaurantPresentation.bindScore(tile.findViewById(R.id.tileScore), summary.ratingAverage, summary.ratingCount);
            ((TextView) tile.findViewById(R.id.tileSubtitle)).setText(getString(Cuisine.fromKey(summary.restaurant.category).label) + " ? " + summary.restaurant.address);
            tile.setContentDescription(summary.restaurant.name + ", " + summary.restaurant.address);
            tile.setOnClickListener(v -> openDetail(nav, summary.restaurant.id, photo));
            FoodyMotion.press(tile);
            row.addView(tile);
            FoodyMotion.enter(tile, 12, Math.min(4, row.getChildCount() - 1) * 55L);
        }
    }

    private void openDetail(NavController nav, long restaurantId, ImageView photo) {
        if (nav.getCurrentDestination() == null ||
                nav.getCurrentDestination().getId() != R.id.homeFragment) return;
        photo.setTransitionName(RestaurantPresentation.nameForTransition(restaurantId));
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
        ((vn.edu.course.foody.MainActivity) requireActivity()).openBrowse(filter);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
