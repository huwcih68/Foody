package vn.edu.course.foody.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import vn.edu.course.foody.R;
import vn.edu.course.foody.data.Restaurant;
import vn.edu.course.foody.data.RestaurantSummary;

final class RestaurantAdapter extends ListAdapter<RestaurantSummary, RestaurantAdapter.Holder> {
    interface Selection {
        void open(Restaurant restaurant, ImageView photo);
    }

    private static final DiffUtil.ItemCallback<RestaurantSummary> DIFF =
            new DiffUtil.ItemCallback<RestaurantSummary>() {
                @Override
                public boolean areItemsTheSame(@NonNull RestaurantSummary old,
                                               @NonNull RestaurantSummary next) {
                    return old.restaurant.id == next.restaurant.id;
                }

                @Override
                public boolean areContentsTheSame(@NonNull RestaurantSummary old,
                                                  @NonNull RestaurantSummary next) {
                    return old.restaurant.name.equals(next.restaurant.name)
                            && old.restaurant.address.equals(next.restaurant.address)
                            && old.ratingCount == next.ratingCount
                            && old.ratingAverage == next.ratingAverage;
                }
            };

    private final Selection selection;
    private boolean playEntry;

    RestaurantAdapter(Selection selection) {
        super(DIFF);
        this.selection = selection;
        setStateRestorationPolicy(StateRestorationPolicy.PREVENT_WHEN_EMPTY);
    }

    void setPlayEntry(boolean playEntry) {
        this.playEntry = playEntry;
    }

    @NonNull @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
        return new Holder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_restaurant, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        RestaurantSummary summary = getItem(position);
        Restaurant restaurant = summary.restaurant;
        RestaurantPresentation.bindPhoto(holder.photo, holder.placeholder, restaurant.id);
        holder.name.setText(restaurant.name);
        holder.address.setText(restaurant.address);
        RestaurantPresentation.bindScore(holder.score, summary.ratingAverage, summary.ratingCount);
        holder.itemView.setOnClickListener(v -> selection.open(restaurant, holder.photo));
    }

    @Override
    public void onViewAttachedToWindow(@NonNull Holder holder) {
        View card = holder.itemView;
        int position = holder.getBindingAdapterPosition();
        if (!playEntry || position < 0 || position >= 6 || !FoodyMotion.enabled(card.getContext())) {
            return;
        }
        card.setAlpha(0f);
        card.setTranslationY(16f * card.getResources().getDisplayMetrics().density);
        card.animate().alpha(1f).translationY(0f)
                .setStartDelay(position * 45L).setDuration(240)
                .setInterpolator(new DecelerateInterpolator()).start();
    }

    @Override
    public void onViewDetachedFromWindow(@NonNull Holder holder) {
        View card = holder.itemView;
        card.animate().cancel();
        card.animate().setStartDelay(0);
        card.setTranslationY(0f);
        card.setAlpha(1f);
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final ImageView photo;
        final View placeholder;
        final TextView name;
        final TextView address;
        final TextView score;

        Holder(View item) {
            super(item);
            photo = item.findViewById(R.id.rowPhoto);
            placeholder = item.findViewById(R.id.rowNoPhoto);
            name = item.findViewById(R.id.rowName);
            address = item.findViewById(R.id.rowAddress);
            score = item.findViewById(R.id.rowScore);
        }
    }
}
