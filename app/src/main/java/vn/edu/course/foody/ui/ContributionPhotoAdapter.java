package vn.edu.course.foody.ui;

import android.view.*;
import android.widget.ImageView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.*;
import com.google.android.material.card.MaterialCardView;
import java.util.*;
import vn.edu.course.foody.R;
import vn.edu.course.foody.data.ContributionPhotos;

final class ContributionPhotoAdapter extends RecyclerView.Adapter<ContributionPhotoAdapter.Holder> {
    interface Actions { void remove(int index); void cover(int index); void replace(int index); void preview(String uri); }
    final ArrayList<String> photos = new ArrayList<>();
    private final Map<String, Long> stableIds = new HashMap<>();
    private long nextPhotoId;
    private String cover = "";
    boolean dragging;
    private final Actions actions;
    ContributionPhotoAdapter(Actions actions) { this.actions = actions; setHasStableIds(true); }
    void setPhotos(List<String> values, String nextCover) {
        if (dragging || (photos.equals(values) && cover.equals(nextCover))) return;
        List<String> old = new ArrayList<>(photos), next = new ArrayList<>(values);
        DiffUtil.DiffResult diff = DiffUtil.calculateDiff(new DiffUtil.Callback() {
            public int getOldListSize() { return old.size(); } public int getNewListSize() { return next.size(); }
            public boolean areItemsTheSame(int o, int n) { return old.get(o).equals(next.get(n)); }
            public boolean areContentsTheSame(int o, int n) { return old.get(o).equals(next.get(n)); }
        });
        String previous = cover; photos.clear(); photos.addAll(next); cover = nextCover; diff.dispatchUpdatesTo(this);
        if (!previous.equals(cover)) { int a = photos.indexOf(previous), b = photos.indexOf(cover); if (a >= 0) notifyItemChanged(a); if (b >= 0) notifyItemChanged(b); }
    }
    void move(int from, int to) { photos.add(to, photos.remove(from)); notifyItemMoved(from, to); }
    public long getItemId(int position) {
        return stableIds.computeIfAbsent(photos.get(position), key -> nextPhotoId++);
    }
    public int getItemCount() { return photos.size(); }
    @NonNull public Holder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_contribution_photo, parent, false));
    }
    public void onBindViewHolder(@NonNull Holder h, int position) {
        String uri = photos.get(position); boolean selected = uri.equals(cover);
        ContributionPhotos.load(h.photo, uri, 400);
        h.photo.setContentDescription(h.photo.getContext().getString(R.string.photo_number, position + 1));
        h.card.setStrokeColor(h.card.getContext().getColor(selected ? R.color.foody_accent : R.color.foody_line));
        h.cover.setText(selected ? R.string.contribution_cover : R.string.contribution_set_cover);
        h.cover.setSelected(selected);
        h.cover.setPrimary(selected);
        h.remove.setContentDescription(h.remove.getContext().getString(R.string.remove_photo, position + 1));
        h.replace.setContentDescription(h.replace.getContext().getString(R.string.contribution_replace_photo, position + 1));
        h.photo.setOnClickListener(v -> actions.preview(uri));
        h.remove.setOnClickListener(v -> { int p = h.getBindingAdapterPosition(); if (p != RecyclerView.NO_POSITION) actions.remove(p); });
        h.replace.setOnClickListener(v -> { int p = h.getBindingAdapterPosition(); if (p != RecyclerView.NO_POSITION) actions.replace(p); });
        h.cover.setOnClickListener(v -> {
            int p = h.getBindingAdapterPosition();
            if (p != RecyclerView.NO_POSITION) {
                actions.cover(p);
                FoodyMotion.confirm(v);
            }
        });
    }
    public void onViewAttachedToWindow(@NonNull Holder holder) {
        super.onViewAttachedToWindow(holder);
        if (FoodyMotion.enabled(holder.itemView.getContext())) { holder.itemView.setAlpha(.4f); holder.itemView.setScaleX(.96f); holder.itemView.setScaleY(.96f); holder.itemView.animate().alpha(1).scaleX(1).scaleY(1).setDuration(FoodyMotion.MICRO).start(); }
    }
    public void onViewRecycled(@NonNull Holder h) {
        h.photo.setTag(null);
        h.photo.setImageDrawable(null);
        h.itemView.animate().cancel();
        h.itemView.setAlpha(1);
        h.itemView.setScaleX(1);
        h.itemView.setScaleY(1);
        super.onViewRecycled(h);
    }
    static final class Holder extends RecyclerView.ViewHolder {
        final MaterialCardView card; final ImageView photo; final LiquidGlassButton cover; final View remove, replace;
        Holder(View v) { super(v); card = (MaterialCardView) v; photo = v.findViewById(R.id.contributionThumbnail); cover = v.findViewById(R.id.setContributionCover); remove = v.findViewById(R.id.removeContributionPhoto); replace = v.findViewById(R.id.replaceContributionPhoto); }
    }
}
