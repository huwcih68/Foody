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
import android.widget.Toast;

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
import java.util.concurrent.TimeUnit;

import vn.edu.course.foody.R;
import vn.edu.course.foody.data.Dish;
import vn.edu.course.foody.data.Restaurant;
import vn.edu.course.foody.data.RestaurantDetails;
import vn.edu.course.foody.data.Review;

public final class DetailFragment extends Fragment {
    private android.app.Dialog photoDialog;
    private android.view.ViewTreeObserver.OnPreDrawListener photoReady;
    private RestaurantPhotoReveal photoReveal;
    public DetailFragment() {
        super(R.layout.fragment_detail);
    }

    @Override
    public void onCreate(Bundle savedState) {
        super.onCreate(savedState);
        if (requireArguments().getBoolean("sharedPhoto") && FoodyMotion.enabled(requireContext())) {
            setSharedElementEnterTransition(FoodyMotion.photoTransition());
            setSharedElementReturnTransition(FoodyMotion.photoTransition());
        }
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedState) {
        DetailViewModel model = new ViewModelProvider(this).get(DetailViewModel.class);
        NavController navigation = NavHostFragment.findNavController(this);
        View loading = view.findViewById(R.id.loading);
        View missing = view.findViewById(R.id.detailMissing);
        android.widget.ScrollView content = view.findViewById(R.id.detailScroll);
        View action = view.findViewById(R.id.detailAction);
        View back = view.findViewById(R.id.back);
        ImageView photo = view.findViewById(R.id.detailPhoto);
        photoReveal = RestaurantPhotoReveal.find(requireActivity().getWindow().getDecorView(),
                requireArguments().getLong("restaurantId"));
        android.widget.ScrollView detailScroll = content;
        android.graphics.drawable.ColorDrawable toolbarColor = new android.graphics.drawable.ColorDrawable(requireContext().getColor(R.color.foody_surface));
        toolbarColor.setAlpha(0);
        view.findViewById(R.id.detailToolbar).setBackground(toolbarColor);

        view.findViewById(R.id.detailToolbarTitle).setAlpha(0);
        detailScroll.setOnScrollChangeListener((v, x, y, oldX, oldY) -> {
            float progress = Math.min(1f, y / (220f * getResources().getDisplayMetrics().density));
            toolbarColor.setAlpha(Math.round(255 * progress));
            view.findViewById(R.id.detailToolbarTitle).setAlpha(progress);
            view.findViewById(R.id.detailToolbar).setElevation(Math.min(8f, y / 20f));
            if (FoodyMotion.enabled(v.getContext())) {
                photo.setTranslationY(Math.min(y * .18f,
                        42f * getResources().getDisplayMetrics().density));
            } else {
                photo.setTranslationY(0f);
            }
        });
        ((View) photo.getParent()).setClipToOutline(true);
        View noPhoto = view.findViewById(R.id.detailNoPhoto);
        TextView name = view.findViewById(R.id.detailName);
        TextView category = view.findViewById(R.id.detailCategory);
        TextView address = view.findViewById(R.id.detailAddress);
        TextView hours = view.findViewById(R.id.detailHours);
        TextView score = view.findViewById(R.id.detailScore);
        MaterialButton call = view.findViewById(R.id.call);
        MaterialButton favorite = view.findViewById(R.id.favorite);
        MaterialButton compose = view.findViewById(R.id.openReview);
        LinearLayout dishes = view.findViewById(R.id.dishes);
        LinearLayout reviews = view.findViewById(R.id.reviewList);
        boolean[] waitingForPhoto = {savedState == null && (photoReveal != null || getSharedElementEnterTransition() != null)};
        if (waitingForPhoto[0] && photoReveal == null) postponeEnterTransition(700, TimeUnit.MILLISECONDS);

        back.setOnClickListener(v -> leaveDetail(navigation));
        favorite.setOnClickListener(v -> {
            FoodyMotion.confirm(v);
            FoodyMotion.pop(v);
            model.toggleFavorite();
        });
        compose.setOnClickListener(v -> {
            if (navigation.getCurrentDestination() == null
                    || navigation.getCurrentDestination().getId() != R.id.detailFragment) return;
            Bundle arguments = new Bundle();
            arguments.putLong("restaurantId", requireArguments().getLong("restaurantId"));
            navigation.navigate(R.id.openReview, arguments);
        });
        FoodyMotion.press(back);
        FoodyMotion.press(call);
        FoodyMotion.press(favorite);
        FoodyMotion.press(compose);
        photo.setOnClickListener(v -> showPhoto(photo));
        FoodyMotion.press(photo);
        photo.setContentDescription(getString(R.string.open_photo));

        RestaurantDetails[] rendered = {null};
        model.state().observe(getViewLifecycleOwner(), state -> {
            loading.setVisibility(state.loading ? View.VISIBLE : View.GONE);
            missing.setVisibility(!state.loading && state.details == null ? View.VISIBLE : View.GONE);
            content.setVisibility(state.details == null ? View.GONE : View.VISIBLE);
            action.setVisibility(content.getVisibility());
            if (!state.loading && waitingForPhoto[0]) {
                waitingForPhoto[0] = false;
                // Room readiness does not imply that asynchronous image decoding is done.
                // Keep observing draw readiness until the image is available; the postpone
                // timeout remains the fallback for an unavailable or invalid local image.
                photoReady = () -> {
                    if (photoReveal != null || photo.getDrawable() != null || state.details == null) {
                        clearPhotoReady(view);
                        startPostponedEnterTransition();
                        if (photoReveal != null) {
                            if (state.details != null) photoReveal.start(photo, view.findViewById(R.id.detailInfo),
                                    view.findViewById(R.id.detailToolbar), action);
                            else photoReveal.finish();
                        }
                    }
                    return true;
                };
                view.getViewTreeObserver().addOnPreDrawListener(photoReady);
            }
            if (state.details == null) return;

            Restaurant item = state.details.restaurant;
            if (rendered[0] != state.details) {
                rendered[0] = state.details;
                RestaurantPresentation.bindPhoto(photo, noPhoto, item);
                RestaurantPresentation.bindHours(hours, item.id);
                ContributionPreviewView contribution = view.findViewById(R.id.detailContribution);
                contribution.setVisibility(state.details.info == null ? View.GONE : View.VISIBLE);
                if (state.details.info != null) {
                    vn.edu.course.foody.data.RestaurantSubmission data = vn.edu.course.foody.data.RestaurantSubmission.decode(state.details.info.payload);
                    hours.setText(ContributionPreviewView.hours(requireContext(), data));
                    contribution.setPhotoAction(uri -> PhotoPreviewDialog.create(uri).show(getParentFragmentManager(), "contributionPhoto"));
                    contribution.bind(data, false);
                }
                name.setText(item.name);
                Cuisine cuisine = Cuisine.fromKey(item.category);
                category.setText(cuisine == Cuisine.NOODLES ? R.string.filter_noodles : cuisine.label);
                address.setText(item.address);
                view.findViewById(R.id.detailDirections).setOnClickListener(v -> {
                    Bundle args = new Bundle();
                    args.putLong("restaurantId", item.id);
                    navigation.navigate(R.id.restaurantMapFragment, args);
                });
                view.findViewById(R.id.detailShare).setOnClickListener(v -> {
                    Intent share = new Intent(Intent.ACTION_SEND).setType("text/plain")
                            .putExtra(Intent.EXTRA_TEXT, item.name + "\n" + item.address);
                    try { startActivity(Intent.createChooser(share, getString(R.string.share_place))); }
                    catch (ActivityNotFoundException e) { Toast.makeText(requireContext(), R.string.error_save, Toast.LENGTH_SHORT).show(); }
                });
                int stars = 0;
                for (Review review : state.details.reviews) stars += review.rating;
                int count = state.details.reviews.size();
                RestaurantPresentation.bindScore(score, count == 0 ? 0 : (double) stars / count, count);
                call.setVisibility(item.phone.isEmpty() ? View.GONE : View.VISIBLE);
                call.setOnClickListener(v -> dial(item.phone));
                renderDishes(dishes, state.details.dishes);
                renderReviews(reviews, state.details.reviews);
                renderDistribution(view.findViewById(R.id.ratingDistribution), state.details.reviews);
                OneShotPreDrawListener.add(view, () -> {
                    float progress = Math.min(1f, detailScroll.getScrollY()
                            / (220f * getResources().getDisplayMetrics().density));
                    toolbarColor.setAlpha(Math.round(255 * progress));
                    view.findViewById(R.id.detailToolbarTitle).setAlpha(progress);
                });
            }
            favorite.setEnabled(!state.toggling);
            favorite.setText(item.favorite ? R.string.remove_favorite : R.string.save_favorite);
            if (state.saveFailed) {
                Toast.makeText(requireContext(), R.string.error_save, Toast.LENGTH_SHORT).show();
                model.clearFailure();
            }
        });
    }

