package vn.edu.course.foody.ui;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.ConcatAdapter;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import vn.edu.course.foody.R;

public final class BrowseFragment extends Fragment {
    public BrowseFragment() {
        super(R.layout.fragment_browse);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedState) {
        BrowseViewModel model = new ViewModelProvider(this).get(BrowseViewModel.class);
        NavController navigation = NavHostFragment.findNavController(this);
        RecyclerView list = view.findViewById(R.id.restaurantList);
        View loading = view.findViewById(R.id.loading);
        View empty = view.findViewById(R.id.empty);
        View settings = view.findViewById(R.id.settings);
        EditText search = view.findViewById(R.id.search);
        ChipGroup filters = view.findViewById(R.id.filters);

        RestaurantAdapter items = new RestaurantAdapter(restaurant -> {
            Bundle arguments = new Bundle();
            arguments.putLong("restaurantId", restaurant.id);
            navigation.navigate(R.id.openDetail, arguments);
        });
        HeroAdapter hero = new HeroAdapter();
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.setAdapter(new ConcatAdapter(hero, items));

        search.setText(model.query());
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence source, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence source, int start, int before, int count) {
                model.setQuery(source.toString());
            }
            @Override public void afterTextChanged(Editable editable) {}
        });
        filters.check(model.favoritesOnly() ? R.id.filterFavorites : R.id.filterAll);
        filters.setOnCheckedStateChangeListener((group, checked) ->
                model.setFavoritesOnly(checked.contains(R.id.filterFavorites)));

        view.findViewById(R.id.openForm).setOnClickListener(v -> navigation.navigate(R.id.openForm));
        settings.setOnClickListener(v -> showSettings(model));
        model.state().observe(getViewLifecycleOwner(), state -> {
            loading.setVisibility(state.loading ? View.VISIBLE : View.GONE);
            empty.setVisibility(!state.loading && state.items.isEmpty() ? View.VISIBLE : View.GONE);
            hero.setVisible(!state.items.isEmpty()
                    && model.query().trim().isEmpty() && !model.favoritesOnly());
            items.submitList(state.items);
        });
    }

    private void showSettings(BrowseViewModel model) {
        new MaterialAlertDialogBuilder(requireContext())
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
        new MaterialAlertDialogBuilder(requireContext())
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
        new MaterialAlertDialogBuilder(requireContext())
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

    private static final class HeroAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        private boolean visible;

        void setVisible(boolean visible) {
            if (this.visible == visible) return;
            this.visible = visible;
            if (visible) notifyItemInserted(0);
            else notifyItemRemoved(0);
        }

        @NonNull @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.browse_hero, parent, false);
            return new RecyclerView.ViewHolder(view) {};
        }

        @Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {}

        @Override public int getItemCount() {
            return visible ? 1 : 0;
        }
    }
}
