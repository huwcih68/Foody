package vn.edu.course.foody.ui;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import com.google.android.gms.maps.*;
import com.google.android.gms.maps.model.*;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.snackbar.Snackbar;
import java.util.*;
import vn.edu.course.foody.BuildConfig;
import vn.edu.course.foody.R;
import vn.edu.course.foody.data.*;

public final class RestaurantMapFragment extends Fragment {
    private RestaurantMapViewModel model;
    private GoogleMap map;
    private BitmapDescriptor pin, selectedPin;
    private MapGlassScene scene;
    private BottomSheetBehavior<LiquidGlassLayout> sheet;
    private boolean fitted;
    private long selectedId;
    private String query = "", category = "";
    private boolean cameraPending;
    private final ActivityResultLauncher<String[]> permission = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(), grants -> {
                if (getView() == null) return;
                if (grants.containsValue(Boolean.TRUE)) locate(); else denied();
            });
    public RestaurantMapFragment() { super(R.layout.fragment_restaurant_map); }
    @Override public void onViewCreated(@NonNull View view, Bundle state) {
        model = new ViewModelProvider(this).get(RestaurantMapViewModel.class);
        scene = new MapGlassScene(view);
        LiquidGlassLayout panel = view.findViewById(R.id.mapSheet);
        panel.setMaterial(GlassBackdrop.Material.CARD);
        panel.setCornerRadiusDp(30);
        panel.setClipToOutline(true);
        sheet = BottomSheetBehavior.from(panel);
        androidx.core.view.ViewCompat.setAccessibilityHeading(view.findViewById(R.id.mapSheetTitle), true);
        if (!BuildConfig.HAS_MAPS_KEY) {
            sheet.setDraggable(false);
            view.findViewById(R.id.mapGrip).setVisibility(View.GONE);
            panel.setPadding(0, dp(12), 0, 0);
            sheet.setState(BottomSheetBehavior.STATE_EXPANDED);
        } else {
            View title = view.findViewById(R.id.mapSheetTitle);
            title.setMinimumHeight(dp(48));
            ((TextView) title).setGravity(Gravity.CENTER_VERTICAL);
            title.setOnClickListener(v -> sheet.setState(sheet.getState() == BottomSheetBehavior.STATE_EXPANDED
                    ? BottomSheetBehavior.STATE_COLLAPSED : BottomSheetBehavior.STATE_EXPANDED));
        }
        view.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (v == getView() && (b - t != ob - ot || r - l != or - ol)) updateViewport(v);
        });
        if(state!=null){query=state.getString("query","");category=state.getString("category","");}
        ((EditText)view.findViewById(R.id.mapSearch)).setText(query);
        LiquidSearchBar search = view.findViewById(R.id.mapSearchBar);
        search.updateClearButton();
        selectedId = state != null ? state.getLong("selected") : getArguments() == null ? 0 : getArguments().getLong("restaurantId");
        view.findViewById(R.id.mapBack).setOnClickListener(v -> NavHostFragment.findNavController(this).popBackStack());
        ((EditText) view.findViewById(R.id.mapSearch)).addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence t, int start, int count, int after) { }
            public void onTextChanged(CharSequence t, int start, int before, int count) {
                query = t.toString().trim().toLowerCase(Locale.ROOT);
                search.updateClearButton();
                render();
                fit();
            }
            public void afterTextChanged(android.text.Editable t) { }
        });
        com.google.android.material.chip.ChipGroup chips = view.findViewById(R.id.mapCategories);
        HorizontalScrollView filterScroll = view.findViewById(R.id.filterScroll);
        LiquidFilterIndicator indicator = view.findViewById(R.id.mapFilterIndicator);
        String[] keys = {"", "noodles", "rice", "cafe", "other"};
        int[] labels = {R.string.restaurants, R.string.category_noodles, R.string.category_rice, R.string.category_cafe, R.string.category_other};
        for (int i = 0; i < keys.length; i++) {
            final String key = keys[i];
            com.google.android.material.chip.Chip chip = (com.google.android.material.chip.Chip)
                    android.view.LayoutInflater.from(chips.getContext()).inflate(R.layout.item_map_filter, chips, false);
            chip.setId(View.generateViewId()); chip.setText(labels[i]); chip.setCheckable(true); chips.addView(chip);
            FoodyMotion.press(chip);
            chip.setChecked(key.equals(category)); chip.setOnCheckedChangeListener((button, checked) -> { if (checked) { category = key; render(); fit(); } });
        }
        filterScroll.setOnScrollChangeListener((v, x, y, oldX, oldY) -> indicator.select(chips, filterScroll, false));
        chips.setOnCheckedStateChangeListener((group, ids) -> {
            if (ids.isEmpty()) return;
            View selected = group.findViewById(ids.get(0));
            int x = Math.max(0, selected.getLeft() - (filterScroll.getWidth() - selected.getWidth()) / 2);
            if (FoodyMotion.enabled(group.getContext())) filterScroll.smoothScrollTo(x, 0);
            else filterScroll.scrollTo(x, 0);
            indicator.select(chips, filterScroll, true);
        });
        fitted = state != null && state.getBoolean("fitted");
        cameraPending = false;
        if (BuildConfig.HAS_MAPS_KEY) {
            SupportMapFragment child = (SupportMapFragment) getChildFragmentManager().findFragmentById(R.id.googleMapContainer);
            if (child == null) { child = SupportMapFragment.newInstance(); getChildFragmentManager().beginTransaction().replace(R.id.googleMapContainer, child).commitNow(); }
            child.getMapAsync(ready -> {
                if (getView() != view) return;
                map = ready;
                pin = createPin(false);
                selectedPin = createPin(true);
                scene.connect(ready);
                updateViewport(view);
                boolean dark = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
                map.setMapStyle(new MapStyleOptions(dark ? "[{\"elementType\":\"geometry\",\"stylers\":[{\"color\":\"#37291f\"}]},{\"elementType\":\"labels.text.fill\",\"stylers\":[{\"color\":\"#dde3e8\"}]}]" : "[]"));
                map.getUiSettings().setZoomControlsEnabled(true);
                map.getUiSettings().setMyLocationButtonEnabled(false);
                map.setOnMarkerClickListener(marker -> { if (marker.getTag() instanceof Long) select((Long) marker.getTag()); return true; });
                map.setOnInfoWindowClickListener(marker -> { if (marker.getTag() instanceof Long) openDetail((Long) marker.getTag()); });
                map.setOnMapLoadedCallback(() -> {
                    if (getView() != view) return;
                    scene.loaded();
                    render();
                    if (!fitted) fit();
                });
                render();
            });
        } else {
            view.findViewById(R.id.googleMapContainer).setVisibility(View.GONE);
            view.findViewById(R.id.mapNotice).setVisibility(View.VISIBLE);
            ((TextView) view.findViewById(R.id.mapNotice)).setText(getString(R.string.map_no_key));
        }
        view.findViewById(R.id.mapMyPosition).setOnClickListener(v -> requestPosition());
        view.findViewById(R.id.mapFit).setOnClickListener(v -> {
            sheet.setState(BottomSheetBehavior.STATE_COLLAPSED);
            fit();
        });
        view.findViewById(R.id.mapRadius).setOnClickListener(v -> {
            if (model.position.getValue() == null) { requestPosition(); return; }
            new FoodyDialogBuilder(requireContext()).setTitle(R.string.map_radius)
                    .setItems(new String[]{getString(R.string.map_all_radius), "1 km", "3 km", "5 km", "10 km"}, (d, i) -> {
                        model.radiusKm = new double[]{0, 1, 3, 5, 10}[i]; render(); fit();
                    }).show();
        });
        model.places.observe(getViewLifecycleOwner(), rows -> render());
        model.position.observe(getViewLifecycleOwner(), fix -> {
            render();
            if (fix != null && map != null && cameraPending) {
                cameraPending = false; move(CameraUpdateFactory.newLatLngZoom(new LatLng(fix.getLatitude(), fix.getLongitude()), 15));
            }
        });
        model.status.observe(getViewLifecycleOwner(), text -> {
            TextView status = view.findViewById(R.id.mapStatus);
            status.setText(text);
            status.setVisibility(android.text.TextUtils.isEmpty(text) ? View.GONE : View.VISIBLE);
        });
    }

    private void updateViewport(View root) {
        if (root.getHeight() == 0) return;
        boolean selected = root.findViewById(R.id.mapSelectedCard).getVisibility() == View.VISIBLE;
        int peek = selected ? Math.min(dp(358), Math.round(root.getHeight() * .45f))
                : Math.min(dp(194), root.getHeight() / 3);
        sheet.setPeekHeight(peek, root.isLaidOut() && FoodyMotion.enabled(root.getContext()));
        if (map != null) {
            // Size the camera viewport to the unobstructed map and reserve the attribution strip.
            map.setPadding(dp(8), Math.min(dp(132), root.getHeight() / 3), dp(8), peek + dp(4));
        }
    }

    // Two descriptors per map, shared by every marker and retained across search/filter changes.
    private BitmapDescriptor createPin(boolean selected) {
        int size = dp(selected ? 44 : 36);
        Bitmap image = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(image);
        canvas.scale(size / 36f, size / 36f);
        Path pin = new Path();
        pin.moveTo(18, 34);
        pin.cubicTo(15, 31, 5, 23, 5, 15);
        pin.cubicTo(5, -2, 31, -2, 31, 15);
        pin.cubicTo(31, 23, 21, 31, 18, 34);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(requireContext().getColor(selected ? R.color.foody_accent : R.color.foody_ink));
        canvas.drawPath(pin, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.8f);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setColor(requireContext().getColor(R.color.foody_surface));
        canvas.drawPath(pin, paint);
        paint.setStyle(Paint.Style.FILL);
        canvas.drawCircle(18, 15, selected ? 6 : 4, paint);
        return BitmapDescriptorFactory.fromBitmap(image);
    }
    private boolean hasPoint(Restaurant r) { return r.latitude != null && r.longitude != null && GeoMath.valid(r.latitude, r.longitude); }
    private List<Restaurant> visible() {
        List<Restaurant> rows = new ArrayList<>(); Location fix = model.position.getValue();
        if (model.places.getValue() != null) for (RestaurantSummary s : model.places.getValue()) {
            Restaurant r = s.restaurant;
            if (!category.isEmpty() && !category.equals(r.category)) continue;
            if (!query.isEmpty() && !(r.name + " " + r.address).toLowerCase(Locale.ROOT).contains(query)) continue;
            if (model.radiusKm == 0 || fix == null || hasPoint(r) && GeoMath.distance(fix.getLatitude(), fix.getLongitude(), r.latitude, r.longitude) <= model.radiusKm) rows.add(r);
        }
        if (fix != null) rows.sort(Comparator.comparingDouble(r -> hasPoint(r) ? GeoMath.distance(fix.getLatitude(), fix.getLongitude(), r.latitude, r.longitude) : Double.MAX_VALUE));
        return rows;
    }
    @android.annotation.SuppressLint("MissingPermission")
    private void render() {
        View view = getView(); if (view == null) return;
        List<Restaurant> rows = visible(); Location fix = model.position.getValue();
        LiquidSearchBar search = view.findViewById(R.id.mapSearchBar);
        List<RestaurantSummary> suggestions = new ArrayList<>(3);
        if (!query.isEmpty() && model.places.getValue() != null) {
            for (int i = 0; i < Math.min(3, rows.size()); i++) {
                for (RestaurantSummary summary : model.places.getValue()) {
                    if (summary.restaurant.id == rows.get(i).id) { suggestions.add(summary); break; }
                }
            }
        }
        search.setMatches(suggestions, (place, image) -> { search.dismiss(); select(place.id); });
        if (map != null) {
            scene.invalidate();
            map.clear();
            try { map.setMyLocationEnabled(model.permitted()); } catch (SecurityException ignored) { }
            for (Restaurant r : rows) if (hasPoint(r)) {
                Marker marker = map.addMarker(new MarkerOptions().position(new LatLng(r.latitude, r.longitude))
                        .title(r.name).snippet(r.address).icon(r.id == selectedId ? selectedPin : pin)
                        .zIndex(r.id == selectedId ? 2 : 0));
                if (marker != null) marker.setTag(r.id);
            }
        }
        if (map != null && !fitted) view.post(() -> { if (getView() == view && !fitted) fit(); });
        int known = 0, total = 0;
        if (model.places.getValue() != null) for (RestaurantSummary s : model.places.getValue()) { total++; if (hasPoint(s.restaurant)) known++; }
        ((TextView) view.findViewById(R.id.mapSummary)).setText(getString(R.string.map_summary, known, total, rows.size()));
        ((MaterialButton) view.findViewById(R.id.mapRadius)).setText(model.radiusKm == 0 ? getString(R.string.map_all_radius) : getString(R.string.map_radius) + ": " + model.radiusKm + " km");
        View fitButton = view.findViewById(R.id.mapFit);
        fitButton.setEnabled(map != null && known > 0);
        fitButton.setAlpha(fitButton.isEnabled() ? 1 : .48f);
        LinearLayout card = view.findViewById(R.id.mapSelectedCard);
        card.setVisibility(View.GONE);
        for (Restaurant r : rows) if (r.id == selectedId) {
            card.setVisibility(View.VISIBLE);
            if (card.getChildCount() == 0) getLayoutInflater().inflate(R.layout.item_map_selection, card, true);
            ImageView photo = card.findViewById(R.id.mapPlacePhoto);
            photo.setClipToOutline(true);
            int image = RestaurantPresentation.photo(r.id);
            if (!r.coverPhoto.isEmpty()) ContributionPhotos.load(photo, r.coverPhoto, 450);
            else if (image != 0) RestaurantPhotos.load(photo, image);
            else { photo.setTag(null); photo.setImageDrawable(null); }
            photo.setVisibility(image == 0 && r.coverPhoto.isEmpty() ? View.GONE : View.VISIBLE);
            ((TextView) card.findViewById(R.id.mapPlaceName)).setText(r.name);
            TextView score = card.findViewById(R.id.mapPlaceScore);
            if (model.places.getValue() != null) for (RestaurantSummary summary : model.places.getValue()) if (summary.restaurant.id == r.id) RestaurantPresentation.bindScore(score, summary.ratingAverage, summary.ratingCount);
            ((TextView) card.findViewById(R.id.mapPlaceAddress)).setText(r.address);
            LiquidGlassButton detail = card.findViewById(R.id.mapPlaceDetail);
            detail.setPrimary(true);
            detail.setOnClickListener(v -> openDetail(r.id));
            card.findViewById(R.id.mapPlaceDirections).setOnClickListener(v -> directions(r));
        }
        updateViewport(view);
        renderRows(view.findViewById(R.id.mapPlaces), rows, fix);
    }

    // Keep attached rows when the query or camera selection changes. Building a MaterialButton
    // hierarchy for each result on every keystroke would compete with the keyboard animation.
    private void renderRows(LinearLayout list, List<Restaurant> rows, Location fix) {
        if (rows.isEmpty()) {
            if (list.getChildCount() == 1 && !(list.getChildAt(0) instanceof MaterialButton)) return;
            list.removeAllViews();
            TextView empty = new TextView(requireContext());
            empty.setTextAppearance(R.style.FoodyBody);
            empty.setText(R.string.map_empty);
            list.addView(empty);
            return;
        }
        if (list.getChildCount() > 0 && !(list.getChildAt(0) instanceof MaterialButton)) list.removeAllViews();
        if (list.getChildCount() > rows.size()) list.removeViews(rows.size(), list.getChildCount() - rows.size());
        for (int i = 0; i < rows.size(); i++) {
            Restaurant r = rows.get(i);
            MaterialButton row = (MaterialButton) list.getChildAt(i);
            if (row == null) {
                row = new MaterialButton(requireContext(), null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
                row.setTextSize(15);
                row.setTypeface(androidx.core.content.res.ResourcesCompat.getFont(requireContext(), R.font.be_vietnam_pro_regular));
                row.setTextColor(requireContext().getColor(R.color.foody_ink));
                row.setStrokeWidth(0);
                row.setCornerRadius(dp(14));
                row.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
                row.setPaddingRelative(dp(6), dp(12), dp(6), dp(12));
                row.setMinHeight(dp(88));
                row.setOnClickListener(v -> select((Long) v.getTag()));
                FoodyMotion.press(row);
                list.addView(row, new LinearLayout.LayoutParams(-1, -2));
            }
            row.setTag(r.id);
            String extra = !hasPoint(r) ? getString(R.string.map_unknown) : String.format(Locale.getDefault(), "%.5f, %.5f", r.latitude, r.longitude);
            if (hasPoint(r) && fix != null) extra += String.format(Locale.getDefault(), " · %.2f km", GeoMath.distance(fix.getLatitude(), fix.getLongitude(), r.latitude, r.longitude));
            String text = r.name + "\n" + r.address + "\n" + extra;
            if (TextUtils.equals(text, row.getText())) continue;
            SpannableStringBuilder styled = new SpannableStringBuilder(text);
            styled.setSpan(new StyleSpan(android.graphics.Typeface.BOLD), 0, r.name.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            styled.setSpan(new RelativeSizeSpan(.86f), text.length() - extra.length(), text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            styled.setSpan(new ForegroundColorSpan(requireContext().getColor(R.color.foody_muted)),
                    r.name.length() + 1, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            row.setText(styled);
        }
    }
    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
    private void select(long id) {
        selectedId = id; render();
        View card = requireView().findViewById(R.id.mapSelectedCard);
        requireView().findViewById(R.id.mapResults).scrollTo(0, 0);
        sheet.setState(map == null ? BottomSheetBehavior.STATE_EXPANDED : BottomSheetBehavior.STATE_COLLAPSED);
        FoodyMotion.enter(card, 8, 0);
        for (Restaurant r : visible()) if (r.id == id && hasPoint(r) && map != null)
            move(CameraUpdateFactory.newLatLngZoom(new LatLng(r.latitude, r.longitude), 16));
    }
    private void directions(Restaurant r) {
        String destination = hasPoint(r) ? r.latitude + "," + r.longitude : r.name + ", " + r.address + ", Việt Nam";
        Uri uri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=" + Uri.encode(destination));
        try { startActivity(new Intent(Intent.ACTION_VIEW, uri)); } catch (ActivityNotFoundException e) { message(R.string.contribution_no_maps); }
    }
    private void openDetail(long id) { Bundle args = new Bundle(); args.putLong("restaurantId", id); NavHostFragment.findNavController(this).navigate(R.id.detailFragment, args); }
    private void requestPosition() {
        if (model.permitted()) { locate(); return; }
        if (shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_COARSE_LOCATION) || shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION)) {
            new FoodyDialogBuilder(requireContext()).setMessage(R.string.map_rationale).setNegativeButton(R.string.close, null).setPositiveButton(R.string.map_position, (d, i) -> launchPermission()).show();
        } else launchPermission();
    }
    private void launchPermission() { permission.launch(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}); }
    private void locate() { cameraPending = true; model.locate(); }
    private void denied() {
        if (getView() == null) return;
        GlassNotice.make(requireView(), R.string.map_denied, Snackbar.LENGTH_LONG).setAction(R.string.map_settings, v -> {
            try { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + requireContext().getPackageName()))); }
            catch (ActivityNotFoundException e) { message(R.string.map_denied); }
        }).show();
    }
    private void message(int id) { if (getView() != null) GlassNotice.make(requireView(), id, Snackbar.LENGTH_LONG).show(); }
    private void move(CameraUpdate update) { if (FoodyMotion.enabled(requireContext())) map.animateCamera(update); else map.moveCamera(update); }
    private void fit() {
        if (map == null || getView() == null) return;
        LatLngBounds.Builder bounds = new LatLngBounds.Builder(); int count = 0; LatLng point = null;
        for (Restaurant r : visible()) if (hasPoint(r)) { point = new LatLng(r.latitude, r.longitude); bounds.include(point); count++; }
        if (count == 0) return;
        long selected = getArguments() == null ? 0 : getArguments().getLong("restaurantId");
        if (!fitted && selected != 0) for (Restaurant r : visible()) if (r.id == selected && hasPoint(r)) { move(CameraUpdateFactory.newLatLngZoom(new LatLng(r.latitude, r.longitude), 16)); fitted = true; return; }
        View container = requireView().findViewById(R.id.googleMapContainer);
        if (container.getWidth() <= 0 || container.getHeight() <= 0) return;
        int padding = Math.min(dp(40), Math.min(container.getWidth(), container.getHeight()) / 12);
        move(count == 1 ? CameraUpdateFactory.newLatLngZoom(point, 15)
                : CameraUpdateFactory.newLatLngBounds(bounds.build(), container.getWidth(), container.getHeight(), padding));
        fitted = true;
    }
    @Override public void onPause() { if (scene != null) scene.pause(); super.onPause(); }
    @Override public void onStop() { if (model != null) model.cancelLocation(); super.onStop(); }
    @Override public void onResume() {
        super.onResume();
        if (scene != null) scene.resume();
        android.net.ConnectivityManager connectivity = (android.net.ConnectivityManager) requireContext().getSystemService(android.content.Context.CONNECTIVITY_SERVICE);
        if (connectivity != null && connectivity.getActiveNetwork() == null && getView() != null) {
            TextView notice = requireView().findViewById(R.id.mapNotice); notice.setText(R.string.map_offline); notice.setVisibility(View.VISIBLE);
        } else if (getView() != null) {
            TextView notice = requireView().findViewById(R.id.mapNotice);
            notice.setText(R.string.map_no_key);
            notice.setVisibility(BuildConfig.HAS_MAPS_KEY ? View.GONE : View.VISIBLE);
        }
        if (model != null && !model.permitted()) {
            model.position.setValue(null);
            model.radiusKm = 0;
            render();
        }
    }
    @Override public void onSaveInstanceState(@NonNull Bundle out) { out.putString("query",query); out.putString("category",category); out.putBoolean("fitted", fitted); out.putLong("selected", selectedId); super.onSaveInstanceState(out); }
    @Override public void onDestroyView() {
        model.cancelLocation();
        if (map != null) {
            map.setOnMarkerClickListener(null);
            map.setOnInfoWindowClickListener(null);
        }
        scene.close();
        scene = null;
        sheet = null;
        pin = selectedPin = null;
        map = null;
        super.onDestroyView();
    }
}
