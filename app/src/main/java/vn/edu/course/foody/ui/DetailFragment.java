package vn.edu.course.foody.ui;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.button.MaterialButton;

import java.text.NumberFormat;
import java.util.Locale;

import vn.edu.course.foody.R;
import vn.edu.course.foody.data.Dish;
import vn.edu.course.foody.data.Restaurant;
import vn.edu.course.foody.data.RestaurantDetails;
import vn.edu.course.foody.data.Review;

public final class DetailFragment extends Fragment {
    public DetailFragment() {
        super(R.layout.fragment_detail);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedState) {
        DetailViewModel model = new ViewModelProvider(this).get(DetailViewModel.class);
        View loading = view.findViewById(R.id.loading);
        View missing = view.findViewById(R.id.detailMissing);
        View content = view.findViewById(R.id.detailScroll);
        TextView name = view.findViewById(R.id.detailName);
        TextView category = view.findViewById(R.id.detailCategory);
        TextView address = view.findViewById(R.id.detailAddress);
        TextView phone = view.findViewById(R.id.detailPhone);
        MaterialButton call = view.findViewById(R.id.call);
        MaterialButton favorite = view.findViewById(R.id.favorite);
        MaterialButton post = view.findViewById(R.id.sendReview);
        LinearLayout dishes = view.findViewById(R.id.dishes);
        LinearLayout reviews = view.findViewById(R.id.reviewList);
        RatingBar rating = view.findViewById(R.id.rating);
        EditText comment = view.findViewById(R.id.reviewComment);

        view.findViewById(R.id.back).setOnClickListener(v ->
                NavHostFragment.findNavController(this).popBackStack());
        favorite.setOnClickListener(v -> model.toggleFavorite());
        post.setOnClickListener(v -> {
            if (!model.addReview((int) rating.getRating(), comment.getText().toString())) {
                Toast.makeText(requireContext(), R.string.choose_rating, Toast.LENGTH_SHORT).show();
            }
        });
        model.state().observe(getViewLifecycleOwner(), state -> {
            loading.setVisibility(state.loading ? View.VISIBLE : View.GONE);
            missing.setVisibility(!state.loading && state.details == null ? View.VISIBLE : View.GONE);
            content.setVisibility(state.details == null ? View.GONE : View.VISIBLE);
            if (state.details == null) return;

            Restaurant item = state.details.restaurant;
            name.setText(item.name);
            category.setText(Cuisine.fromKey(item.category).label);
            address.setText(item.address);
            phone.setText(item.phone.isEmpty() ? getText(R.string.no_phone) : item.phone);
            call.setEnabled(!item.phone.isEmpty());
            call.setOnClickListener(v -> dial(item.phone));
            favorite.setEnabled(!state.toggling);
            favorite.setText(item.favorite ? R.string.remove_favorite : R.string.save_favorite);
            post.setEnabled(!state.reviewing);
            post.setText(state.reviewing ? R.string.saving : R.string.send_review);
            renderRelated(dishes, reviews, state.details);

            if (state.notice == DetailViewModel.Notice.REVIEW_SAVED) {
                rating.setRating(0);
                comment.setText("");
                Toast.makeText(requireContext(), R.string.review_saved, Toast.LENGTH_SHORT).show();
                model.clearNotice();
            } else if (state.notice == DetailViewModel.Notice.FAILED) {
                Toast.makeText(requireContext(), R.string.error_save, Toast.LENGTH_SHORT).show();
                model.clearNotice();
            }
        });
    }

    private void renderRelated(LinearLayout dishes, LinearLayout reviews, RestaurantDetails details) {
        dishes.removeAllViews();
        reviews.removeAllViews();
        NumberFormat money = NumberFormat.getIntegerInstance(
                Locale.forLanguageTag("vi-VN"));
        if (details.dishes.isEmpty()) addLine(dishes, getText(R.string.no_dishes));
        for (Dish dish : details.dishes) {
            addLine(dishes, dish.name + "  ·  " + getString(R.string.price, money.format(dish.price)));
        }
        if (details.reviews.isEmpty()) addLine(reviews, getText(R.string.no_reviews));
        for (int i = details.reviews.size() - 1; i >= 0; i--) {
            Review review = details.reviews.get(i);
            String score = getString(R.string.stars, review.rating);
            addLine(reviews, review.comment.isEmpty() ? score : score + "\n" + review.comment);
        }
    }

    private void addLine(LinearLayout parent, CharSequence text) {
        TextView line = new TextView(requireContext());
        line.setTextAppearance(R.style.FoodyBody);
        line.setText(text);
        int vertical = Math.round(6 * getResources().getDisplayMetrics().density);
        line.setPadding(0, vertical, 0, vertical);
        parent.addView(line);
    }

    private void dial(String phone) {
        try {
            startActivity(new Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", phone, null)));
        } catch (ActivityNotFoundException error) {
            Toast.makeText(requireContext(), R.string.dial_error, Toast.LENGTH_SHORT).show();
        }
    }
}
