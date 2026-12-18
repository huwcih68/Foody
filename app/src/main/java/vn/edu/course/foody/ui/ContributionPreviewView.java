package vn.edu.course.foody.ui;

import android.content.Context;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.util.AttributeSet;
import android.widget.*;
import androidx.annotation.Nullable;
import com.google.android.material.chip.*;
import java.text.NumberFormat;
import java.util.*;
import java.util.function.Consumer;
import vn.edu.course.foody.R;
import vn.edu.course.foody.data.*;

/** Shared by the confirmation step and the actual published restaurant detail. */
public final class ContributionPreviewView extends LinearLayout {
    private Consumer<String> photoAction;
    public ContributionPreviewView(Context c) { this(c, null); }
    public ContributionPreviewView(Context c, @Nullable AttributeSet attrs) { super(c, attrs); setOrientation(VERTICAL); }
    public void setPhotoAction(Consumer<String> action) { photoAction = action; }
    public static String hours(Context c, RestaurantSubmission d) {
        return d.allDay ? c.getString(R.string.contribution_all_day) : c.getString(d.closingMinutes < d.openingMinutes
                ? R.string.contribution_overnight : R.string.contribution_hours, time(d.openingMinutes), time(d.closingMinutes));
    }
    public static String time(int minutes) { return String.format(Locale.ROOT, "%02d:%02d", minutes / 60, minutes % 60); }
    public void bind(RestaurantSubmission d, boolean header) {
        removeAllViews(); Context c = getContext();
        if (header) {
            ImageView cover = image(d.cover(), 0, 1000); addView(cover, new LayoutParams(-1, dp(210)));
            paragraph(d.name, R.style.FoodyHeading);
            paragraph(c.getString(Cuisine.fromKey(d.category).label) + (d.cuisine.isEmpty() ? "" : " · " + d.cuisine), R.style.FoodyLabel);
            paragraph(d.fullAddress(), R.style.FoodyBody);
        }
        if (!d.photos.isEmpty()) {
            HorizontalScrollView scroll = new HorizontalScrollView(c); scroll.setHorizontalScrollBarEnabled(false);
            LinearLayout row = new LinearLayout(c);
            for (int i = 0; i < d.photos.size(); i++) { ImageView thumbnail = image(d.photos.get(i), i, 400); LayoutParams lp = new LayoutParams(dp(96), dp(96)); lp.setMarginEnd(dp(8)); row.addView(thumbnail, lp); }
            scroll.addView(row); LayoutParams lp = new LayoutParams(-1, -2); lp.topMargin = dp(16); addView(scroll, lp);
        }
        field(R.string.contribution_description, d.description);
        field(R.string.contribution_cuisine, d.cuisine);
        field(R.string.contribution_dishes, d.signatureDishes);
        if (!d.minPrice.isEmpty() && d.validPrices()) {
            NumberFormat n = NumberFormat.getIntegerInstance(getResources().getConfiguration().getLocales().get(0));
            field(R.string.form_price_range, n.format(Long.parseLong(d.minPrice)) + " – " + n.format(Long.parseLong(d.maxPrice)) + " VND");
        }
        if (header) field(R.string.opening_hours, hours(c, d));
        String[] days = getResources().getStringArray(R.array.contribution_weekdays); StringBuilder schedule = new StringBuilder();
        for (int i = 0; i < 7; i++) if ((d.days & (1 << i)) != 0) { if (schedule.length() > 0) schedule.append(" · "); schedule.append(days[i]); }
        field(R.string.contribution_days, schedule.toString());
        field(R.string.contribution_holidays, d.holidays);
        field(R.string.phone_optional, d.phone);
        if (!d.website.trim().isEmpty()) {
            paragraph(c.getString(R.string.contribution_website), R.style.FoodyLabel);
            TextView link = paragraph(d.normalizedWebsite(), R.style.FoodyBody);
            if (d.validWebsite()) linkWebsite(link, d.normalizedWebsite());
        }
        if (d.facilities != 0) {
            paragraph(c.getString(R.string.contribution_facilities), R.style.FoodyCardTitle);
            ChipGroup chips = new ChipGroup(c); chips.setChipSpacingHorizontal(dp(8)); chips.setChipSpacingVertical(dp(8));
            String[] names = getResources().getStringArray(R.array.contribution_amenities);
            for (int i = 0; i < names.length; i++) if ((d.facilities & (1 << i)) != 0) {
                LiquidGlassLayout pill = new LiquidGlassLayout(c);
                TextView label = new TextView(c);
                label.setTextAppearance(R.style.FoodyLabel);
                label.setText(names[i]);
                label.setPaddingRelative(dp(16), dp(8), dp(16), dp(8));
                pill.addView(label, new FrameLayout.LayoutParams(-2, -2));
                chips.addView(pill);
            }
            addView(chips);
        }
        paragraph(c.getString(R.string.contribution_local_note), R.style.FoodyMeta);
    }
    private ImageView image(String uri, int index, int size) {
        ImageView image = new ImageView(getContext()); image.setBackgroundResource(R.drawable.foody_photo_background); image.setClipToOutline(true);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP); image.setContentDescription(getContext().getString(R.string.photo_number, index + 1));
        image.setOnClickListener(v -> { if (photoAction != null) photoAction.accept(uri); });
        FoodyMotion.press(image);
        ContributionPhotos.load(image, uri, size); return image;
    }
    private void field(int label, String value) {
        if (value.trim().isEmpty()) return;
        paragraph(getContext().getString(label), R.style.FoodyLabel);
        paragraph(value, R.style.FoodyBody);
    }
    private void linkWebsite(TextView body, String value) {
        body.setTextColor(getContext().getColor(R.color.foody_primary));
        body.setPaintFlags(body.getPaintFlags() | android.graphics.Paint.UNDERLINE_TEXT_FLAG);
        body.setMinHeight(dp(48));
        body.setGravity(android.view.Gravity.CENTER_VERTICAL);
        body.setOnClickListener(v -> {
            try {
                getContext().startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(value).normalizeScheme())
                        .addCategory(Intent.CATEGORY_BROWSABLE));
            } catch (ActivityNotFoundException | SecurityException error) {
                GlassNotice.make(v, R.string.form_website_unavailable,
                        com.google.android.material.snackbar.Snackbar.LENGTH_LONG).show();
            }
        });
    }
    private TextView paragraph(String value, int style) {
        TextView text = new TextView(getContext()); text.setTextAppearance(style); text.setText(value);
        LayoutParams lp = new LayoutParams(-1, -2); lp.topMargin = dp(12); addView(text, lp); return text;
    }
    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
}
