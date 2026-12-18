package vn.edu.course.foody.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.OvershootInterpolator;
import android.widget.ImageView;
import android.widget.TextView;
import java.util.List;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import vn.edu.course.foody.R;
import vn.edu.course.foody.data.Restaurant;
import vn.edu.course.foody.data.RestaurantSummary;

final class RestaurantAdapter extends ListAdapter<RestaurantSummary, RestaurantAdapter.Holder> {
    private static final Object FAVORITE = new Object();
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
                    return sameDetails(old, next) && old.restaurant.favorite == next.restaurant.favorite;
                }

                @Override public Object getChangePayload(@NonNull RestaurantSummary old,
                                                         @NonNull RestaurantSummary next) {
                    return sameDetails(old, next) ? FAVORITE : null;
                }

                private boolean sameDetails(RestaurantSummary old, RestaurantSummary next) {
                    return old.restaurant.name.equals(next.restaurant.name)
                            && old.restaurant.address.equals(next.restaurant.address)
                            && old.restaurant.coverPhoto.equals(next.restaurant.coverPhoto)
                            && old.restaurant.category.equals(next.restaurant.category)
                            && old.ratingCount == next.ratingCount
                            && old.ratingAverage == next.ratingAverage;
                }
            };

    private final Selection selection;
    private final Favorite favorite;
    private boolean playEntry;

    RestaurantAdapter(Selection selection, Favorite favorite) {
        super(DIFF);
        this.selection = selection;
        this.favorite = favorite;
        setHasStableIds(true);
        setStateRestorationPolicy(StateRestorationPolicy.PREVENT_WHEN_EMPTY);
    }

    @Override public long getItemId(int position) {
        // Bundled restaurant -1 is a valid record, but RecyclerView reserves -1.
        long id = getItem(position).restaurant.id;
        return id == RecyclerView.NO_ID ? 0 : id;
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
    public void onBindViewHolder(@NonNull Holder holder, int position, @NonNull List<Object> changes) {
        if (changes.contains(FAVORITE)) bindFavorite(holder, getItem(position).restaurant);
        else onBindViewHolder(holder, position);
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
        bindFavorite(holder, restaurant);
        holder.itemView.setOnClickListener(v -> selection.open(restaurant, holder.photo));
    }

    private void bindFavorite(Holder holder, Restaurant restaurant) {
        holder.favorite.bind(restaurant.id, restaurant.favorite);
        holder.favorite.setEnabled(true);
        holder.favorite.setOnClickListener(v -> {
            holder.favorite.setEnabled(false);
            if (!restaurant.favorite) {
                CelebrationView burst = holder.itemView.findViewById(R.id.heartParticles);
                burst.burst(v.getX() + v.getWidth() / 2f, v.getY() + v.getHeight() / 2f, false);
            }
            favorite.toggle(restaurant, () -> {
                int position = holder.getBindingAdapterPosition();
                if (position != RecyclerView.NO_POSITION && getItem(position).restaurant.id == restaurant.id) {
                    holder.favorite.setEnabled(true);
                }
            });
        });
    }

    @Override
    public void onViewAttachedToWindow(@NonNull Holder holder) {
        View card = holder.itemView;
        int position = holder.getBindingAdapterPosition();
        if (!playEntry || position < 0 || position >= 6 || !FoodyMotion.enabled(card.getContext())) {
            return;
        }
        card.setAlpha(.65f);
        card.setTranslationY(12f * card.getResources().getDisplayMetrics().density);
        card.animate().alpha(1f).translationY(0f)
                .setStartDelay(position * 26L)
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
        final FavoriteGlassButton favorite;

        Holder(View item) {
            super(item);
            FoodyMotion.press(item);
            photo = item.findViewById(R.id.rowPhoto);
            placeholder = item.findViewById(R.id.rowNoPhoto);
            name = item.findViewById(R.id.rowName);
            address = item.findViewById(R.id.rowAddress);
            score = item.findViewById(R.id.rowScore);
            favorite = item.findViewById(R.id.rowFavorite);
        }
    }
}
