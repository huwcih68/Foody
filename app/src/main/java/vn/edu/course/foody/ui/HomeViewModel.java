package vn.edu.course.foody.ui;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.SavedStateHandle;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import vn.edu.course.foody.FoodyApplication;
import vn.edu.course.foody.R;
import vn.edu.course.foody.data.RestaurantSummary;

/** Home filter state survives rotation/process recreation and reads only Room. */
public final class HomeViewModel extends AndroidViewModel {
    enum Category {
        LOCAL(R.drawable.category_cutout_local, R.string.figma_local, BrowseViewModel.Filter.RICE),
        FAST(R.drawable.category_cutout_fast, R.string.figma_fast, BrowseViewModel.Filter.OTHER),
        DRINK(R.drawable.category_cutout_drink, R.string.figma_drink, BrowseViewModel.Filter.CAFE),
        BREAKFAST(R.drawable.category_cutout_breakfast, R.string.figma_breakfast, BrowseViewModel.Filter.NOODLES),
        LUNCH(R.drawable.category_cutout_lunch, R.string.figma_lunch, BrowseViewModel.Filter.RICE),
        DINNER(R.drawable.category_cutout_dinner, R.string.figma_dinner, BrowseViewModel.Filter.OTHER);

        final int photo, label;
        final BrowseViewModel.Filter filter;
        Category(int photo, int label, BrowseViewModel.Filter filter) {
            this.photo = photo; this.label = label; this.filter = filter;
        }
    }

    static final class State {
        final boolean loading;
        final int category;
        final List<RestaurantSummary> restaurants;
        State(int category, List<RestaurantSummary> restaurants, boolean loading) {
            this.loading = loading;
            this.category = category;
            this.restaurants = Collections.unmodifiableList(restaurants);
        }
    }

    private final SavedStateHandle saved;
    private final MediatorLiveData<State> state = new MediatorLiveData<>();
    private List<RestaurantSummary> restaurants = Collections.emptyList();
    private boolean loading = true;

    public HomeViewModel(@NonNull Application application, SavedStateHandle saved) {
        super(application);
        this.saved = saved;
        state.addSource(((FoodyApplication) application).repository().observeAll(), rows -> {
            loading = false;
            restaurants = rows == null ? Collections.emptyList() : rows;
            publish();
        });
        publish();
    }

    LiveData<State> state() { return state; }
    int selectedCategory() {
        Integer selected = saved.get("homeCategory");
        return selected == null || selected < -1 || selected >= Category.values().length ? -1 : selected;
    }
    void selectCategory(int index) {
        if (index < -1 || index >= Category.values().length || index == selectedCategory()) return;
        saved.set("homeCategory", index);
        publish();
    }
    String filterName() {
        return selectedCategory() < 0 ? null : Category.values()[selectedCategory()].filter.name();
    }
    private void publish() {
        int selected = selectedCategory();
        List<RestaurantSummary> visible = new ArrayList<>();
        for (RestaurantSummary row : restaurants) {
            if (selected < 0 || Category.values()[selected].filter.includes(row.restaurant)) visible.add(row);
        }
        state.setValue(new State(selected, visible, loading));
    }
}

