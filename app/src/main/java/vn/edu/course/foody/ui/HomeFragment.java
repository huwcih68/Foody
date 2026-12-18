package vn.edu.course.foody.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.view.OneShotPreDrawListener;
import androidx.core.view.ViewCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import vn.edu.course.foody.FoodyApplication;
import vn.edu.course.foody.R;
import vn.edu.course.foody.data.ContributionPhotos;
import vn.edu.course.foody.data.Restaurant;
import vn.edu.course.foody.data.RestaurantSummary;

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
        for (int id : new int[]{R.id.homeHeadline, R.id.homeCategoryTitle, R.id.homeSavedTitle,
                R.id.homeTopTitle, R.id.homeNewTitle}) {
            ViewCompat.setAccessibilityHeading(view.findViewById(id), true);
        }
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
        if (savedState != null) {
            int[] restored = savedState.getIntArray("homeHorizontalOffsets");
            if (restored != null) System.arraycopy(restored, 0, horizontalOffsets, 0, Math.min(3, restored.length));
        }
        model.state().observe(getViewLifecycleOwner(), state -> renderRestaurants(view, nav, state));
        view.findViewById(R.id.allDishes).setOnClickListener(v -> open(nav, model.filterName()));
        view.findViewById(R.id.allDrinks).setOnClickListener(v -> open(nav, model.filterName()));
        LiquidGlassLayout search = view.findViewById(R.id.homeSearch);
        search.setCornerRadiusDp(28);
        search.setOnClickListener(v -> {
            if (canNavigate(nav)) ((vn.edu.course.foody.MainActivity) requireActivity()).openSearch();
        });
        view.findViewById(R.id.homeSettings).setOnClickListener(v -> {
            if (canNavigate(nav)) nav.navigate(R.id.profileFragment);
        });
        for (int id : new int[]{R.id.allDishes, R.id.allDrinks,
                R.id.homeSearch, R.id.homeCategoryAll, R.id.homeSettings}) {
            FoodyMotion.press(view.findViewById(id));
        }
        if (savedState == null) FoodyMotion.enter(view.findViewById(R.id.homeScroll), 8, 0);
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
        boolean first = renderedCategory == Integer.MIN_VALUE;
        boolean animate = !first && renderedCategory != state.category;
        if (animate) java.util.Arrays.fill(horizontalOffsets, 0);
        else if (!first) captureScroll(root);
        renderedCategory = state.category;
        root.findViewById(R.id.homeCategoryAll).setSelected(state.category < 0);
        updateRow(root.findViewById(R.id.homeDishes), animate, () -> {
            LinearLayout row = root.findViewById(R.id.homeDishes);
            addFilteredTiles(row, nav, ranked.subList(0, Math.min(6, ranked.size())));
        });
        updateRow(root.findViewById(R.id.homeDrinks), animate, () -> {
            LinearLayout row = root.findViewById(R.id.homeDrinks);
            addFilteredTiles(row, nav, recent.subList(0, Math.min(6, recent.size())));
        });
        LinearLayout savedRow = root.findViewById(R.id.homeSaved);
        if (!first && !animate && savedRow.isShown() && savedRow.getChildCount() != Math.min(6, saved.size())
                && FoodyMotion.enabled(requireContext())) {
            android.transition.TransitionManager.beginDelayedTransition(savedRow,
                    new android.transition.AutoTransition().setDuration(140));
        }
        root.findViewById(R.id.homeSavedSection).setVisibility(saved.isEmpty() ? View.GONE : View.VISIBLE);
        addFilteredTiles(savedRow, nav, saved.subList(0, Math.min(6, saved.size())));
        int[] rowIds = {R.id.homeDishes, R.id.homeDrinks, R.id.homeSaved};
        for (int i = 0; i < rowIds.length; i++) {
            final int offset = horizontalOffsets[i];
            android.widget.HorizontalScrollView container = (android.widget.HorizontalScrollView) root.findViewById(rowIds[i]).getParent();
            // Restore before the first frame so the returning photo sees its final destination.
            OneShotPreDrawListener.add(container, () -> container.scrollTo(offset, 0));
        }
        View feature = root.findViewById(R.id.homeFeature);
        feature.setVisibility(ranked.isEmpty() ? View.GONE : View.VISIBLE);
        if (!ranked.isEmpty()) {
            RestaurantSummary best = ranked.get(0);
            ImageView photo = root.findViewById(R.id.homeFeaturePhoto);
            bindPhoto(feature, photo, best.restaurant, 900);
            bindFavorite(feature.findViewById(R.id.homeFeatureFavorite), best.restaurant);
            ((TextView) root.findViewById(R.id.homeFeatureAddress)).setText(best.restaurant.address);

            ((TextView) root.findViewById(R.id.homeFeatureName)).setText(best.restaurant.name);
            feature.setContentDescription(getString(R.string.home_featured) + ", " + best.restaurant.name);
            feature.setOnClickListener(v -> openDetail(nav, best.restaurant.id, photo));
            FoodyMotion.press(feature);
        }
    }

    private void updateRow(LinearLayout row, boolean animate, Runnable bind) {
        row.animate().cancel();
        if (!animate || !row.isShown() || !FoodyMotion.enabled(row.getContext())) {
            bind.run(); row.setAlpha(1); row.setTranslationY(0); return;
        }
        row.animate().alpha(0).translationY(-dp(6)).setStartDelay(0).setDuration(FoodyMotion.PRESS)
                .withEndAction(() -> {
                    bind.run();
                    if (row.getParent() instanceof android.widget.HorizontalScrollView)
                        ((android.widget.HorizontalScrollView) row.getParent()).scrollTo(0, 0);
                    row.setTranslationY(dp(10));
                    row.animate().alpha(1).translationY(0).setDuration(FoodyMotion.COMPONENT)
                            .setInterpolator(new android.view.animation.PathInterpolator(.2f, 0, 0, 1)).start();
                }).start();
    }

    private void addFilteredTiles(LinearLayout row, NavController nav, List<RestaurantSummary> restaurants) {
        if (restaurants.isEmpty()) {
            row.removeAllViews();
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
        int available = dp(getResources().getConfiguration().screenWidthDp) - dp(40);
        // Show whole columns with a 16dp gutter. On narrow phones, let the next photo
        // peek in without leaving half of its 48dp favorite action on the edge.
        int columns = Math.max(1, (available + dp(16)) / dp(182));
        int tileWidth = columns == 1 ? Math.max(dp(172), Math.round(available * .72f))
                : (available - (columns - 1) * dp(16)) / columns;
        // Preserve each heart's animation, image request and focus when Room republishes.
        for (int i = 0; i < restaurants.size(); i++) {
            RestaurantSummary summary = restaurants.get(i);
            Restaurant place = summary.restaurant;
            View tile = null;
            for (int j = i; j < row.getChildCount(); j++) {
                View candidate = row.getChildAt(j);
                Object current = candidate.getTag();
                if (current instanceof Restaurant && ((Restaurant) current).id == place.id) {
                    tile = candidate;
                    if (j != i) {
                        row.removeViewAt(j);
                        row.addView(tile, i);
                    }
                    break;
                }
            }
            if (tile == null) {
                tile = inflater.inflate(R.layout.item_home_tile, row, false);
                tile.getLayoutParams().width = tileWidth;
                row.addView(tile, i);
                FoodyMotion.press(tile);
            }
            ImageView photo = tile.findViewById(R.id.tilePhoto);
            photo.setClipToOutline(true);
            bindPhoto(tile, photo, place, 600);
            bindFavorite(tile.findViewById(R.id.tileFavorite), place);
            ((TextView) tile.findViewById(R.id.tileTitle)).setText(place.name);
            RestaurantPresentation.bindScore(tile.findViewById(R.id.tileScore), summary.ratingAverage, summary.ratingCount);
            ((TextView) tile.findViewById(R.id.tileSubtitle)).setText(
                    getString(R.string.foody_tile_info, getString(Cuisine.fromKey(place.category).label), place.address));
            tile.setContentDescription(getString(R.string.foody_tile_info, place.name, place.address));
            tile.setOnClickListener(v -> openDetail(nav, place.id, photo));
        }
        int extras = row.getChildCount() - restaurants.size();
        if (extras > 0) row.removeViews(restaurants.size(), extras);
    }

    private void bindPhoto(View card, ImageView photo, Restaurant place, int size) {
        Restaurant old = (Restaurant) card.getTag();
        card.setTag(place);
        photo.setTag(R.id.restaurantPhotoId, place.id);
        if (old != null && old.id == place.id && old.coverPhoto.equals(place.coverPhoto)) return;
        if (!place.coverPhoto.isEmpty()) {
            ContributionPhotos.load(photo, place.coverPhoto, size);
        } else {
            int resource = RestaurantPresentation.photo(place.id);
            if (resource != 0) RestaurantPhotos.load(photo, resource);
            else {
                photo.setTag(null);
                photo.setImageDrawable(null);
            }
        }
    }

    private void bindFavorite(FavoriteGlassButton button, Restaurant place) {
        button.bind(place.id, place.favorite);
        button.setEnabled(true);
        button.setOnClickListener(v -> {
            v.setEnabled(false);
            ((FoodyApplication) requireActivity().getApplication()).repository()
                    .toggleFavorite(place.id, success -> {
                        if (!v.isAttachedToWindow()) return;
                        v.setEnabled(true);
                        if (!success) GlassNotice.make(v, R.string.error_save, Snackbar.LENGTH_LONG).show();
                    });
        });
    }

    private boolean canNavigate(NavController nav) {
        return isAdded() && !isStateSaved() && nav.getCurrentDestination() != null
                && nav.getCurrentDestination().getId() == R.id.homeFragment;
    }

    private void openDetail(NavController nav, long restaurantId, ImageView photo) {
        if (!canNavigate(nav)) return;
        RestaurantPhotoReveal.open(this, photo, restaurantId, R.id.homeToDetail);
    }

    private void open(NavController nav, String filter) {
        if (!canNavigate(nav)) return;
        ((vn.edu.course.foody.MainActivity) requireActivity()).openBrowse(filter);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
