package vn.edu.course.foody.ui;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;

import org.json.JSONArray;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import vn.edu.course.foody.FoodyApplication;
import vn.edu.course.foody.data.RestaurantDetails;
import vn.edu.course.foody.data.RestaurantRepository;
import vn.edu.course.foody.data.Review;

public final class ReviewViewModel extends AndroidViewModel {
    static final int PHOTO_LIMIT = 4;

    enum Status { EDITING, SAVING, SAVED, FAILED }

    private final SavedStateHandle saved;
    private final long restaurantId;
    private final RestaurantRepository repository;
    private final LiveData<RestaurantDetails> restaurant;
    private final MutableLiveData<Status> status;

    public ReviewViewModel(@NonNull Application application, SavedStateHandle saved) {
        super(application);
        this.saved = saved;
        Long id = saved.get("restaurantId");
        restaurantId = id == null ? 0 : id;
        repository = ((FoodyApplication) application).repository();
        restaurant = repository.observeDetails(restaurantId);
        status = new MutableLiveData<>(Boolean.TRUE.equals(saved.get("submitted"))
                ? Status.SAVED : Status.EDITING);
    }

    LiveData<RestaurantDetails> restaurant() {
        return restaurant;
    }

    LiveData<Status> status() {
        return status;
    }

    LiveData<Integer> rating() {
        return saved.getLiveData("rating", 0);
    }

    void rate(int stars) {
        saved.set("rating", stars);
    }

    String comment() {
        String comment = saved.get("comment");
        return comment == null ? "" : comment;
    }

    void setComment(String comment) {
        saved.set("comment", comment);
    }

    LiveData<ArrayList<String>> photos() {
        return saved.getLiveData("photos", new ArrayList<>());
    }

    List<String> photoUris() {
        List<String> uris = photos().getValue();
        return uris == null ? Collections.emptyList() : uris;
    }

    void addPhotos(List<String> uris) {
        ArrayList<String> updated = new ArrayList<>(photoUris());
        for (String uri : uris) {
            if (updated.size() == PHOTO_LIMIT) break;
            if (!updated.contains(uri)) updated.add(uri);
        }
        saved.set("photos", updated);
    }

    void removePhoto(String uri) {
        ArrayList<String> updated = new ArrayList<>(photoUris());
        if (updated.remove(uri)) saved.set("photos", updated);
    }

    void submit() {
        Integer stars = rating().getValue();
        Status current = status.getValue();
        if (current == Status.SAVING || current == Status.SAVED || restaurant.getValue() == null
                || stars == null || stars < 1 || stars > 5) return;

        Review review = new Review(0, restaurantId, stars, comment().trim(), "",
                new JSONArray(photoUris()).toString());
        status.setValue(Status.SAVING);
        repository.addReview(review, success -> {
            if (success) saved.set("submitted", true);
            status.setValue(success ? Status.SAVED : Status.FAILED);
        });
    }

    void clearFailure() {
        if (status.getValue() == Status.FAILED) status.setValue(Status.EDITING);
    }
}
