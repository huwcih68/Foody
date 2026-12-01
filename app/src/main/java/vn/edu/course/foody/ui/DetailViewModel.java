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
import vn.edu.course.foody.data.Review;

public final class DetailViewModel extends AndroidViewModel {
    enum Notice { NONE, FAILED, REVIEW_SAVED }

    static final class State {
        final boolean loading;
        final RestaurantDetails details;
        final boolean reviewing;
        final boolean toggling;
        final Notice notice;

        State(boolean loading, RestaurantDetails details, boolean reviewing, boolean toggling,
              Notice notice) {
            this.loading = loading;
            this.details = details;
            this.reviewing = reviewing;
            this.toggling = toggling;
            this.notice = notice;
        }
    }

    private final long restaurantId;
    private final RestaurantRepository repository;
    private final MediatorLiveData<State> state = new MediatorLiveData<>();
    private boolean loading = true;
    private RestaurantDetails details;
    private boolean reviewing;
    private boolean toggling;
    private Notice notice = Notice.NONE;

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
            if (!success) notice = Notice.FAILED;
            publish();
        });
    }

    boolean addReview(int rating, String comment) {
        if (rating < 1 || rating > 5) return false;
        if (details == null || reviewing) return true;
        reviewing = true;
        publish();
        repository.addReview(new Review(0, restaurantId, rating, comment.trim()), success -> {
            reviewing = false;
            notice = success ? Notice.REVIEW_SAVED : Notice.FAILED;
            publish();
        });
        return true;
    }

    void clearNotice() {
        notice = Notice.NONE;
        publish();
    }

    private void publish() {
        state.setValue(new State(loading, details, reviewing, toggling, notice));
    }
}
