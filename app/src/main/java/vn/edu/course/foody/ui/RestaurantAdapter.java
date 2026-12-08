package vn.edu.course.foody.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.OvershootInterpolator;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.appcompat.widget.AppCompatImageButton;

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
    interface Favorite { void toggle(Restaurant restaurant, Runnable complete); }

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
                            && old.ratingAverage == next.ratingAverage
                            && old.restaurant.favorite == next.restaurant.favorite;
                }
            };

    private final Selection selection;
    private final Favorite favorite;
    private boolean playEntry;

    RestaurantAdapter(Selection selection, Favorite favorite) {
        super(DIFF);
        this.selection = selection;
        this.favorite = favorite;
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
        RestaurantPresentation.bindPhoto(holder.photo, holder.placeholder, restaurant);
        holder.name.setText(restaurant.name);
        holder.address.setText(restaurant.address);
        ((TextView) holder.itemView.findViewById(R.id.rowCategory)).setText(Cuisine.fromKey(restaurant.category).label);
        RestaurantPresentation.bindScore(holder.score, summary.ratingAverage, summary.ratingCount);
        holder.favorite.setImageResource(restaurant.favorite
                ? R.drawable.ic_tab_saved_filled : R.drawable.ic_tab_saved);
        holder.favorite.setContentDescription(holder.itemView.getContext().getString(
                restaurant.favorite ? R.string.remove_favorite : R.string.save_favorite));
        holder.favorite.setOnClickListener(v -> {
            holder.favorite.setEnabled(false);
            FoodyMotion.confirm(v);
            FoodyMotion.pop(v);
            if (!restaurant.favorite) {
                CelebrationView burst = holder.itemView.findViewById(R.id.heartParticles);
                burst.burst(v.getX() + v.getWidth() / 2f, v.getY() + v.getHeight() / 2f, false);
            }
            favorite.toggle(restaurant, () -> holder.favorite.setEnabled(true));
        });
        holder.favorite.setEnabled(true);
        FoodyMotion.press(holder.favorite);
        holder.itemView.setOnClickListener(v -> selection.open(restaurant, holder.photo));
        FoodyMotion.press(holder.itemView);
    }

    @Override
    public void onViewAttachedToWindow(@NonNull Holder holder) {
        View card = holder.itemView;
        int position = holder.getBindingAdapterPosition();
        if (!playEntry || position < 0 || position >= 6 || !FoodyMotion.enabled(card.getContext())) {
            return;
        }
        card.setAlpha(0f);
        card.setTranslationY(26f * card.getResources().getDisplayMetrics().density);
        card.animate().alpha(1f).translationY(0f)
                .setStartDelay(new long[]{0, 65, 104, 159, 207, 258}[position])
                .setDuration(FoodyMotion.SCREEN)
                .setInterpolator(new OvershootInterpolator(.25f)).start();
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
        final AppCompatImageButton favorite;

        Holder(View item) {
            super(item);
            photo = item.findViewById(R.id.rowPhoto);
            placeholder = item.findViewById(R.id.rowNoPhoto);
            name = item.findViewById(R.id.rowName);
            address = item.findViewById(R.id.rowAddress);
            score = item.findViewById(R.id.rowScore);
            favorite = item.findViewById(R.id.rowFavorite);
        }
    }
}
