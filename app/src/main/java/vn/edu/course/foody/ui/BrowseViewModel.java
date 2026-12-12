package vn.edu.course.foody.ui;

import android.app.Application;
import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.SavedStateHandle;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import vn.edu.course.foody.FoodyApplication;
import vn.edu.course.foody.R;
import vn.edu.course.foody.data.FoodyPreferences;
import vn.edu.course.foody.data.Restaurant;
import vn.edu.course.foody.data.RestaurantSummary;

public final class BrowseViewModel extends AndroidViewModel {
    enum Filter {
        ALL(R.id.filterAll, null),
        NOODLES(R.id.filterNoodles, Cuisine.NOODLES),
        RICE(R.id.filterRice, Cuisine.RICE),
        CAFE(R.id.filterCafe, Cuisine.CAFE),
        OTHER(R.id.filterOther, Cuisine.OTHER),
        SAVED(R.id.filterFavorites, null);

        @IdRes final int chipId;
        final Cuisine cuisine;

        Filter(@IdRes int chipId, Cuisine cuisine) {
            this.chipId = chipId;
            this.cuisine = cuisine;
        }

        static Filter fromChip(int chipId) {
            for (Filter filter : values()) {
                if (filter.chipId == chipId) return filter;
            }
            return ALL;
        }

        boolean includes(Restaurant restaurant) {
            if (this == SAVED) return restaurant.favorite;
            return cuisine == null || cuisine == Cuisine.fromKey(restaurant.category);
        }
    }

    static final class State {
        final boolean loading;
        final List<RestaurantSummary> items;

        State(boolean loading, List<RestaurantSummary> items) {
            this.loading = loading;
            this.items = Collections.unmodifiableList(items);
        }
    }

    private final SavedStateHandle saved;
    interface Source { LiveData<List<RestaurantSummary>> observeAll(); }
    interface Order { boolean isNameOrder(); void setNameOrder(boolean enabled); }
    private final Order preferences;
    private final MediatorLiveData<State> state =
            new MediatorLiveData<>(new State(true, Collections.emptyList()));
    private List<RestaurantSummary> restaurants;

    public BrowseViewModel(@NonNull Application application, SavedStateHandle saved) {
        this(application, saved, ((FoodyApplication) application).repository()::observeAll,
                new Order() {
                    final FoodyPreferences settings = ((FoodyApplication) application).preferences();
                    public boolean isNameOrder() { return settings.isNameOrder(); }
                    public void setNameOrder(boolean enabled) { settings.setNameOrder(enabled); }
                });
    }

    BrowseViewModel(Application application, SavedStateHandle saved, Source source, Order order) {
        super(application);
        this.saved = saved;
        this.preferences = order;
        state.addSource(source.observeAll(), items -> { restaurants = items; publish(); });
    }

    LiveData<State> state() {
        return state;
    }

    String query() {
        String query = saved.get("query");
        return query == null ? "" : query;
    }

    Filter filter() {
        String name = saved.get("filter");
        for (Filter filter : Filter.values()) {
            if (filter.name().equals(name)) return filter;
        }
        return Boolean.TRUE.equals(saved.get("favorites")) ? Filter.SAVED : Filter.ALL;
    }

    boolean nameOrder() {
        return preferences.isNameOrder();
    }

    void setQuery(String query) {
        if (query.equals(query())) return;
        saved.set("query", query);
        publish();
    }

    void setFilter(Filter filter) {
        if (filter == filter()) return;
        if (filter == Filter.SAVED && filter() != Filter.SAVED) saved.set("beforeSaved", filter().name());
        saved.set("filter", filter.name());
        publish();
    }

    void restoreBeforeSaved() {
        if (filter() != Filter.SAVED) return;
        String before = saved.get("beforeSaved");
        try { setFilter(before == null ? Filter.ALL : Filter.valueOf(before)); }
        catch (IllegalArgumentException ignored) { setFilter(Filter.ALL); }
    }

    void clearFilters() {
        saved.set("query", "");
        saved.set("filter", Filter.ALL.name());
        publish();
    }

    void setNameOrder(boolean enabled) {
        preferences.setNameOrder(enabled);
        publish();
    }

    private void publish() {
        if (restaurants == null) return;
        String needle = normalize(query().trim());
        Filter filter = filter();
        List<RestaurantSummary> visible = new ArrayList<>();
        for (RestaurantSummary summary : restaurants) {
            Restaurant restaurant = summary.restaurant;
            if (!filter.includes(restaurant)) continue;
            if (normalize(restaurant.name + " " + restaurant.address).contains(needle)) {
                visible.add(summary);
            }
        }
        if (nameOrder()) visible.sort(Comparator.comparing(item -> normalize(item.restaurant.name)));
        state.setValue(new State(false, visible));
    }

    private static String normalize(String text) {
        return Normalizer.normalize(text.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").replace('đ', 'd');
    }
}
