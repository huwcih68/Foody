package vn.edu.course.foody.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import vn.edu.course.foody.R;
import vn.edu.course.foody.data.Restaurant;

final class RestaurantAdapter extends ListAdapter<Restaurant, RestaurantAdapter.Holder> {
    interface Selection {
        void open(Restaurant restaurant);
    }

    private static final DiffUtil.ItemCallback<Restaurant> DIFF =
            new DiffUtil.ItemCallback<Restaurant>() {
                @Override
                public boolean areItemsTheSame(@NonNull Restaurant old, @NonNull Restaurant next) {
                    return old.id == next.id;
                }

                @Override
                public boolean areContentsTheSame(@NonNull Restaurant old, @NonNull Restaurant next) {
                    return old.name.equals(next.name) && old.address.equals(next.address)
                            && old.category.equals(next.category) && old.favorite == next.favorite;
                }
            };

    private final Selection selection;

    RestaurantAdapter(Selection selection) {
        super(DIFF);
        this.selection = selection;
        setStateRestorationPolicy(StateRestorationPolicy.PREVENT_WHEN_EMPTY);
    }

    @NonNull @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
        return new Holder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_restaurant, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Restaurant restaurant = getItem(position);
        Cuisine cuisine = Cuisine.fromKey(restaurant.category);
        holder.icon.setText(cuisine.icon);
        holder.category.setText(cuisine.label);
        holder.name.setText(restaurant.name);
        holder.address.setText(restaurant.address);
        holder.favorite.setVisibility(restaurant.favorite ? View.VISIBLE : View.INVISIBLE);
        holder.itemView.setOnClickListener(v -> selection.open(restaurant));
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final TextView icon;
        final TextView category;
        final TextView name;
        final TextView address;
        final TextView favorite;

        Holder(View item) {
            super(item);
            icon = item.findViewById(R.id.rowIcon);
            category = item.findViewById(R.id.rowCategory);
            name = item.findViewById(R.id.rowName);
            address = item.findViewById(R.id.rowAddress);
            favorite = item.findViewById(R.id.rowFavorite);
            favorite.setText("♥");
            favorite.setContentDescription(item.getResources().getText(R.string.favorites));
        }
    }
}
