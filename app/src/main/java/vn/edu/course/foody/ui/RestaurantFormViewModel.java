package vn.edu.course.foody.ui;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import vn.edu.course.foody.FoodyApplication;
import vn.edu.course.foody.data.Restaurant;
import vn.edu.course.foody.data.RestaurantRepository;

public final class RestaurantFormViewModel extends AndroidViewModel {
    enum SaveState { READY, SAVING, SAVED, FAILED }
    enum Validation { OK, NAME_REQUIRED, ADDRESS_REQUIRED, INVALID_PHONE }

    private final RestaurantRepository repository;
    private final MutableLiveData<SaveState> state = new MutableLiveData<>(SaveState.READY);

    public RestaurantFormViewModel(@NonNull Application application) {
        super(application);
        repository = ((FoodyApplication) application).repository();
    }

    LiveData<SaveState> state() {
        return state;
    }

    Validation save(String name, String address, String phone, Cuisine cuisine) {
        if (state.getValue() == SaveState.SAVING || state.getValue() == SaveState.SAVED) {
            return Validation.OK;
        }
        name = name.trim();
        address = address.trim();
        phone = phone.trim().replaceAll("[- .()]", "");
        if (name.isEmpty()) return Validation.NAME_REQUIRED;
        if (address.isEmpty()) return Validation.ADDRESS_REQUIRED;
        if (!phone.isEmpty() && !phone.matches("\\+?[0-9]{7,15}")) {
            return Validation.INVALID_PHONE;
        }
        state.setValue(SaveState.SAVING);
        repository.addRestaurant(new Restaurant(0, name, address, phone, cuisine.key, false),
                success -> state.setValue(success ? SaveState.SAVED : SaveState.FAILED));
        return Validation.OK;
    }

    void acknowledgeError() {
        if (state.getValue() == SaveState.FAILED) state.setValue(SaveState.READY);
    }
}
