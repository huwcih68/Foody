package vn.edu.course.foody.ui;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.view.animation.OvershootInterpolator;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;
import androidx.core.view.OneShotPreDrawListener;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.FragmentNavigator;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.ChipGroup;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;
import java.util.concurrent.TimeUnit;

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
        navigation.getCurrentBackStackEntry().getSavedStateHandle()
                .<Boolean>getLiveData("focusSearch").observe(getViewLifecycleOwner(), focus -> {
                    if (!Boolean.TRUE.equals(focus)) return;
                    navigation.getCurrentBackStackEntry().getSavedStateHandle().remove("focusSearch");
                    search.requestFocus();
                    search.post(() -> {
                        if (getView() != view) return;
                        WindowInsetsControllerCompat keyboard = ViewCompat.getWindowInsetsController(search);
                        if (keyboard != null) keyboard.show(WindowInsetsCompat.Type.ime());
                    });
                });
        search.setOnFocusChangeListener((v, focused) -> {
            View field = (View) search.getParent().getParent();
            if (focused) FoodyMotion.pop(field);
        });
        ChipGroup filters = view.findViewById(R.id.filters);
        navigation.getCurrentBackStackEntry().getSavedStateHandle()
                .<String>getLiveData("requestedFilter").observe(getViewLifecycleOwner(), requested -> {
                    if (requested != null) {
                        if ("RESTORE".equals(requested)) model.restoreBeforeSaved();
                        else try { model.setFilter(BrowseViewModel.Filter.valueOf(requested)); } catch (IllegalArgumentException ignored) { }
                        filters.check(model.filter().chipId);
                    }
                    navigation.getCurrentBackStackEntry().getSavedStateHandle()
                            .remove("requestedFilter");
                });
        HorizontalScrollView filterScroll = view.findViewById(R.id.filterScroll);
        View filterIndicator = view.findViewById(R.id.filterIndicator);
        boolean returning = entered && FoodyMotion.enabled(view.getContext());
        if (returning) postponeEnterTransition(400, TimeUnit.MILLISECONDS);
        boolean[] waitingForReturn = {returning};

        RestaurantAdapter items = new RestaurantAdapter((restaurant, photo) -> {
            if (navigation.getCurrentDestination() == null
                    || navigation.getCurrentDestination().getId() != R.id.browseFragment) return;
            WindowInsetsControllerCompat controller = ViewCompat.getWindowInsetsController(view);
            if (controller != null) controller.hide(WindowInsetsCompat.Type.ime());
            Bundle arguments = new Bundle();
            arguments.putLong("restaurantId", restaurant.id);
            if (photo.getVisibility() == View.VISIBLE && FoodyMotion.enabled(view.getContext())) {
                String transitionName = RestaurantPresentation.nameForTransition(restaurant.id);
                arguments.putBoolean("sharedPhoto", true);
                FragmentNavigator.Extras extras = new FragmentNavigator.Extras.Builder()
                        .addSharedElement(photo, transitionName).build();
                navigation.navigate(R.id.openDetail, arguments, null, extras);
            } else {
                navigation.navigate(R.id.openDetail, arguments);
            }
        }, (restaurant, complete) -> ((vn.edu.course.foody.FoodyApplication) requireActivity()
                .getApplication()).repository().toggleFavorite(restaurant.id, success -> {
                    complete.run();
                    if (!success && getView() == view)
                        Snackbar.make(view, R.string.error_save, Snackbar.LENGTH_LONG).show();
                }));
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.setItemAnimator(null);
        list.setAdapter(items);

        search.setText(model.query());
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence source, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence source, int start, int before, int count) {
                model.setQuery(source.toString());
            }
            @Override public void afterTextChanged(Editable editable) {}
        });
        filters.check(model.filter().chipId);
        filterScroll.post(() -> {
            View selected = filters.findViewById(model.filter().chipId);
            if (selected != null && selected.getRight() > filterScroll.getWidth()) {
                filterScroll.scrollTo(selected.getRight() - filterScroll.getWidth(), 0);
            }
            moveIndicator(filterIndicator, filters, filterScroll, false);
        });
        filterScroll.setOnScrollChangeListener((v, x, y, oldX, oldY) ->
                moveIndicator(filterIndicator, filters, filterScroll, false));
        filters.setOnCheckedStateChangeListener((group, checked) -> {
            if (!checked.isEmpty()) {
                model.setFilter(BrowseViewModel.Filter.fromChip(checked.get(0)));
                ((vn.edu.course.foody.MainActivity) requireActivity()).syncBottomTab(model.filter() == BrowseViewModel.Filter.SAVED
                        ? R.id.tabSaved : R.id.tabBrowse);
                View selected = filters.findViewById(checked.get(0));
                if (selected != null) {
                    filterScroll.smoothScrollTo(Math.max(0,
                            selected.getLeft() - (filterScroll.getWidth() - selected.getWidth()) / 2), 0);
                }
                moveIndicator(filterIndicator, filters, filterScroll, true);
            }
        });

        add.setOnClickListener(v -> navigation.navigate(R.id.openForm));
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
        for (int i = 0; i < filters.getChildCount(); i++) {
            FoodyMotion.press(filters.getChildAt(i));
        }

        BrowseViewModel.Filter[] lastFilter = {model.filter()};
        boolean[] pendingFilterFade = {false};
        boolean[] keepNewFirstCardVisible = {false};
        model.state().observe(getViewLifecycleOwner(), state -> {
            loading.setVisibility(state.loading ? View.VISIBLE : View.GONE);
            if (state.loading) return;
            BrowseViewModel.Filter filter = model.filter();
            pendingFilterFade[0] |= lastFilter[0] != filter;
            lastFilter[0] = filter;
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
                if (!entered && !state.items.isEmpty()) {
                    entered = true;
                    items.setPlayEntry(true);
                    OneShotPreDrawListener.add(list, () -> items.setPlayEntry(false));
                }
                if (waitingForReturn[0]) {
                    waitingForReturn[0] = false;
                    OneShotPreDrawListener.add(list, this::startPostponedEnterTransition);
                }
                if (!state.items.isEmpty() && (keepNewFirstCardVisible[0] || pendingFilterFade[0])) {
                    list.scrollToPosition(0);
                }
                keepNewFirstCardVisible[0] = false;
                if (!pendingFilterFade[0]) return;
                pendingFilterFade[0] = false;
                results.animate().cancel();
                if (FoodyMotion.enabled(view.getContext())) {
                    results.setAlpha(.36f);
                    results.animate().alpha(1f).setDuration(190).start();
                } else {
                    results.setAlpha(1f);
                }
            });
        });
    }

    private static void moveIndicator(View indicator, ChipGroup filters,
                                      HorizontalScrollView scroll, boolean animate) {
        if (filters.getCheckedChipId() == View.NO_ID) return;
        View selected = filters.findViewById(filters.getCheckedChipId());
        if (selected == null || selected.getWidth() == 0) return;
        float x = selected.getLeft() + selected.getWidth() / 2f - scroll.getScrollX()
                - indicator.getWidth() / 2f;
        indicator.animate().cancel();
        if (animate && FoodyMotion.enabled(indicator.getContext())) {
            indicator.animate().translationX(x).setDuration(250)
                    .setInterpolator(new OvershootInterpolator(.55f)).start();
        } else {
            indicator.setTranslationX(x);
        }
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
