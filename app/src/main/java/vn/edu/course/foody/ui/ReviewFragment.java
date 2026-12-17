package vn.edu.course.foody.ui;

import android.content.Intent;
import android.graphics.drawable.Animatable;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.widget.AppCompatImageButton;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import vn.edu.course.foody.R;
import vn.edu.course.foody.data.Restaurant;

public final class ReviewFragment extends Fragment {
    private final ActivityResultLauncher<PickVisualMediaRequest> pickPhotos =
            registerForActivityResult(new ActivityResultContracts.PickMultipleVisualMedia(
                    ReviewViewModel.PHOTO_LIMIT), this::onPhotosPicked);
    private final ActivityResultLauncher<PickVisualMediaRequest> pickPhoto =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(),
                    uri -> {
                        if (uri != null) onPhotosPicked(Collections.singletonList(uri));
                    });

    private ReviewViewModel model;
    private int starAnimationGeneration;

    public ReviewFragment() {
        super(R.layout.fragment_review);
    }

    @Override
    public void onCreate(Bundle savedState) {
        super.onCreate(savedState);
        model = new ViewModelProvider(this).get(ReviewViewModel.class);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedState) {
        View back = view.findViewById(R.id.back);
        for (int id : new int[]{R.id.reviewTitle, R.id.reviewQuestionTitle,
                R.id.reviewPhotosTitle, R.id.reviewSavedMessage}) {
            ViewCompat.setAccessibilityHeading(view.findViewById(id), true);
        }
        View form = view.findViewById(R.id.reviewScroll);
        View confirmation = view.findViewById(R.id.reviewSuccess);
        View venue = view.findViewById(R.id.reviewVenue);
        ImageView check = view.findViewById(R.id.reviewCheck);
        CelebrationView confetti = view.findViewById(R.id.reviewConfetti);
        ImageView venuePhoto = view.findViewById(R.id.reviewVenuePhoto);
        venuePhoto.setClipToOutline(true);
        TextView name = view.findViewById(R.id.reviewVenueName);
        TextView address = view.findViewById(R.id.reviewVenueAddress);
        LinearLayout rating = view.findViewById(R.id.rating);
        EditText comment = view.findViewById(R.id.reviewComment);
        MaterialButton addPhoto = view.findViewById(R.id.addReviewPhoto);
        LiquidGlassButton submit = view.findViewById(R.id.sendReview);
        submit.setPrimary(true);
        ChipGroup photos = view.findViewById(R.id.reviewPhotos);

        back.setOnClickListener(v -> goBack());
        addPhoto.setOnClickListener(v -> launchPicker());
        submit.setOnClickListener(v -> {
            if (model.status().getValue() == ReviewViewModel.Status.SAVED) goBack();
            else model.submit();
        });
        addStarButtons(rating);
        comment.setText(model.comment());
        comment.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                model.setComment(s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        Runnable updateButtons = () -> {
            ReviewViewModel.Status status = model.status().getValue();
            Integer value = model.rating().getValue();
            boolean saving = status == ReviewViewModel.Status.SAVING;
            boolean saved = status == ReviewViewModel.Status.SAVED;
            boolean ready = model.restaurant().getValue() != null;
            submit.setEnabled(saved || (!saving && ready && value != null && value > 0));
            submit.setText(saved ? R.string.return_to_detail
                    : saving ? R.string.saving : R.string.send_review);
            addPhoto.setEnabled(!saving && model.photoUris().size() < ReviewViewModel.PHOTO_LIMIT);
            comment.setEnabled(!saving);
            for (int i = 0; i < rating.getChildCount(); i++) rating.getChildAt(i).setEnabled(!saving);
        };

        model.restaurant().observe(getViewLifecycleOwner(), details -> {
            venue.setVisibility(details == null ? View.GONE : View.VISIBLE);
            if (details != null) {
                Restaurant restaurant = details.restaurant;
                name.setText(restaurant.name);
                address.setText(restaurant.address);
                int photo = RestaurantPresentation.photo(restaurant.id);
                venuePhoto.setImageResource(photo == 0 ? R.drawable.ic_foody_photo : photo);
                venuePhoto.setScaleType(photo == 0 ? ImageView.ScaleType.CENTER_INSIDE
                        : ImageView.ScaleType.CENTER_CROP);
                if (!restaurant.coverPhoto.isEmpty()) {
                    venuePhoto.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    vn.edu.course.foody.data.ContributionPhotos.load(venuePhoto, restaurant.coverPhoto, 600);
                }
            } else {
                GlassNotice.make(view, R.string.detail_missing, Snackbar.LENGTH_LONG).setAnchorView(submit).show();
            }
            updateButtons.run();
        });
        model.rating().observe(getViewLifecycleOwner(), selected -> {
            TextView mood = view.findViewById(R.id.ratingMood);
            mood.setText(new int[]{R.string.rating_0, R.string.rating_1, R.string.rating_2, R.string.rating_3, R.string.rating_4, R.string.rating_5}[Math.max(0, Math.min(5, selected))]);
            mood.setTextColor(requireContext().getColor(selected >= 4 ? R.color.foody_success : R.color.foody_primary));
            FoodyMotion.fade(mood);
            for (int i = 0; i < rating.getChildCount(); i++) {
                ImageView button = (ImageView) rating.getChildAt(i);
                button.setImageResource(i < selected ? R.drawable.ic_foody_star_full
                        : R.drawable.ic_foody_star_outline);
                button.setSelected(i + 1 == selected);
            }
            updateButtons.run();
        });
        model.photos().observe(getViewLifecycleOwner(), values -> {
            ReviewPhotos.show(photos, values, model::removePhoto);
            updateButtons.run();
        });

        boolean[] alreadyConfirmed = {model.status().getValue() == ReviewViewModel.Status.SAVED};
        model.status().observe(getViewLifecycleOwner(), status -> {
            boolean saved = status == ReviewViewModel.Status.SAVED;
            form.setVisibility(saved ? View.GONE : View.VISIBLE);
            confirmation.setVisibility(saved ? View.VISIBLE : View.GONE);
            if (saved && !alreadyConfirmed[0]) {
                alreadyConfirmed[0] = true;
                hideKeyboard(view);
                if (FoodyMotion.enabled(view.getContext())) {
                    check.setImageResource(R.drawable.ic_foody_check_animated);
                    if (check.getDrawable() instanceof Animatable) {
                        ((Animatable) check.getDrawable()).start();
                    }
                    confetti.postDelayed(() -> confetti.burst(
                            check.getLeft() + check.getWidth() / 2f,
                            check.getTop() + check.getHeight() / 2f, true), 120);
                }
            }
            if (status == ReviewViewModel.Status.FAILED) {
                GlassNotice.make(view, R.string.error_save, Snackbar.LENGTH_LONG).setAnchorView(submit).show();
                model.clearFailure();
            }
            updateButtons.run();
        });
    }

    private void addStarButtons(LinearLayout row) {
        int size = ReviewPhotos.dp(requireContext(), 49);
        int gap = ReviewPhotos.dp(requireContext(), 6);
        TypedValue ripple = new TypedValue();
        requireContext().getTheme().resolveAttribute(
                android.R.attr.selectableItemBackgroundBorderless, ripple, true);
        for (int value = 1; value <= 5; value++) {
            final int stars = value;
            AppCompatImageButton button = new AppCompatImageButton(requireContext());
            button.setBackgroundResource(ripple.resourceId);
            button.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            button.setContentDescription(getResources().getQuantityString(R.plurals.rating_choice, value, value));
            LinearLayout.LayoutParams target = new LinearLayout.LayoutParams(0, size, 1f);
            if (value > 1) target.setMarginStart(gap);
            row.addView(button, target);
            button.setOnClickListener(v -> {
                FoodyMotion.confirm(v);
                model.rate(stars);
                playStars(row, stars);
            });
        }
    }

    private void playStars(LinearLayout row, int count) {
        if (!FoodyMotion.enabled(row.getContext())) return;
        int generation = ++starAnimationGeneration;
        CelebrationView sparkles = ((View) row.getParent()).findViewById(R.id.starSparkles);
        for (int i = 0; i < row.getChildCount(); i++) {
            ImageView star = (ImageView) row.getChildAt(i);
            star.animate().cancel();
            star.setScaleX(1f);
            star.setScaleY(1f);
            star.setImageResource(R.drawable.ic_foody_star_outline);
        }
        for (int i = 0; i < count; i++) {
            final int index = i;
            ImageView star = (ImageView) row.getChildAt(i);
            star.postDelayed(() -> {
                if (!star.isAttachedToWindow() || generation != starAnimationGeneration) return;
                star.setImageResource(R.drawable.ic_foody_star_full);
                star.setScaleX(.78f);
                star.setScaleY(.78f);
                star.animate().scaleX(1f).scaleY(1f).setDuration(230)
                        .setInterpolator(new OvershootInterpolator(2f)).start();
                if (index == count - 1) {
                    sparkles.burst(star.getLeft() + star.getWidth() / 2f,
                            star.getTop() + star.getHeight() / 2f, false);
                }
            }, i * 55L);
        }
    }

    private void launchPicker() {
        int remaining = ReviewViewModel.PHOTO_LIMIT - model.photoUris().size();
        if (remaining <= 0) return;
        PickVisualMediaRequest.Builder request = new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE);
        if (remaining == 1) pickPhoto.launch(request.build());
        else pickPhotos.launch(request.setMaxItems(remaining).build());
    }

    private void onPhotosPicked(List<Uri> uris) {
        if (uris.isEmpty()) return;
        List<String> selected = new ArrayList<>(model.photoUris());
        List<String> accepted = new ArrayList<>();
        boolean limitReached = false;
        boolean failed = false;
        for (Uri uri : uris) {
            String value = uri.toString();
            if (selected.contains(value)) continue;
            if (selected.size() == ReviewViewModel.PHOTO_LIMIT) {
                limitReached = true;
                break;
            }
            try {
                requireContext().getContentResolver().takePersistableUriPermission(uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION);
                selected.add(value);
                accepted.add(value);
            } catch (SecurityException error) {
                failed = true;
            }
        }
        if (!accepted.isEmpty()) model.addPhotos(accepted);
        View view = getView();
        if (view == null) return;
        MaterialButton submit = view.findViewById(R.id.sendReview);
        if (failed || limitReached) {
            CharSequence message = failed ? getText(R.string.photo_unavailable)
                    : getString(R.string.photo_limit, ReviewViewModel.PHOTO_LIMIT);
            GlassNotice.make(view, message, Snackbar.LENGTH_LONG).setAnchorView(submit).show();
        }
    }

    @Override
    public void onDestroyView() {
        starAnimationGeneration++;
        super.onDestroyView();
    }

    private void goBack() {
        hideKeyboard(requireView());
        NavHostFragment.findNavController(this).popBackStack();
    }

    private static void hideKeyboard(View view) {
        WindowInsetsControllerCompat controller = ViewCompat.getWindowInsetsController(view);
        if (controller != null) controller.hide(WindowInsetsCompat.Type.ime());
    }
}
