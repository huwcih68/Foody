package vn.edu.course.foody.ui;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.res.Configuration;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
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
import com.google.android.material.snackbar.Snackbar;
import java.util.*;
import vn.edu.course.foody.BuildConfig;
import vn.edu.course.foody.R;
import vn.edu.course.foody.data.*;

public final class RestaurantMapFragment extends Fragment {
    private RestaurantMapViewModel model;
    private GoogleMap map;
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
        if(state!=null){query=state.getString("query","");category=state.getString("category","");}
        ((EditText)view.findViewById(R.id.mapSearch)).setText(query);
        selectedId = state != null ? state.getLong("selected") : getArguments() == null ? 0 : getArguments().getLong("restaurantId");
        view.findViewById(R.id.mapBack).setOnClickListener(v -> NavHostFragment.findNavController(this).popBackStack());
        ((EditText) view.findViewById(R.id.mapSearch)).addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence t, int start, int count, int after) { }
            public void onTextChanged(CharSequence t, int start, int before, int count) { query = t.toString().trim().toLowerCase(Locale.ROOT); render(); fit(); }
            public void afterTextChanged(android.text.Editable t) { }
        });
        com.google.android.material.chip.ChipGroup chips = view.findViewById(R.id.mapCategories);
        String[] keys = {"", "noodles", "rice", "cafe", "other"};
        int[] labels = {R.string.restaurants, R.string.category_noodles, R.string.category_rice, R.string.category_cafe, R.string.category_other};
        for (int i = 0; i < keys.length; i++) {
            final String key = keys[i];
            com.google.android.material.chip.Chip chip = new com.google.android.material.chip.Chip(requireContext());
            chip.setId(View.generateViewId()); chip.setText(labels[i]); chip.setCheckable(true); chips.addView(chip);
            chip.setChecked(key.equals(category)); chip.setOnCheckedChangeListener((button, checked) -> { if (checked) { category = key; render(); fit(); } });
        }
        fitted = state != null && state.getBoolean("fitted");
        cameraPending = false;
        if (BuildConfig.HAS_MAPS_KEY) {
            SupportMapFragment child = (SupportMapFragment) getChildFragmentManager().findFragmentById(R.id.googleMapContainer);
            if (child == null) { child = SupportMapFragment.newInstance(); getChildFragmentManager().beginTransaction().replace(R.id.googleMapContainer, child).commitNow(); }
            child.getMapAsync(ready -> {
                if (getView() == null) return;
                map = ready;
                boolean dark = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
                map.setMapStyle(new MapStyleOptions(dark ? "[{\"elementType\":\"geometry\",\"stylers\":[{\"color\":\"#37291f\"}]},{\"elementType\":\"labels.text.fill\",\"stylers\":[{\"color\":\"#dde3e8\"}]}]" : "[]"));
                map.getUiSettings().setZoomControlsEnabled(true);
                map.getUiSettings().setMyLocationButtonEnabled(false);
                map.setOnMarkerClickListener(marker -> { if (marker.getTag() instanceof Long) select((Long) marker.getTag()); return true; });
                map.setOnInfoWindowClickListener(marker -> { if (marker.getTag() instanceof Long) openDetail((Long) marker.getTag()); });
                map.setOnMapLoadedCallback(() -> { render(); if (!fitted) fit(); });
                render();
            });
        } else {
            view.findViewById(R.id.googleMapContainer).setVisibility(View.GONE);
            view.findViewById(R.id.mapNotice).setVisibility(View.VISIBLE);
            ((TextView) view.findViewById(R.id.mapNotice)).setText(getString(R.string.map_no_key));
        }
        view.findViewById(R.id.mapMyPosition).setOnClickListener(v -> requestPosition());
        view.findViewById(R.id.mapFit).setOnClickListener(v -> fit());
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
        model.status.observe(getViewLifecycleOwner(), text -> ((TextView) view.findViewById(R.id.mapStatus)).setText(text));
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
        if (map != null) {
            map.clear();
            try { map.setMyLocationEnabled(model.permitted()); } catch (SecurityException ignored) { }
            for (Restaurant r : rows) if (hasPoint(r)) {
                Marker marker = map.addMarker(new MarkerOptions().position(new LatLng(r.latitude, r.longitude)).title(r.name).snippet(r.address).icon(BitmapDescriptorFactory.defaultMarker(r.id == selectedId ? BitmapDescriptorFactory.HUE_ORANGE : BitmapDescriptorFactory.HUE_VIOLET)).zIndex(r.id == selectedId ? 2 : 0));
                if (marker != null) marker.setTag(r.id);
            }
        }
        if (map != null && !fitted) view.post(() -> { if (getView() == view && !fitted) fit(); });
        int known = 0, total = 0;
        if (model.places.getValue() != null) for (RestaurantSummary s : model.places.getValue()) { total++; if (hasPoint(s.restaurant)) known++; }
        ((TextView) view.findViewById(R.id.mapSummary)).setText(getString(R.string.map_summary, known, total, rows.size()));
        ((MaterialButton) view.findViewById(R.id.mapRadius)).setText(model.radiusKm == 0 ? getString(R.string.map_all_radius) : getString(R.string.map_radius) + ": " + model.radiusKm + " km");
        view.findViewById(R.id.mapFit).setEnabled(map != null && known > 0);
        LinearLayout card = view.findViewById(R.id.mapSelectedCard); card.removeAllViews(); card.setVisibility(View.GONE);
        for (Restaurant r : rows) if (r.id == selectedId) {
            card.setVisibility(View.VISIBLE);
            ImageView photo = new ImageView(requireContext()); photo.setAdjustViewBounds(true); photo.setMaxHeight(dp(150));
            int image = RestaurantPresentation.photo(r.id); if (image != 0) photo.setImageResource(image);
            else photo.setImageResource(R.drawable.ic_foody_photo);
            if (!r.coverPhoto.isEmpty()) ContributionPhotos.load(photo, r.coverPhoto, 600);
            photo.setContentDescription(r.name); card.addView(photo, new LinearLayout.LayoutParams(-1, dp(120)));
            TextView title = new TextView(requireContext()); title.setText(r.name); title.setTextSize(20); card.addView(title);
            TextView score = new TextView(requireContext());
            if (model.places.getValue() != null) for (RestaurantSummary summary : model.places.getValue()) if (summary.restaurant.id == r.id) RestaurantPresentation.bindScore(score, summary.ratingAverage, summary.ratingCount);
            card.addView(score);
            TextView address = new TextView(requireContext()); address.setText(r.address); card.addView(address);
            MaterialButton detail = new MaterialButton(requireContext()); detail.setText(R.string.map_open_detail); detail.setOnClickListener(v -> openDetail(r.id)); card.addView(detail);
            MaterialButton directions = new MaterialButton(requireContext()); directions.setText(R.string.map_open_external); directions.setOnClickListener(v -> directions(r)); card.addView(directions);
            FoodyTypography.apply(card);
        }
        LinearLayout list = view.findViewById(R.id.mapPlaces); list.removeAllViews();
        if (rows.isEmpty()) { TextView empty = new TextView(requireContext()); empty.setText(R.string.map_empty); list.addView(empty); }
        for (Restaurant r : rows) {
            MaterialButton row = new MaterialButton(requireContext(), null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
            String extra = !hasPoint(r) ? getString(R.string.map_unknown) : String.format(Locale.getDefault(), "%.5f, %.5f", r.latitude, r.longitude);
            if (hasPoint(r) && fix != null) extra += String.format(Locale.getDefault(), " · %.2f km", GeoMath.distance(fix.getLatitude(), fix.getLongitude(), r.latitude, r.longitude));
            row.setTextSize(16); row.setTypeface(androidx.core.content.res.ResourcesCompat.getFont(requireContext(), R.font.lora_regular)); row.setCornerRadius((int) (14 * getResources().getDisplayMetrics().density));
            row.setText(r.name + "\n" + r.address + "\n" + extra); row.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
            row.setMinHeight((int) (88 * getResources().getDisplayMetrics().density));
            row.setOnClickListener(v -> select(r.id)); list.addView(row, new LinearLayout.LayoutParams(-1, -2));
        }
    }
    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
    private void select(long id) {
        selectedId = id; render();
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
        Snackbar.make(requireView(), R.string.map_denied, Snackbar.LENGTH_LONG).setAction(R.string.map_settings, v -> {
            try { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + requireContext().getPackageName()))); }
            catch (ActivityNotFoundException e) { message(R.string.map_denied); }
        }).show();
    }
    private void message(int id) { if (getView() != null) Snackbar.make(requireView(), id, Snackbar.LENGTH_LONG).show(); }
    private void move(CameraUpdate update) { if (FoodyMotion.enabled(requireContext())) map.animateCamera(update); else map.moveCamera(update); }
    private void fit() {
        if (map == null || getView() == null) return;
        LatLngBounds.Builder bounds = new LatLngBounds.Builder(); int count = 0; LatLng point = null;
        for (Restaurant r : visible()) if (hasPoint(r)) { point = new LatLng(r.latitude, r.longitude); bounds.include(point); count++; }
        if (count == 0) return;
        long selected = getArguments() == null ? 0 : getArguments().getLong("restaurantId");
        if (!fitted && selected != 0) for (Restaurant r : visible()) if (r.id == selected && hasPoint(r)) { move(CameraUpdateFactory.newLatLngZoom(new LatLng(r.latitude, r.longitude), 16)); fitted = true; return; }
        View container = requireView().findViewById(R.id.googleMapContainer);
        if (container.getWidth() <= 0) return;
        move(count == 1 ? CameraUpdateFactory.newLatLngZoom(point, 15) : CameraUpdateFactory.newLatLngBounds(bounds.build(), container.getWidth(), container.getHeight(), (int) (40 * getResources().getDisplayMetrics().density))); fitted = true;
    }
    @Override public void onStop() { if (model != null) model.cancelLocation(); super.onStop(); }
    @Override public void onResume() { super.onResume();
        android.net.ConnectivityManager connectivity = (android.net.ConnectivityManager) requireContext().getSystemService(android.content.Context.CONNECTIVITY_SERVICE);
        if (connectivity != null && connectivity.getActiveNetwork() == null && getView() != null) {
            TextView notice = requireView().findViewById(R.id.mapNotice); notice.setText(R.string.map_offline); notice.setVisibility(View.VISIBLE);
        }
 else if (getView()!=null) {
            TextView notice=requireView().findViewById(R.id.mapNotice);
            notice.setText(R.string.map_no_key);notice.setVisibility(BuildConfig.HAS_MAPS_KEY?View.GONE:View.VISIBLE);
        }
 if (model != null && !model.permitted()) { model.position.setValue(null); model.radiusKm = 0; render(); } }
    @Override public void onSaveInstanceState(@NonNull Bundle out) { out.putString("query",query); out.putString("category",category); out.putBoolean("fitted", fitted); out.putLong("selected", selectedId); super.onSaveInstanceState(out); }
    @Override public void onDestroyView() { model.cancelLocation(); map = null; super.onDestroyView(); }
}
