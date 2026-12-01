package vn.edu.course.foody.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.ViewCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputLayout;

import vn.edu.course.foody.R;

public final class RestaurantFormFragment extends Fragment {
    public RestaurantFormFragment() {
        super(R.layout.fragment_restaurant_form);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedState) {
        RestaurantFormViewModel model = new ViewModelProvider(this).get(RestaurantFormViewModel.class);
        NavController navigation = NavHostFragment.findNavController(this);
        EditText name = view.findViewById(R.id.restaurantName);
        EditText address = view.findViewById(R.id.restaurantAddress);
        EditText phone = view.findViewById(R.id.restaurantPhone);
        TextInputLayout nameLayout = view.findViewById(R.id.restaurantNameLayout);
        TextInputLayout addressLayout = view.findViewById(R.id.restaurantAddressLayout);
        TextInputLayout phoneLayout = view.findViewById(R.id.restaurantPhoneLayout);
        Spinner category = view.findViewById(R.id.categorySpinner);
        MaterialButton save = view.findViewById(R.id.saveRestaurant);

        Cuisine[] cuisines = Cuisine.values();
        String[] names = new String[cuisines.length];
        for (int i = 0; i < cuisines.length; i++) names[i] = getString(cuisines[i].label);
        ArrayAdapter<String> categories = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_item, names);
        categories.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        category.setAdapter(categories);

        view.findViewById(R.id.back).setOnClickListener(v -> navigation.popBackStack());
        save.setOnClickListener(v -> {
            nameLayout.setError(null);
            addressLayout.setError(null);
            phoneLayout.setError(null);
            RestaurantFormViewModel.Validation validation = model.save(name.getText().toString(),
                    address.getText().toString(), phone.getText().toString(),
                    cuisines[category.getSelectedItemPosition()]);
            switch (validation) {
                case NAME_REQUIRED:
                    nameLayout.setError(getString(R.string.required));
                    name.requestFocus();
                    break;
                case ADDRESS_REQUIRED:
                    addressLayout.setError(getString(R.string.required));
                    address.requestFocus();
                    break;
                case INVALID_PHONE:
                    phoneLayout.setError(getString(R.string.invalid_phone));
                    phone.requestFocus();
                    break;
                case OK:
                    break;
            }
        });

        model.state().observe(getViewLifecycleOwner(), state -> {
            boolean saving = state == RestaurantFormViewModel.SaveState.SAVING;
            save.setText(saving ? R.string.saving : R.string.save_restaurant);
            save.setEnabled(!saving && state != RestaurantFormViewModel.SaveState.SAVED);
            if (state == RestaurantFormViewModel.SaveState.FAILED) {
                Toast.makeText(requireContext(), R.string.error_save, Toast.LENGTH_SHORT).show();
                model.acknowledgeError();
            }
            if (state == RestaurantFormViewModel.SaveState.SAVED
                    && navigation.getCurrentDestination() != null
                    && navigation.getCurrentDestination().getId() == R.id.restaurantFormFragment) {
                androidx.core.view.WindowInsetsControllerCompat controller =
                        ViewCompat.getWindowInsetsController(view);
                if (controller != null) controller.hide(WindowInsetsCompat.Type.ime());
                Toast.makeText(requireContext(), R.string.saved_notice, Toast.LENGTH_SHORT).show();
                navigation.popBackStack();
            }
        });
    }
}
