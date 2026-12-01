package vn.edu.course.foody.ui;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.SavedStateHandle;

import vn.edu.course.foody.FoodyApplication;
import vn.edu.course.foody.data.RestaurantDetails;
import vn.edu.course.foody.data.RestaurantRepository;

public final class DetailViewModel extends AndroidViewModel {
    static final class State {
        final boolean loading;
        final RestaurantDetails details;
        final boolean toggling;
        final boolean saveFailed;

        State(boolean loading, RestaurantDetails details, boolean toggling, boolean saveFailed) {
            this.loading = loading;
            this.details = details;
            this.toggling = toggling;
            this.saveFailed = saveFailed;
        }
    }

    private final long restaurantId;
    private final RestaurantRepository repository;
    private final MediatorLiveData<State> state = new MediatorLiveData<>();
    private boolean loading = true;
    private RestaurantDetails details;
    private boolean toggling;
    private boolean saveFailed;

    public DetailViewModel(@NonNull Application application, SavedStateHandle saved) {
        super(application);
        Long id = saved.get("restaurantId");
        restaurantId = id == null ? 0 : id;
        repository = ((FoodyApplication) application).repository();
        publish();
        state.addSource(repository.observeDetails(restaurantId), data -> {
            loading = false;
            details = data;
            publish();
        });
    }

    LiveData<State> state() {
        return state;
    }

    void toggleFavorite() {
        if (details == null || toggling) return;
        toggling = true;
        publish();
        repository.toggleFavorite(restaurantId, success -> {
            toggling = false;
            saveFailed = !success;
            publish();
        });
    }

    void clearFailure() {
        saveFailed = false;
        publish();
    }

    private void publish() {
        state.setValue(new State(loading, details, toggling, saveFailed));
    }
}
