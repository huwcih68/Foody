package vn.edu.course.foody.ui;

import android.animation.ValueAnimator;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Animatable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.content.res.AppCompatResources;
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
    private AlertDialog discardDialog;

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
        FormViewport.install(view);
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
        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(),
                new OnBackPressedCallback(true) {
                    @Override public void handleOnBackPressed() { goBack(); }
                });
        addPhoto.setOnClickListener(v -> launchPicker());
        submit.setOnClickListener(v -> {
            if (model.status().getValue() == ReviewViewModel.Status.SAVED) goBack();
            else {
                hideKeyboard(view);
                model.submit();
            }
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
                venuePhoto.setScaleType(ImageView.ScaleType.CENTER_CROP);
                if (!restaurant.coverPhoto.isEmpty()) {
                    vn.edu.course.foody.data.ContributionPhotos.load(venuePhoto, restaurant.coverPhoto, 320);
                } else if (photo != 0) {
                    RestaurantPhotos.load(venuePhoto, photo);
                } else {
                    venuePhoto.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
                    venuePhoto.setImageResource(R.drawable.ic_foody_photo);
                }
            } else {
                GlassNotice.make(view, R.string.detail_missing, Snackbar.LENGTH_LONG).setAnchorView(submit).show();
            }
            updateButtons.run();
        });
        int[] previousRating = {-1};
        model.rating().observe(getViewLifecycleOwner(), selected -> {
            TextView mood = view.findViewById(R.id.ratingMood);
            mood.setText(new int[]{R.string.rating_0, R.string.rating_1, R.string.rating_2, R.string.rating_3, R.string.rating_4, R.string.rating_5}[Math.max(0, Math.min(5, selected))]);
            mood.setTextColor(requireContext().getColor(selected >= 4 ? R.color.foody_success : R.color.foody_primary));
            int previous = previousRating[0];
            previousRating[0] = selected;
            boolean animate = previous >= 0 && FoodyMotion.enabled(requireContext());
            if (animate) FoodyMotion.fade(mood);
            for (int i = 0; i < rating.getChildCount(); i++) {
                RatingStar button = (RatingStar) rating.getChildAt(i);
                int order = selected >= previous ? i - previous : previous - i - 1;
                button.update(i < selected, i + 1 == selected, animate, Math.max(0, order) * 32L);
            }
            updateButtons.run();
        });
        model.photos().observe(getViewLifecycleOwner(), values -> {
            ReviewPhotos.show(photos, values, uri -> {
                if (model.status().getValue() == ReviewViewModel.Status.EDITING) model.removePhoto(uri);
            });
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
        int size = getResources().getDimensionPixelSize(R.dimen.foody_touch_target);
        int gap = getResources().getDimensionPixelSize(R.dimen.foody_space_1);
        TypedValue ripple = new TypedValue();
        requireContext().getTheme().resolveAttribute(
                android.R.attr.selectableItemBackgroundBorderless, ripple, true);
        for (int value = 1; value <= 5; value++) {
            final int stars = value;
            RatingStar button = new RatingStar(requireContext());
            button.setBackgroundResource(ripple.resourceId);
            button.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            button.setContentDescription(getResources().getQuantityString(R.plurals.rating_choice, value, value));
            LinearLayout.LayoutParams target = new LinearLayout.LayoutParams(0, size, 1f);
            if (value > 1) target.setMarginStart(gap);
            row.addView(button, target);
            button.setOnClickListener(v -> {
                FoodyMotion.confirm(v);
                model.rate(stars);
                if (FoodyMotion.enabled(v.getContext())) {
                    CelebrationView sparkles = ((View) row.getParent()).findViewById(R.id.starSparkles);
                    sparkles.burst(v.getLeft() + v.getWidth() / 2f, v.getHeight() / 2f, false);
                }
            });
        }
    }

    /** Crossfade only the changed stars, even when a second tap interrupts the first wave. */
    private static final class RatingStar extends AppCompatImageButton {
        private final Drawable empty, full;
        private final ValueAnimator motion = ValueAnimator.ofFloat(0, 1);
        private float fill, from, to, initialScale;
        private boolean pulse;

        RatingStar(Context context) {
            super(context);
            empty = AppCompatResources.getDrawable(context, R.drawable.ic_foody_star_outline).mutate();
            full = AppCompatResources.getDrawable(context, R.drawable.ic_foody_star_full).mutate();
            empty.setTint(context.getColor(R.color.foody_muted));
            setImageDrawable(new LayerDrawable(new Drawable[]{empty, full}));
            render(0, 1);
            motion.setDuration(FoodyMotion.MICRO);
            motion.addUpdateListener(a -> {
                float t = (float) a.getAnimatedValue();
                float bounce = (float) Math.sin(Math.PI * t) * (pulse ? .13f : .055f);
                render(from + (to - from) * t, initialScale + (1 - initialScale) * t + bounce);
            });
        }

        void update(boolean filled, boolean selected, boolean animate, long delay) {
            setSelected(selected);
            motion.cancel();
            from = fill;
            to = filled ? 1 : 0;
            initialScale = getScaleX();
            pulse = selected;
            if (!animate || (!selected && from == to && initialScale == 1)) {
                render(to, 1);
            } else {
                motion.setStartDelay(delay);
                motion.start();
            }
        }

        private void render(float amount, float scale) {
            fill = amount;
            full.setAlpha(Math.round(255 * fill));
            empty.setAlpha(255 - full.getAlpha());
            setScaleX(scale);
            setScaleY(scale);
        }

        @Override protected void onDetachedFromWindow() {
            motion.cancel();
            render(to, 1);
            super.onDetachedFromWindow();
        }
    }

    private void launchPicker() {
        int remaining = ReviewViewModel.PHOTO_LIMIT - model.photoUris().size();
        if (remaining <= 0) return;
        PickVisualMediaRequest.Builder request = new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE);
        hideKeyboard(requireView());
        try {
            if (remaining == 1) pickPhoto.launch(request.build());
            else pickPhotos.launch(request.setMaxItems(remaining).build());
        } catch (ActivityNotFoundException | SecurityException error) {
            GlassNotice.make(requireView(), R.string.form_picker_missing, Snackbar.LENGTH_LONG).show();
        }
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
        if (discardDialog != null) {
            discardDialog.dismiss();
            discardDialog = null;
        }
        super.onDestroyView();
    }

    private void goBack() {
        hideKeyboard(requireView());
        ReviewViewModel.Status status = model.status().getValue();
        if (status == ReviewViewModel.Status.SAVING) {
            GlassNotice.make(requireView(), R.string.contribution_wait, Snackbar.LENGTH_SHORT).show();
            return;
        }
        boolean hasInput = !model.comment().trim().isEmpty() || !model.photoUris().isEmpty()
                || !Integer.valueOf(0).equals(model.rating().getValue());
        if (status == ReviewViewModel.Status.SAVED || !hasInput) {
            exitReview();
        } else if (discardDialog == null || !discardDialog.isShowing()) {
            discardDialog = new FoodyDialogBuilder(requireContext())
                    .setTitle(R.string.review_leave_title)
                    .setMessage(R.string.review_leave_body)
                    .setNegativeButton(R.string.review_keep_editing, null)
                    .setPositiveButton(R.string.review_discard, (d, which) -> exitReview())
                    .show();
        }
    }

    private void exitReview() {
        androidx.navigation.NavController controller = NavHostFragment.findNavController(this);
        if (controller.getCurrentDestination() != null
                && controller.getCurrentDestination().getId() == R.id.reviewFragment) {
            controller.popBackStack();
        }
    }

    private static void hideKeyboard(View view) {
        WindowInsetsControllerCompat controller = ViewCompat.getWindowInsetsController(view);
        if (controller != null) controller.hide(WindowInsetsCompat.Type.ime());
    }
}
