package vn.edu.course.foody.ui;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.view.OneShotPreDrawListener;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.button.MaterialButton;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.google.android.material.snackbar.Snackbar;
import vn.edu.course.foody.R;
import vn.edu.course.foody.data.Dish;
import vn.edu.course.foody.data.Restaurant;
import vn.edu.course.foody.data.RestaurantDetails;
import vn.edu.course.foody.data.Review;

public final class DetailFragment extends Fragment {
    private int ratingFilter;
    private RestaurantPhotoReveal photoReveal;
    public DetailFragment() {
        super(R.layout.fragment_detail);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedState) {
        DetailViewModel model = new ViewModelProvider(this).get(DetailViewModel.class);
        NavController navigation = NavHostFragment.findNavController(this);
        View loading = view.findViewById(R.id.loading);
        View missing = view.findViewById(R.id.detailMissing);
        android.widget.ScrollView content = view.findViewById(R.id.detailScroll);
        View action = view.findViewById(R.id.detailAction);
        ratingFilter = savedState == null ? 0 : savedState.getInt("ratingFilter");
        ImageView photo = view.findViewById(R.id.detailPhoto);
        photoReveal = new RestaurantPhotoReveal(this, view, savedState == null);
        LiquidGlassLayout surface = view.findViewById(R.id.detailToolbarSurface);
        surface.setMaterial(GlassBackdrop.Material.CARD);
        TextView toolbarTitle = view.findViewById(R.id.detailToolbarTitle);
        View shareButton = view.findViewById(R.id.detailShare);
        float density = getResources().getDisplayMetrics().density;
        Runnable updateToolbar = () -> {
            float y = Math.max(0, content.getScrollY());
            float distance = Math.max(1, photo.getHeight() - 84 * density);
            float t = Math.max(0, Math.min(1, (y / distance - .42f) / .58f));
            float coverage = t * t * (3f - 2f * t);
            surface.setAlpha(coverage);
            toolbarTitle.setAlpha(Math.max(0, coverage * 2 - 1));
            photo.setTranslationY(FoodyMotion.enabled(view.getContext())
                    ? Math.min(y * .18f, 42f * density) : 0);
        };
        content.setOnScrollChangeListener((v, x, y, oldX, oldY) -> updateToolbar.run());
        action.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (b - t != content.getPaddingBottom()) content.setPadding(0, 0, 0, b - t);
        });
        ((View) photo.getParent()).setClipToOutline(true);
        View noPhoto = view.findViewById(R.id.detailNoPhoto);
        TextView name = view.findViewById(R.id.detailName);
        TextView category = view.findViewById(R.id.detailCategory);
        TextView address = view.findViewById(R.id.detailAddress);
        TextView hours = view.findViewById(R.id.detailHours);
        TextView score = view.findViewById(R.id.detailScore);
        MaterialButton call = view.findViewById(R.id.call);
        FavoriteGlassButton favorite = view.findViewById(R.id.favorite);
        LiquidGlassButton compose = view.findViewById(R.id.openReview);
        compose.setPrimary(true);
        LinearLayout dishes = view.findViewById(R.id.dishes);
        LinearLayout reviews = view.findViewById(R.id.reviewList);
        favorite.setOnClickListener(v -> model.toggleFavorite());
        compose.setOnClickListener(v -> {
            if (!photoReveal.current()) return;
            Bundle arguments = new Bundle();
            arguments.putLong("restaurantId", requireArguments().getLong("restaurantId"));
            navigation.navigate(R.id.openReview, arguments);
        });
        FoodyMotion.press(photo);
        photo.setContentDescription(getString(R.string.open_photo));

        RestaurantDetails[] rendered = {null};
        model.state().observe(getViewLifecycleOwner(), state -> {
            loading.setVisibility(state.loading ? View.VISIBLE : View.GONE);
            missing.setVisibility(!state.loading && state.details == null ? View.VISIBLE : View.GONE);
            content.setVisibility(state.details == null ? View.GONE : View.VISIBLE);
            action.setVisibility(content.getVisibility());
            favorite.setVisibility(content.getVisibility());
            shareButton.setVisibility(content.getVisibility());
            if (!state.loading) photoReveal.ready(state.details != null);
            if (state.details == null) return;

            Restaurant item = state.details.restaurant;
            if (rendered[0] != state.details) {
                rendered[0] = state.details;
                if (!Long.valueOf(item.id).equals(photo.getTag(R.id.restaurantPhotoId))) {
                    RestaurantPresentation.bindPhoto(photo, noPhoto, item);
                }
                photo.setOnClickListener(v -> {
                    if (item.coverPhoto.isEmpty()) PhotoPreviewDialog.open(getParentFragmentManager(),
                            RestaurantPresentation.photo(item.id));
                    else PhotoPreviewDialog.open(getParentFragmentManager(), item.coverPhoto);
                });
                RestaurantPresentation.bindHours(hours, item.id);
                ContributionPreviewView contribution = view.findViewById(R.id.detailContribution);
                contribution.setVisibility(state.details.info == null ? View.GONE : View.VISIBLE);
                if (state.details.info != null) {
                    vn.edu.course.foody.data.RestaurantSubmission data = vn.edu.course.foody.data.RestaurantSubmission.decode(state.details.info.payload);
                    hours.setText(ContributionPreviewView.hours(requireContext(), data));
                    contribution.setPhotoAction(uri -> PhotoPreviewDialog.open(getParentFragmentManager(), uri));
                    contribution.bind(data, false);
                }
                name.setText(item.name);
                toolbarTitle.setText(item.name);
                Cuisine cuisine = Cuisine.fromKey(item.category);
                category.setText(cuisine == Cuisine.NOODLES ? R.string.filter_noodles : cuisine.label);
                address.setText(item.address);
                view.findViewById(R.id.detailDirections).setOnClickListener(v -> {
                    if (!photoReveal.current()) return;
                    Bundle args = new Bundle();
                    args.putLong("restaurantId", item.id);
                    navigation.navigate(R.id.restaurantMapFragment, args);
                });
                shareButton.setOnClickListener(v -> {
                    String url = MapDirections.url(item);
                    Intent share = new Intent(Intent.ACTION_SEND).setType("text/plain")
                            .putExtra(Intent.EXTRA_TEXT, item.name + "\n" + item.address
                                    + (url == null ? "" : "\n" + url));
                    try { startActivity(Intent.createChooser(share, getString(R.string.share_place))); }
                    catch (ActivityNotFoundException | SecurityException e) { GlassNotice.make(requireView(), R.string.error_save, Snackbar.LENGTH_SHORT).show(); }
                });
                int stars = 0;
                for (Review review : state.details.reviews) stars += review.rating;
                int count = state.details.reviews.size();
                RestaurantPresentation.bindScore(score, count == 0 ? 0 : (double) stars / count, count);
                call.setVisibility(item.phone.isEmpty() ? View.GONE : View.VISIBLE);
                call.setOnClickListener(v -> dial(item.phone));
                renderDishes(dishes, state.details.dishes);
                renderReviewFilters(view.findViewById(R.id.reviewFilters), reviews, state.details.reviews);
                renderDistribution(view.findViewById(R.id.ratingDistribution), state.details.reviews);
                OneShotPreDrawListener.add(view, updateToolbar);
            }
            favorite.setEnabled(!state.toggling);
            favorite.bind(item.id, item.favorite);
            if (state.saveFailed) {
                GlassNotice.make(requireView(), R.string.error_save, Snackbar.LENGTH_SHORT).show();
                model.clearFailure();
            }
        });
    }

    private void renderReviewFilters(LinearLayout filters, LinearLayout list, List<Review> reviews) {
        int[] counts = new int[6];
        for (Review review : reviews) if (review.rating >= 1 && review.rating <= 5) counts[review.rating]++;
        if (counts[ratingFilter] == 0) ratingFilter = 0;
        filters.removeAllViews();
        filters.setVisibility(reviews.isEmpty() ? View.GONE : View.VISIBLE);
        for (int i : new int[]{0, 5, 4, 3, 2, 1}) {
            if (i != 0 && counts[i] == 0) continue;
            LiquidGlassButton filter = new LiquidGlassButton(requireContext());
            filter.setText(i == 0 ? getString(R.string.review_filter_all)
                    : getResources().getQuantityString(R.plurals.review_filter_stars, i, i, counts[i]));
            filter.setSelected(i == ratingFilter);
            filter.setOnClickListener(v -> {
                if (ratingFilter == i) return;
                ratingFilter = i;
                for (int j = 0; j < filters.getChildCount(); j++)
                    filters.getChildAt(j).setSelected(filters.getChildAt(j) == v);
                renderReviews(list, reviews);
                FoodyMotion.fade(list);
            });
            filters.addView(filter);
        }
        renderReviews(list, reviews);
    }

    private void renderDishes(LinearLayout parent, List<Dish> dishes) {
        parent.removeAllViews();
        NumberFormat format = NumberFormat.getIntegerInstance(
                getResources().getConfiguration().getLocales().get(0));
        if (dishes.isEmpty()) parent.addView(body(getText(R.string.no_dishes)));
        for (Dish dish : dishes) {
            LinearLayout row = new LinearLayout(requireContext());
            int gap = Math.round(4 * getResources().getDisplayMetrics().density);
            row.setPadding(0, gap, 0, gap);
            TextView dishName = body(dish.name);
            TextView price = body(getString(R.string.price, format.format(dish.price)));
            price.setTextAppearance(R.style.FoodyLabel);
            LinearLayout.LayoutParams nameSize = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
            nameSize.setMarginEnd(gap * 2);
            row.addView(dishName, nameSize);
            row.addView(price);
            parent.addView(row);
        }
    }

    private void renderReviews(LinearLayout parent, List<Review> reviews) {
        parent.removeAllViews();
        if (reviews.isEmpty()) {
            parent.addView(body(getText(R.string.no_reviews)));
            return;
        }
        List<Review> newestFirst = new ArrayList<>(reviews);
        if (ratingFilter != 0) newestFirst.removeIf(r -> r.rating != ratingFilter);
        newestFirst.sort(Comparator.comparingLong((Review review) -> review.id).reversed());
        LayoutInflater inflater = getLayoutInflater();
        for (Review review : newestFirst) {
            View row = inflater.inflate(R.layout.item_review, parent, false);
            TextView author = row.findViewById(R.id.reviewAuthor);
            TextView score = row.findViewById(R.id.reviewScore);
            TextView comment = row.findViewById(R.id.reviewText);
            author.setText(review.author.isEmpty() ? getText(R.string.your_review) : review.author);
            score.setText(getString(R.string.review_score, review.rating));
            RestaurantPresentation.bindStar(score, true);
            score.setContentDescription(getString(R.string.stars, review.rating));
            comment.setText(review.comment);
            comment.setMaxLines(4);
            comment.setEllipsize(android.text.TextUtils.TruncateAt.END);
            if (review.comment.length() > 160) {
                LiquidGlassButton expand = new LiquidGlassButton(requireContext());
                expand.setText(R.string.expand_review);
                expand.setMinHeight(Math.round(48 * getResources().getDisplayMetrics().density));
                expand.setOnClickListener(v -> {
                    boolean opening = comment.getMaxLines() == 4;
                    if (FoodyMotion.enabled(requireContext())) android.transition.TransitionManager.beginDelayedTransition((android.view.ViewGroup) row, new android.transition.AutoTransition().setDuration(220));
                    comment.setMaxLines(opening ? Integer.MAX_VALUE : 4);
                    expand.setText(opening ? R.string.collapse_review : R.string.expand_review);
                });
                ((android.view.ViewGroup) comment.getParent()).addView(expand);
            }
            comment.setVisibility(review.comment.isEmpty() ? View.GONE : View.VISIBLE);
            ReviewPhotos.show(row.findViewById(R.id.publishedPhotos), ReviewPhotos.parse(review.photos), null);
            parent.addView(row);
        }
    }

    private void renderDistribution(LinearLayout parent, List<Review> reviews) {
        parent.removeAllViews();
        if (reviews.isEmpty()) return;
        int[] counts = new int[5];
        for (Review review : reviews) if (review.rating >= 1 && review.rating <= 5) counts[review.rating - 1]++;
        float density = getResources().getDisplayMetrics().density;
        for (int stars = 5; stars >= 1; stars--) {
            LinearLayout row = new LinearLayout(requireContext()); row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            TextView label = body(getString(R.string.review_score, stars));
            row.addView(label, new LinearLayout.LayoutParams((int)(64 * density), -2));
            com.google.android.material.progressindicator.LinearProgressIndicator bar = new com.google.android.material.progressindicator.LinearProgressIndicator(requireContext());
            bar.setMax(reviews.size()); bar.setTrackCornerRadius((int)(4 * density));
            bar.setIndicatorColor(requireContext().getColor(R.color.foody_primary));
            bar.setTrackColor(requireContext().getColor(R.color.foody_tint));
            bar.setContentDescription(getString(R.string.stars, stars) + ": " + counts[stars - 1]);
            row.addView(bar, new LinearLayout.LayoutParams(0, (int)(8 * density), 1));
            TextView count = body(String.valueOf(counts[stars - 1])); count.setGravity(android.view.Gravity.END);
            row.addView(count, new LinearLayout.LayoutParams((int)(36 * density), -2));
            parent.addView(row);
            bar.setProgressCompat(counts[stars - 1], FoodyMotion.enabled(requireContext()));
        }
    }

    private TextView body(CharSequence text) {
        TextView view = new TextView(requireContext());
        view.setTextAppearance(R.style.FoodyBody);
        view.setText(text);
        return view;
    }

    private void dial(String phone) {
        try {
            startActivity(new Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", phone, null)));
        } catch (ActivityNotFoundException | SecurityException error) {
            GlassNotice.make(requireView(), R.string.dial_error, Snackbar.LENGTH_SHORT).show();
        }
    }

    @Override public void onResume() {
        super.onResume();
        if (photoReveal != null) photoReveal.setEnabled(true);
    }

    @Override public void onPause() {
        if (photoReveal != null) {
            photoReveal.setEnabled(false);
            photoReveal.settle();
        }
        super.onPause();
    }

    @Override public void onSaveInstanceState(@NonNull Bundle out) {
        out.putInt("ratingFilter", ratingFilter);
        super.onSaveInstanceState(out);
    }

    @Override public void onDestroyView() {
        if (photoReveal != null) photoReveal.settle();
        photoReveal = null;
        super.onDestroyView();
    }
}
