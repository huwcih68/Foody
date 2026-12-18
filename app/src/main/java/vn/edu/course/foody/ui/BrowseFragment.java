package vn.edu.course.foody.ui;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;
import androidx.core.view.OneShotPreDrawListener;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavBackStackEntry;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.ChipGroup;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;

import vn.edu.course.foody.R;
import vn.edu.course.foody.data.RestaurantSummary;

public final class BrowseFragment extends Fragment {
    private boolean entered;

    public BrowseFragment() {
        super(R.layout.fragment_browse);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedState) {
        BrowseViewModel model = new ViewModelProvider(this).get(BrowseViewModel.class);
        if (getArguments() != null && getArguments().containsKey("initialFilter")) {
            try {
                model.setFilter(BrowseViewModel.Filter.valueOf(
                        getArguments().getString("initialFilter", "ALL")));
            } catch (IllegalArgumentException ignored) {
                model.setFilter(BrowseViewModel.Filter.ALL);
            }
            getArguments().remove("initialFilter");
        }
        NavController navigation = NavHostFragment.findNavController(this);
        RecyclerView list = view.findViewById(R.id.restaurantList);
        View loading = view.findViewById(R.id.loading);
        View empty = view.findViewById(R.id.empty);
        View results = view.findViewById(R.id.resultsPanel);
        View settings = view.findViewById(R.id.settings);
        View add = view.findViewById(R.id.openForm);
        View clear = view.findViewById(R.id.clearFilters);
        EditText search = view.findViewById(R.id.search);
        LiquidSearchBar searchBar = view.findViewById(R.id.browseSearchBar);
        TextView title = view.findViewById(R.id.browseTitle);
        ViewCompat.setAccessibilityHeading(title, true);
        // Several tap transactions may already be queued when this view is inflated.
        // Never consume another destination's navigation events.
        // Rotation can recreate this view underneath a still-open detail or review.
        NavBackStackEntry entry;
        try {
            entry = navigation.getBackStackEntry(R.id.browseFragment);
        } catch (IllegalArgumentException removed) {
            return;
        }
        if (!entry.getId().equals(getTag())) return;
        SavedStateHandle scrollStates = entry.getSavedStateHandle();
        int contentInset = list.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(view, (v, insets) -> {
            boolean ime = insets.isVisible(WindowInsetsCompat.Type.ime());
            int bottom = ime ? v.getResources().getDimensionPixelSize(R.dimen.foody_space_3) : contentInset;
            if (bottom != list.getPaddingBottom()) list.setPadding(0, list.getPaddingTop(), 0, bottom);
            return insets;
        });
        scrollStates.<Boolean>getLiveData("focusSearch").observe(getViewLifecycleOwner(), focus -> {
            if (!Boolean.TRUE.equals(focus) || navigation.getCurrentBackStackEntry() != entry) return;
            scrollStates.set("focusSearch", false);
            search.requestFocus();
            search.post(() -> {
                if (getView() != view || navigation.getCurrentBackStackEntry() != entry
                        || !search.hasFocus()) return;
                WindowInsetsControllerCompat keyboard = ViewCompat.getWindowInsetsController(search);
                if (keyboard != null) keyboard.show(WindowInsetsCompat.Type.ime());
            });
        });
        ChipGroup filters = view.findViewById(R.id.filters);
        // Browse and Saved share this destination. Removing the key disconnects its LiveData,
        // so consume the event in place and keep listening for subsequent tab changes.
        scrollStates.<String>getLiveData("requestedFilter").observe(getViewLifecycleOwner(), requested -> {
            if (requested == null || navigation.getCurrentBackStackEntry() != entry) return;
            scrollStates.set("requestedFilter", null);
            if ("RESTORE".equals(requested)) model.restoreBeforeSaved();
            else {
                try { model.setFilter(BrowseViewModel.Filter.valueOf(requested)); }
                catch (IllegalArgumentException ignored) { return; }
            }
            filters.check(model.filter().chipId);
        });
        HorizontalScrollView filterScroll = view.findViewById(R.id.filterScroll);
        View filterIndicator = view.findViewById(R.id.filterIndicator);
        RestaurantAdapter.Selection openDetail = (restaurant, photo) -> {
            if (navigation.getCurrentBackStackEntry() != entry || isStateSaved()) return;
            WindowInsetsControllerCompat controller = ViewCompat.getWindowInsetsController(view);
            if (controller != null) controller.hide(WindowInsetsCompat.Type.ime());
            if (photo.getId() == R.id.suggestionImage) searchBar.retainSuggestions();
            RestaurantPhotoReveal.open(this, photo, restaurant.id, R.id.openDetail);
        };
        RestaurantAdapter items = new RestaurantAdapter(openDetail,
                (restaurant, complete) -> ((vn.edu.course.foody.FoodyApplication) requireActivity()
                .getApplication()).repository().toggleFavorite(restaurant.id, success -> {
                    complete.run();
                    if (!success && getView() == view)
                        GlassNotice.make(view, R.string.error_save, Snackbar.LENGTH_LONG).show();
                }));
        LinearLayoutManager layout = new LinearLayoutManager(requireContext());
        list.setLayoutManager(layout);
        list.setItemAnimator(null);
        DefaultItemAnimator savedAnimations = new DefaultItemAnimator();
        savedAnimations.setSupportsChangeAnimations(false);
        savedAnimations.setAddDuration(170);
        savedAnimations.setRemoveDuration(135);
        savedAnimations.setMoveDuration(215);
        list.setAdapter(items);
        list.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override public void onScrollStateChanged(@NonNull RecyclerView recyclerView, int newState) {
                if (newState == RecyclerView.SCROLL_STATE_DRAGGING) searchBar.dismiss();
            }
        });

        search.setText(model.query());
        searchBar.updateClearButton();
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence source, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence source, int start, int before, int count) {
                searchBar.updateClearButton();
                model.setQuery(source.toString());
            }
            @Override public void afterTextChanged(Editable editable) {}
        });
        // The ViewModel owns the checked filter. A restored CompoundButton must not
        // overwrite it or trigger navigation while the saved hierarchy is being applied.
        for (int i = 0; i < filters.getChildCount(); i++) {
            filters.getChildAt(i).setSaveEnabled(false);
            FoodyMotion.press(filters.getChildAt(i));
        }
        filters.check(model.filter().chipId);
        filterScroll.post(() -> {
            if (getView() != view || navigation.getCurrentBackStackEntry() != entry) return;
            View selected = filters.findViewById(model.filter().chipId);
            if (selected != null) {
                int left = selected.getLeft();
                int right = selected.getRight();
                if (left < filterScroll.getScrollX() || right > filterScroll.getScrollX() + filterScroll.getWidth()) {
                    filterScroll.scrollTo(Math.max(0, selected.getLeft()
                            - (filterScroll.getWidth() - selected.getWidth()) / 2), 0);
                }
            }
            moveIndicator(filterIndicator, filters, filterScroll, false);
        });
        filterScroll.setOnScrollChangeListener((v, x, y, oldX, oldY) ->
                moveIndicator(filterIndicator, filters, filterScroll, false));
        filters.setOnCheckedStateChangeListener((group, checked) -> {
            if (!checked.isEmpty() && navigation.getCurrentBackStackEntry() == entry && !isStateSaved()) {
                model.setFilter(BrowseViewModel.Filter.fromChip(checked.get(0)));
                ((vn.edu.course.foody.MainActivity) requireActivity()).syncBottomTab(model.filter() == BrowseViewModel.Filter.SAVED
                        ? R.id.tabSaved : R.id.tabBrowse);
                View selected = filters.findViewById(checked.get(0));
                if (selected != null) {
                    int target = Math.max(0,
                            selected.getLeft() - (filterScroll.getWidth() - selected.getWidth()) / 2);
                    if (FoodyMotion.enabled(requireContext())) filterScroll.smoothScrollTo(target, 0);
                    else filterScroll.scrollTo(target, 0);
                }
                moveIndicator(filterIndicator, filters, filterScroll, true);
            }
        });

        add.setOnClickListener(v -> {
            if (!isStateSaved() && navigation.getCurrentBackStackEntry() == entry) {
                navigation.navigate(R.id.openForm);
            }
        });
        settings.setOnClickListener(v -> showSettings(model));
        clear.setOnClickListener(v -> {
            model.clearFilters();
            search.setText("");
            filters.check(R.id.filterAll);
            filterScroll.scrollTo(0, 0);
        });
        FoodyMotion.press(add);
        FoodyMotion.press(settings);
        FoodyMotion.press(clear);

        BrowseViewModel.Filter[] displayedFilter = {model.filter()};
        boolean[] keepNewFirstCardVisible = {false};
        model.state().observe(getViewLifecycleOwner(), state -> {
            loading.setVisibility(state.loading ? View.VISIBLE : View.GONE);
            if (state.loading) return;
            BrowseViewModel.Filter filter = model.filter();
            boolean changed = displayedFilter[0] != filter;
            boolean saved = filter == BrowseViewModel.Filter.SAVED;
            title.setText(saved ? R.string.tab_saved : R.string.figma_browse_title);
            searchBar.setMatches(state.items, openDetail);
            if (changed && layout.getChildCount() > 0) {
                scrollStates.set("list:" + displayedFilter[0].name(), layout.onSaveInstanceState());
            }
            RecyclerView.ItemAnimator animator = saved && !changed && FoodyMotion.enabled(view.getContext())
                    ? savedAnimations : null;
            if (list.getItemAnimator() != animator) list.setItemAnimator(animator);
            List<RestaurantSummary> previous = items.getCurrentList();
            if (!previous.isEmpty() && !state.items.isEmpty() && !list.canScrollVertically(-1)) {
                long firstId = state.items.get(0).restaurant.id;
                // The layout manager otherwise keeps the old first card anchored below the insertion.
                keepNewFirstCardVisible[0] |= previous.stream()
                        .noneMatch(summary -> summary.restaurant.id == firstId);
            }
            items.submitList(state.items, () -> {
                if (getView() != view) return;
                empty.setVisibility(state.items.isEmpty() ? View.VISIBLE : View.GONE);
                if (!entered && savedState == null && !state.items.isEmpty()) {
                    entered = true;
                    items.setPlayEntry(true);
                    OneShotPreDrawListener.add(list, () -> items.setPlayEntry(false));
                }
                displayedFilter[0] = filter;
                if (!state.items.isEmpty()) {
                    android.os.Parcelable position = changed
                            ? scrollStates.get("list:" + filter.name()) : null;
                    if (position != null) layout.onRestoreInstanceState(position);
                    else if (keepNewFirstCardVisible[0] || changed) list.scrollToPosition(0);
                }
                keepNewFirstCardVisible[0] = false;
                if (!changed) return;
                results.animate().cancel();
                if (FoodyMotion.enabled(view.getContext())) {
                    results.setAlpha(.65f);
                    results.setTranslationY(8 * view.getResources().getDisplayMetrics().density);
                    results.animate().alpha(1f).translationY(0).setDuration(235)
                            .setInterpolator(new android.view.animation.PathInterpolator(.2f, 0, 0, 1)).start();
                } else {
                    results.setAlpha(1f);
                    results.setTranslationY(0);
                }
            });
        });
    }

    private static void moveIndicator(View indicator, ChipGroup filters,
                                      HorizontalScrollView scroll, boolean animate) {
        ((LiquidFilterIndicator) indicator).select(filters, scroll, animate);
    }

    private void showSettings(BrowseViewModel model) {
        new FoodyDialogBuilder(requireContext())
                .setTitle(R.string.settings)
                .setItems(new CharSequence[]{getText(R.string.language), getText(R.string.sort)},
                        (dialog, choice) -> {
                            if (choice == 0) showLanguages();
                            else showSort(model);
                        })
                .setNegativeButton(R.string.close, null)
                .show();
    }

    private void showLanguages() {
        String[] tags = {"", "vi", "en"};
        String current = AppCompatDelegate.getApplicationLocales().toLanguageTags();
        int selected = current.startsWith("vi") ? 1 : current.startsWith("en") ? 2 : 0;
        new FoodyDialogBuilder(requireContext())
                .setTitle(R.string.language)
                .setSingleChoiceItems(new CharSequence[]{getText(R.string.language_system),
                        getText(R.string.language_vi), getText(R.string.language_en)}, selected,
                        (dialog, choice) -> {
                            dialog.dismiss();
                            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tags[choice]));
                        })
                .setNegativeButton(R.string.close, null)
                .show();
    }

    private void showSort(BrowseViewModel model) {
        new FoodyDialogBuilder(requireContext())
                .setTitle(R.string.sort)
                .setSingleChoiceItems(new CharSequence[]{getText(R.string.sort_recent),
                        getText(R.string.sort_name)}, model.nameOrder() ? 1 : 0,
                        (dialog, choice) -> {
                            model.setNameOrder(choice == 1);
                            dialog.dismiss();
                        })
                .setNegativeButton(R.string.close, null)
                .show();
    }

}
