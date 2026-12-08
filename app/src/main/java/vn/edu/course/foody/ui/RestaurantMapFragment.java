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
    private androidx.appcompat.app.AlertDialog coordinatesDialog;
    private boolean cameraPending;
    private final ActivityResultLauncher<String[]> permission = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(), grants -> {
                if (getView() == null) return;
                if (grants.containsValue(Boolean.TRUE)) locate(); else denied();
            });
    public RestaurantMapFragment() { super(R.layout.fragment_restaurant_map); }
    @Override public void onViewCreated(@NonNull View view, Bundle state) {
        model = new ViewModelProvider(this).get(RestaurantMapViewModel.class);
        fitted = state != null && state.getBoolean("fitted");
        cameraPending = false;
        if (BuildConfig.HAS_MAPS_KEY) {
            SupportMapFragment child = (SupportMapFragment) getChildFragmentManager().findFragmentById(R.id.googleMapContainer);
            if (child == null) { child = SupportMapFragment.newInstance(); getChildFragmentManager().beginTransaction().replace(R.id.googleMapContainer, child).commitNow(); }
            child.getMapAsync(ready -> {
                if (getView() == null) return;
                map = ready;
                boolean dark = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
                map.setMapStyle(new MapStyleOptions(dark ? "[{\"elementType\":\"geometry\",\"stylers\":[{\"color\":\"#24201e\"}]},{\"elementType\":\"labels.text.fill\",\"stylers\":[{\"color\":\"#e6d8ce\"}]}]" : "[]"));
                map.getUiSettings().setZoomControlsEnabled(true);
                map.getUiSettings().setMyLocationButtonEnabled(false);
                map.setOnInfoWindowClickListener(marker -> { if (marker.getTag() instanceof Long) openDetail((Long) marker.getTag()); });
                map.setOnMapLoadedCallback(() -> { render(); if (!fitted) fit(); });
                render();
            });
        } else {
            view.findViewById(R.id.googleMapContainer).setVisibility(View.GONE);
            ((TextView) view.findViewById(R.id.mapNotice)).setText(getString(R.string.map_no_key) + "\n" + getString(R.string.map_demo));
        }
        view.findViewById(R.id.mapMyPosition).setOnClickListener(v -> requestPosition());
        view.findViewById(R.id.mapFit).setOnClickListener(v -> fit());
        view.findViewById(R.id.mapLookup).setOnClickListener(v -> {
            List<Restaurant> missing = new ArrayList<>();
            if (model.places.getValue() != null) for (RestaurantSummary s : model.places.getValue()) if (!hasPoint(s.restaurant)) missing.add(s.restaurant);
            model.lookup(missing);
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
        model.status.observe(getViewLifecycleOwner(), text -> ((TextView) view.findViewById(R.id.mapStatus)).setText(text));
        model.busy.observe(getViewLifecycleOwner(), busy -> view.findViewById(R.id.mapLookup).setEnabled(!busy));
    }
    private boolean hasPoint(Restaurant r) { return r.latitude != null && r.longitude != null && GeoMath.valid(r.latitude, r.longitude); }
    private List<Restaurant> visible() {
        List<Restaurant> rows = new ArrayList<>(); Location fix = model.position.getValue();
        if (model.places.getValue() != null) for (RestaurantSummary s : model.places.getValue()) {
            Restaurant r = s.restaurant;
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
                Marker marker = map.addMarker(new MarkerOptions().position(new LatLng(r.latitude, r.longitude)).title(r.name).snippet(r.address));
                if (marker != null) marker.setTag(r.id);
            }
        }
        if (map != null && !fitted) view.post(() -> { if (getView() == view && !fitted) fit(); });
        int known = 0, total = 0;
        if (model.places.getValue() != null) for (RestaurantSummary s : model.places.getValue()) { total++; if (hasPoint(s.restaurant)) known++; }
        ((TextView) view.findViewById(R.id.mapSummary)).setText(getString(R.string.map_summary, known, total, rows.size()));
        ((MaterialButton) view.findViewById(R.id.mapRadius)).setText(model.radiusKm == 0 ? getString(R.string.map_all_radius) : getString(R.string.map_radius) + ": " + model.radiusKm + " km");
        view.findViewById(R.id.mapFit).setEnabled(map != null && known > 0);
        LinearLayout list = view.findViewById(R.id.mapPlaces); list.removeAllViews();
        if (rows.isEmpty()) { TextView empty = new TextView(requireContext()); empty.setText(R.string.map_empty); list.addView(empty); }
        for (Restaurant r : rows) {
            MaterialButton row = new MaterialButton(requireContext(), null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
            String extra = !hasPoint(r) ? getString(R.string.map_unknown) : String.format(Locale.getDefault(), "%.5f, %.5f", r.latitude, r.longitude);
            if (hasPoint(r) && fix != null) extra += String.format(Locale.getDefault(), " · %.2f km", GeoMath.distance(fix.getLatitude(), fix.getLongitude(), r.latitude, r.longitude));
            row.setTextSize(16); row.setTypeface(android.graphics.Typeface.SERIF); row.setCornerRadius((int) (14 * getResources().getDisplayMetrics().density));
            row.setText(r.name + "\n" + r.address + "\n" + extra); row.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
            row.setMinHeight((int) (88 * getResources().getDisplayMetrics().density));
            row.setOnClickListener(v -> actions(r)); list.addView(row, new LinearLayout.LayoutParams(-1, -2));
        }
    }
    private void actions(Restaurant r) {
        new FoodyDialogBuilder(requireContext()).setTitle(r.name).setItems(new String[]{getString(R.string.map_open_detail), getString(R.string.map_open_external), getString(R.string.map_edit), getString(R.string.map_lookup_one)}, (d, i) -> {
            if (i == 0) openDetail(r.id);
            else if (i == 1) {
                String geo = hasPoint(r) ? "geo:" + r.latitude + "," + r.longitude + "?q=" + r.latitude + "," + r.longitude + "(" + Uri.encode(r.name) + ")" : "geo:0,0?q=" + Uri.encode(r.address + ", Việt Nam");
                try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(geo))); } catch (ActivityNotFoundException e) { message(R.string.contribution_no_maps); }
            } else if (i == 2) edit(r); else model.lookup(Collections.singletonList(r));
        }).show();
    }
    private void edit(Restaurant r) {
        LinearLayout box = new LinearLayout(requireContext()); box.setOrientation(LinearLayout.VERTICAL); int pad = (int) (20 * getResources().getDisplayMetrics().density); box.setPadding(pad, pad, pad, pad);
        TextView hint = new TextView(requireContext()); hint.setText(R.string.map_coordinate_hint); box.addView(hint);
        EditText lat = coordinate(box, R.string.map_latitude, r.latitude), lng = coordinate(box, R.string.map_longitude, r.longitude);
        androidx.appcompat.app.AlertDialog dialog = new FoodyDialogBuilder(requireContext()).setTitle(R.string.map_coordinates).setView(box).setNegativeButton(R.string.close, null).setPositiveButton(R.string.map_save, null).create();
        coordinatesDialog = dialog;
        dialog.setOnShowListener(v -> dialog.getButton(-1).setOnClickListener(button -> {
            try {
                double a = Double.parseDouble(lat.getText().toString()), o = Double.parseDouble(lng.getText().toString());
                if (!GeoMath.valid(a, o)) throw new NumberFormatException();
                dialog.getButton(-1).setEnabled(false);
                model.repository.updateCoordinates(r.id, a, o, ok -> {
                    if (dialog.isShowing()) { dialog.getButton(-1).setEnabled(true); if (ok) dialog.dismiss(); }
                    if (!ok && getView() != null) message(R.string.error_save);
                });
            } catch (NumberFormatException error) { lat.setError(getString(R.string.map_coordinate_error)); lat.requestFocus(); }
        })); dialog.show();
    }
    private EditText coordinate(LinearLayout box, int label, Double value) {
        TextView title = new TextView(requireContext()); title.setText(label); box.addView(title);
        EditText field = new EditText(requireContext()); field.setId(View.generateViewId()); title.setLabelFor(field.getId());
        field.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL | android.text.InputType.TYPE_NUMBER_FLAG_SIGNED);
        if (value != null) field.setText(Double.toString(value)); field.setMinHeight((int) (48 * getResources().getDisplayMetrics().density)); box.addView(field); return field;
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
    @Override public void onResume() { super.onResume(); if (model != null && !model.permitted()) { model.position.setValue(null); model.radiusKm = 0; render(); } }
    @Override public void onSaveInstanceState(@NonNull Bundle out) { out.putBoolean("fitted", fitted); super.onSaveInstanceState(out); }
    @Override public void onDestroyView() { if (coordinatesDialog != null) { coordinatesDialog.dismiss(); coordinatesDialog=null; } model.cancelLocation(); map = null; super.onDestroyView(); }
}