    private void leaveDetail(NavController navigation) {
        if (!FoodyMotion.enabled(requireContext())) setSharedElementReturnTransition(null);
        navigation.popBackStack();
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
                com.google.android.material.button.MaterialButton expand = new com.google.android.material.button.MaterialButton(requireContext(), null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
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
        } catch (ActivityNotFoundException error) {
            Toast.makeText(requireContext(), R.string.dial_error, Toast.LENGTH_SHORT).show();
        }
    }

    private void showPhoto(ImageView source) {
        if (source.getDrawable() == null || source.getVisibility() != View.VISIBLE) return;
        android.app.Dialog dialog = new android.app.Dialog(requireContext());
        photoDialog = dialog;
        ImageView full = new ImageView(requireContext());
        full.setImageDrawable(source.getDrawable().getConstantState() == null
                ? source.getDrawable() : source.getDrawable().getConstantState().newDrawable().mutate());
        full.setScaleType(ImageView.ScaleType.FIT_CENTER);
        full.setBackgroundColor(android.graphics.Color.BLACK);
        full.setContentDescription(getString(R.string.close_photo));
        full.setOnClickListener(v -> dialog.dismiss());
        dialog.setContentView(full);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.black);
            dialog.getWindow().setLayout(-1, -1);
        }
        dialog.show();
        if (dialog.getWindow() != null) dialog.getWindow().setLayout(-1, -1);
    }

    @Override public void onDestroyView() {
        if (photoReveal != null) { photoReveal.finish(); photoReveal = null; }
        if (getView() != null) clearPhotoReady(getView());
        if (photoDialog != null) {
            photoDialog.dismiss();
            photoDialog = null;
        }
        super.onDestroyView();
    }

    private void clearPhotoReady(View view) {
        if (photoReady != null && view.getViewTreeObserver().isAlive()) {
            view.getViewTreeObserver().removeOnPreDrawListener(photoReady);
        }
        photoReady = null;
    }
}
