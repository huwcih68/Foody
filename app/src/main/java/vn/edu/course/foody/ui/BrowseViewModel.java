package vn.edu.course.foody.ui;

import android.app.Application;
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
import vn.edu.course.foody.data.FoodyPreferences;
import vn.edu.course.foody.data.Restaurant;

public final class BrowseViewModel extends AndroidViewModel {
    static final class State {
        final boolean loading;
        final List<Restaurant> items;

        State(boolean loading, List<Restaurant> items) {
            this.loading = loading;
            this.items = Collections.unmodifiableList(items);
        }
    }

    private final SavedStateHandle saved;
    private final FoodyPreferences preferences;
    private final MediatorLiveData<State> state =
            new MediatorLiveData<>(new State(true, Collections.emptyList()));
    private List<Restaurant> restaurants;

    public BrowseViewModel(@NonNull Application application, SavedStateHandle saved) {
        super(application);
        this.saved = saved;
        FoodyApplication app = (FoodyApplication) application;
        preferences = app.preferences();
        state.addSource(app.repository().observeAll(), items -> {
            restaurants = items;
            publish();
        });
    }

    LiveData<State> state() {
        return state;
    }

    String query() {
        String query = saved.get("query");
        return query == null ? "" : query;
    }

    boolean favoritesOnly() {
        return Boolean.TRUE.equals(saved.get("favorites"));
    }

    boolean nameOrder() {
        return preferences.isNameOrder();
    }

    void setQuery(String query) {
        if (query.equals(query())) return;
        saved.set("query", query);
        publish();
    }

    void setFavoritesOnly(boolean enabled) {
        saved.set("favorites", enabled);
        publish();
    }

    void setNameOrder(boolean enabled) {
        preferences.setNameOrder(enabled);
        publish();
    }

    private void publish() {
        if (restaurants == null) return;
        String needle = normalize(query().trim());
        List<Restaurant> visible = new ArrayList<>();
        for (Restaurant restaurant : restaurants) {
            if (favoritesOnly() && !restaurant.favorite) continue;
            if (normalize(restaurant.name + " " + restaurant.address).contains(needle)) {
                visible.add(restaurant);
            }
        }
        if (nameOrder()) visible.sort(Comparator.comparing(item -> normalize(item.name)));
        state.setValue(new State(false, visible));
    }

    private static String normalize(String text) {
        return Normalizer.normalize(text.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").replace('đ', 'd');
    }
}
