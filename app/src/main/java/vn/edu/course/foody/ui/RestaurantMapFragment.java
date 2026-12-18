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
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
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
import static vn.edu.course.foody.ui.MapDirections.hasPoint;

public final class RestaurantMapFragment extends Fragment {
    private RestaurantMapViewModel model;
    private GoogleMap map;
    private BitmapDescriptor pin, selectedPin;
    private MapGlassScene scene;
    private BottomSheetBehavior<LiquidGlassLayout> sheet;
    private BottomSheetBehavior.BottomSheetCallback sheetMotion;
    private SpringAnimation sheetSpring;
    private final Map<Long, String> searchIndex = new HashMap<>();
    private final Map<Long, Marker> markers = new HashMap<>();
    private long activePin;
    private boolean fitted, tilesLoaded, tilesDelayed;
    private final Runnable tileTimeout = () -> {
        if (getView() == null || tilesLoaded) return;
        tilesDelayed = true;
        refreshNotice();
        sheet.setState(BottomSheetBehavior.STATE_EXPANDED);
    };
    private long selectedId;
    private String query = "", category = "";
    private boolean cameraPending, radiusPending;
    private final ActivityResultLauncher<String[]> permission = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(), grants -> {
                if (getView() == null) return;
                if (grants.containsValue(Boolean.TRUE)) locate(); else denied();
            });
    public RestaurantMapFragment() { super(R.layout.fragment_restaurant_map); }
    @Override public void onViewCreated(@NonNull View view, Bundle state) {
        model = new ViewModelProvider(this).get(RestaurantMapViewModel.class);
        if (BuildConfig.HAS_MAPS_KEY) scene = new MapGlassScene(view);
        LiquidGlassLayout panel = view.findViewById(R.id.mapSheet);
        panel.setMaterial(GlassBackdrop.Material.CARD);
        panel.setCornerRadiusDp(30);
        panel.setClipToOutline(true);
        sheet = BottomSheetBehavior.from(panel);
        setupSheetMotion(panel, state == null && !model.saved.contains("selected"));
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
        String typed = model.saved.contains("query") ? model.saved.get("query") : "";
        category = model.saved.contains("category") ? model.saved.get("category") : "";
        query = RestaurantSubmission.normalized(typed);
        ((EditText) view.findViewById(R.id.mapSearch)).setText(typed);
        LiquidSearchBar search = view.findViewById(R.id.mapSearchBar);
        search.updateClearButton();
        selectedId = model.saved.contains("selected") ? model.saved.<Long>get("selected")
                : getArguments() == null ? 0 : getArguments().getLong("restaurantId");
        model.saved.set("selected", selectedId);
        view.findViewById(R.id.mapBack).setOnClickListener(v -> {
            if (isMapCurrent()) NavHostFragment.findNavController(this).popBackStack();
        });
        ((EditText) view.findViewById(R.id.mapSearch)).addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence t, int start, int count, int after) { }
            public void onTextChanged(CharSequence t, int start, int before, int count) {
                model.saved.set("query", t.toString());
                query = RestaurantSubmission.normalized(t.toString());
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
            chip.setChecked(key.equals(category));
            chip.setOnCheckedChangeListener((button, checked) -> {
                if (!checked) return;
                category = key;
                model.saved.set("category", key);
                render();
                fit();
            });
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
        fitted = Boolean.TRUE.equals(model.saved.get("fitted"));
        cameraPending = false;
        if (BuildConfig.HAS_MAPS_KEY) {
            tilesLoaded = tilesDelayed = false;
            SupportMapFragment child = (SupportMapFragment) getChildFragmentManager().findFragmentById(R.id.googleMapContainer);
            if (child == null) {
                // Start with a country overview, without inferring a location for any venue.
                GoogleMapOptions options = new GoogleMapOptions().camera(
                        CameraPosition.fromLatLngZoom(new LatLng(16, 106), 5));
                child = SupportMapFragment.newInstance(options);
                getChildFragmentManager().beginTransaction().replace(R.id.googleMapContainer, child).commitNow();
            }
            child.getMapAsync(ready -> {
                if (getView() != view) return;
                map = ready;
                pin = createPin(false);
                selectedPin = createPin(true);
                scene.connect(ready);
                updateViewport(view);
                boolean dark = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
                map.setMapStyle(new MapStyleOptions(dark ? "[{\"elementType\":\"geometry\",\"stylers\":[{\"color\":\"#37291f\"}]},{\"elementType\":\"labels.text.fill\",\"stylers\":[{\"color\":\"#dde3e8\"}]}]" : "[]"));
                map.getUiSettings().setZoomControlsEnabled(false);
                map.getUiSettings().setMyLocationButtonEnabled(false);
                map.setOnMarkerClickListener(marker -> { if (marker.getTag() instanceof Long) select((Long) marker.getTag()); return true; });
                map.setOnInfoWindowClickListener(marker -> { if (marker.getTag() instanceof Long) openDetail((Long) marker.getTag()); });
                map.setOnMapLoadedCallback(() -> {
                    if (getView() != view) return;
                    view.removeCallbacks(tileTimeout);
                    tilesLoaded = true;
                    tilesDelayed = false;
                    refreshNotice();
                    scene.loaded();
                    if (!fitted) fit();
                });
                render();
            });
        } else {
            view.findViewById(R.id.googleMapContainer).setVisibility(View.GONE);
            view.findViewById(R.id.mapNotice).setVisibility(View.VISIBLE);
            ((TextView) view.findViewById(R.id.mapNotice)).setText(getString(R.string.map_no_key));
        }
        view.findViewById(R.id.mapZoomIn).setOnClickListener(v -> {
            if (map != null) move(CameraUpdateFactory.zoomIn());
        });
        view.findViewById(R.id.mapZoomOut).setOnClickListener(v -> {
            if (map != null) move(CameraUpdateFactory.zoomOut());
        });
        view.findViewById(R.id.mapLocate).setOnClickListener(v -> requestPosition(false));
        view.findViewById(R.id.mapMyPosition).setOnClickListener(v -> requestPosition(false));
        view.findViewById(R.id.mapFit).setOnClickListener(v -> {
            sheet.setState(BottomSheetBehavior.STATE_COLLAPSED);
            fit();
        });
        view.findViewById(R.id.mapRadius).setOnClickListener(v -> {
            if (model.position.getValue() == null) requestPosition(true);
            else showRadius();
        });
        model.places.observe(getViewLifecycleOwner(), rows -> {
            searchIndex.clear();
            if (rows != null) for (RestaurantSummary summary : rows) {
                Restaurant r = summary.restaurant;
                searchIndex.put(r.id, RestaurantSubmission.normalized(r.name + " " + r.address));
            }
            render();
        });
        model.position.observe(getViewLifecycleOwner(), fix -> {
            render();
            if (fix != null && radiusPending && isMapCurrent()) {
                radiusPending = false;
                showRadius();
            } else if (fix != null && map != null && cameraPending) {
                cameraPending = false;
                sheet.setState(BottomSheetBehavior.STATE_COLLAPSED);
                move(CameraUpdateFactory.newLatLngZoom(new LatLng(fix.getLatitude(), fix.getLongitude()), 15));
            }
        });
        model.status.observe(getViewLifecycleOwner(), text -> {
            TextView status = view.findViewById(R.id.mapStatus);
            status.setText(text);
            status.setVisibility(android.text.TextUtils.isEmpty(text) ? View.GONE : View.VISIBLE);
        });
    }

    private void setupSheetMotion(LiquidGlassLayout panel, boolean entering) {
        sheetSpring = new SpringAnimation(panel, SpringAnimation.TRANSLATION_Y)
                .setSpring(new SpringForce(0).setDampingRatio(.86f).setStiffness(385f));
        if (entering && FoodyMotion.enabled(panel.getContext())) {
            panel.setTranslationY(dp(24));
            sheetSpring.start();
        }
        sheetMotion = new BottomSheetBehavior.BottomSheetCallback() {
            private boolean moving;
            @Override public void onStateChanged(@NonNull View v, int state) {
                if (state == BottomSheetBehavior.STATE_DRAGGING || state == BottomSheetBehavior.STATE_SETTLING) {
                    moving = true;
                    sheetSpring.cancel();
                    v.setTranslationY(0);
                    return;
                }
                // Material owns dragging and nested scrolling. Add only the last few dp of settling.
                if (moving && FoodyMotion.enabled(v.getContext())) {
                    float velocity = state == BottomSheetBehavior.STATE_EXPANDED ? -dp(155) : dp(155);
                    sheetSpring.setStartVelocity(velocity).start();
                }
                moving = false;
                if (getView() != null) updateActions(getView(), v.getTop());
            }

            @Override public void onSlide(@NonNull View v, float offset) {
                if (getView() != null) updateActions(getView(), v.getTop());
            }
        };
        sheet.addBottomSheetCallback(sheetMotion);
    }

    private void updateActions(View root, int sheetTop) {
        boolean room = map != null && sheetTop >= dp(320);
        root.findViewById(R.id.mapFloatingActions).setVisibility(room ? View.VISIBLE : View.GONE);
        root.findViewById(R.id.mapMyPosition).setVisibility(room ? View.GONE : View.VISIBLE);
    }

    private void updateViewport(View root) {
        if (root.getHeight() == 0) return;
        boolean selected = root.findViewById(R.id.mapSelectedCard).getVisibility() == View.VISIBLE;
        int peek = selected ? Math.min(dp(358), Math.round(root.getHeight() * .45f))
                : Math.min(dp(194), root.getHeight() / 3);
        sheet.setPeekHeight(peek, root.isLaidOut() && FoodyMotion.enabled(root.getContext()));
        updateActions(root, sheet.getState() == BottomSheetBehavior.STATE_EXPANDED
                ? root.findViewById(R.id.mapSheet).getTop() : root.getHeight() - peek);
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
    private List<Restaurant> visible() {
        List<Restaurant> rows = new ArrayList<>(); Location fix = model.position.getValue();
        if (model.places.getValue() != null) for (RestaurantSummary s : model.places.getValue()) {
            Restaurant r = s.restaurant;
            if (!category.isEmpty() && !category.equals(r.category)) continue;
            if (!query.isEmpty() && !searchIndex.getOrDefault(r.id, "").contains(query)) continue;
            if (model.radiusKm == 0 || fix == null || hasPoint(r) && GeoMath.distance(fix.getLatitude(), fix.getLongitude(), r.latitude, r.longitude) <= model.radiusKm) rows.add(r);
        }
        if (fix != null) rows.sort(Comparator.comparingDouble(r -> hasPoint(r) ? GeoMath.distance(fix.getLatitude(), fix.getLongitude(), r.latitude, r.longitude) : Double.MAX_VALUE));
        return rows;
    }
    // Keep marker identity through search, favorite updates and bottom sheet changes.
    @android.annotation.SuppressLint("MissingPermission")
    private void updateMarkers(List<Restaurant> rows) {
        boolean changed = false;
        try {
            if (map.isMyLocationEnabled() != model.permitted()) map.setMyLocationEnabled(model.permitted());
        } catch (SecurityException revoked) {
            map.setMyLocationEnabled(false);
        }
        Set<Long> hidden = new HashSet<>(markers.keySet());
        for (Restaurant r : rows) {
            if (!hasPoint(r)) continue;
            hidden.remove(r.id);
            Marker marker = markers.get(r.id);
            LatLng point = new LatLng(r.latitude, r.longitude);
            boolean selected = r.id == selectedId;
            if (marker == null) {
                marker = map.addMarker(new MarkerOptions().position(point)
                        .title(r.name).snippet(r.address).icon(selected ? selectedPin : pin)
                        .zIndex(selected ? 2 : 0));
                if (marker != null) {
                    marker.setTag(r.id);
                    markers.put(r.id, marker);
                    changed = true;
                }
            } else {
                if (!marker.getPosition().equals(point)) { marker.setPosition(point); changed = true; }
                if (!r.name.equals(marker.getTitle())) marker.setTitle(r.name);
                if (!r.address.equals(marker.getSnippet())) marker.setSnippet(r.address);
                if (selected != (activePin == r.id)) {
                    marker.setIcon(selected ? selectedPin : pin);
                    marker.setZIndex(selected ? 2 : 0);
                    changed = true;
                }
            }
        }
        for (long id : hidden) {
            Marker marker = markers.remove(id);
            if (marker != null) marker.remove();
        }
        activePin = selectedId;
        if (changed || !hidden.isEmpty()) scene.invalidate();
    }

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
        if (map != null) updateMarkers(rows);
        if (map != null && !fitted) view.post(() -> { if (getView() == view && !fitted) fit(); });
        int known = 0, total = 0;
        if (model.places.getValue() != null) for (RestaurantSummary s : model.places.getValue()) { total++; if (hasPoint(s.restaurant)) known++; }
        ((TextView) view.findViewById(R.id.mapSummary)).setText(getString(R.string.map_summary, known, total, rows.size()));
        LiquidGlassButton radius = view.findViewById(R.id.mapRadius);
        radius.setVisibility(known > 0 ? View.VISIBLE : View.GONE);
        radius.setText(model.radiusKm == 0 ? getString(R.string.map_all_radius)
                : getString(R.string.map_radius_selected, (int) model.radiusKm));
        View fitButton = view.findViewById(R.id.mapFit);
        fitButton.setVisibility(map != null && !markers.isEmpty() ? View.VISIBLE : View.GONE);
        LinearLayout card = view.findViewById(R.id.mapSelectedCard);
        boolean matched = false;
        for (Restaurant r : rows) if (r.id == selectedId) {
            matched = true;
            card.setVisibility(View.VISIBLE);
            if (card.getChildCount() == 0) getLayoutInflater().inflate(R.layout.item_map_selection, card, true);
            ImageView photo = card.findViewById(R.id.mapPlacePhoto);
            photo.setClipToOutline(true);
            if (!Long.valueOf(r.id).equals(photo.getTag(R.id.restaurantPhotoId))) {
                photo.setTag(R.id.restaurantPhotoId, r.id);
                int image = RestaurantPresentation.photo(r.id);
                if (!r.coverPhoto.isEmpty()) ContributionPhotos.load(photo, r.coverPhoto, 450);
                else if (image != 0) RestaurantPhotos.load(photo, image);
                else { photo.setTag(null); photo.setImageDrawable(null); }
                photo.setVisibility(image == 0 && r.coverPhoto.isEmpty() ? View.GONE : View.VISIBLE);
            }
            ((TextView) card.findViewById(R.id.mapPlaceName)).setText(r.name);
            TextView score = card.findViewById(R.id.mapPlaceScore);
            if (model.places.getValue() != null) for (RestaurantSummary summary : model.places.getValue()) if (summary.restaurant.id == r.id) RestaurantPresentation.bindScore(score, summary.ratingAverage, summary.ratingCount);
            TextView address = card.findViewById(R.id.mapPlaceAddress);
            address.setText(r.address);
            card.findViewById(R.id.mapAddressNote).setVisibility(hasPoint(r) ? View.GONE : View.VISIBLE);
            LiquidGlassButton detail = card.findViewById(R.id.mapPlaceDetail);
            detail.setOnClickListener(v -> {
                if (isMapCurrent()) RestaurantPhotoReveal.open(this, photo, r.id, R.id.detailFragment);
            });
            LiquidGlassButton directions = card.findViewById(R.id.mapPlaceDirections);
            directions.setPrimary(true);
            directions.setEnabled(MapDirections.url(r) != null);
            directions.setOnClickListener(v -> {
                if (!MapDirections.open(requireContext(), r)) message(R.string.contribution_no_maps);
            });
            break;
        }
        if (!matched) card.setVisibility(View.GONE);
        updateViewport(view);
        renderRows(view.findViewById(R.id.mapPlaces), rows, fix);
    }

    // Keep attached rows when the query or camera selection changes. Building a MaterialButton
    // hierarchy for each result on every keystroke would compete with the keyboard animation.
    private void renderRows(LinearLayout list, List<Restaurant> rows, Location fix) {
        if (rows.isEmpty()) {
            int text = model.radiusKm > 0 ? R.string.map_empty : R.string.map_no_matches;
            if (list.getChildCount() == 1 && !(list.getChildAt(0) instanceof MaterialButton)) {
                ((TextView) list.getChildAt(0)).setText(text);
                return;
            }
            list.removeAllViews();
            TextView empty = new TextView(requireContext());
            empty.setTextAppearance(R.style.FoodyBody);
            empty.setText(text);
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
        selectedId = id;
        model.saved.set("selected", id);
        render();
        View card = requireView().findViewById(R.id.mapSelectedCard);
        requireView().findViewById(R.id.mapResults).scrollTo(0, 0);
        sheet.setState(map == null ? BottomSheetBehavior.STATE_EXPANDED : BottomSheetBehavior.STATE_COLLAPSED);
        FoodyMotion.enter(card, 8, 0);
        for (Restaurant r : visible()) if (r.id == id && hasPoint(r) && map != null)
            move(CameraUpdateFactory.newLatLngZoom(new LatLng(r.latitude, r.longitude), 16));
    }
    private boolean isMapCurrent() {
        if (!isResumed() || getView() == null || getParentFragmentManager().isStateSaved()) return false;
        NavController nav = NavHostFragment.findNavController(this);
        return nav.getCurrentDestination() != null && nav.getCurrentDestination().getId() == R.id.restaurantMapFragment;
    }
    private void openDetail(long id) {
        if (!isMapCurrent()) return;
        Bundle args = new Bundle();
        args.putLong("restaurantId", id);
        NavHostFragment.findNavController(this).navigate(R.id.detailFragment, args);
    }
    private void showRadius() {
        new FoodyDialogBuilder(requireContext()).setTitle(R.string.map_radius)
                .setItems(new String[]{getString(R.string.map_all_radius), "1 km", "3 km", "5 km", "10 km"}, (d, i) -> {
                    if (!isMapCurrent()) return;
                    model.radiusKm = new double[]{0, 1, 3, 5, 10}[i];
                    render();
                    fit();
                }).show();
    }
    private void requestPosition(boolean forRadius) {
        radiusPending = forRadius;
        if (model.permitted()) { locate(); return; }
        if (shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_COARSE_LOCATION) || shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION)) {
            new FoodyDialogBuilder(requireContext()).setMessage(R.string.map_rationale).setNegativeButton(R.string.close, null).setPositiveButton(R.string.map_position, (d, i) -> launchPermission()).show();
        } else launchPermission();
    }
    private void launchPermission() { permission.launch(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}); }
    private void locate() { cameraPending = !radiusPending; model.locate(); }
    private void denied() {
        radiusPending = false;
        if (getView() == null) return;
        GlassNotice.make(requireView(), R.string.map_denied, Snackbar.LENGTH_LONG).setAction(R.string.map_settings, v -> {
            try { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + requireContext().getPackageName()))); }
            catch (ActivityNotFoundException | SecurityException e) { message(R.string.map_denied); }
        }).show();
    }
    private void message(int id) { if (getView() != null) GlassNotice.make(requireView(), id, Snackbar.LENGTH_LONG).show(); }
    private void move(CameraUpdate update) { if (FoodyMotion.enabled(requireContext())) map.animateCamera(update); else map.moveCamera(update); }
    private void fit() {
        if (map == null || getView() == null) return;
        LatLngBounds.Builder bounds = new LatLngBounds.Builder(); int count = 0; LatLng point = null;
        for (Restaurant r : visible()) if (hasPoint(r)) { point = new LatLng(r.latitude, r.longitude); bounds.include(point); count++; }
        if (count == 0) return;
        if (!fitted && selectedId != 0) for (Restaurant r : visible()) if (r.id == selectedId && hasPoint(r)) {
            move(CameraUpdateFactory.newLatLngZoom(new LatLng(r.latitude, r.longitude), 16));
            fitted = true;
            model.saved.set("fitted", true);
            return;
        }
        View container = requireView().findViewById(R.id.googleMapContainer);
        if (container.getWidth() <= 0 || container.getHeight() <= 0) return;
        int padding = Math.min(dp(40), Math.min(container.getWidth(), container.getHeight()) / 12);
        move(count == 1 ? CameraUpdateFactory.newLatLngZoom(point, 15)
                : CameraUpdateFactory.newLatLngBounds(bounds.build(), container.getWidth(), container.getHeight(), padding));
        fitted = true;
        model.saved.set("fitted", true);
    }
    @Override public void onPause() {
        requireView().removeCallbacks(tileTimeout);
        if (scene != null) scene.pause();
        super.onPause();
    }
    @Override public void onStop() { if (model != null) model.cancelLocation(); super.onStop(); }
    @Override public void onResume() {
        super.onResume();
        if (scene != null) scene.resume();
        if (BuildConfig.HAS_MAPS_KEY && !tilesLoaded && !tilesDelayed) {
            requireView().postDelayed(tileTimeout, 12000);
        }
        refreshNotice();
        if (model != null && !model.permitted()) {
            model.radiusKm = 0;
            if (model.position.getValue() != null) {
                model.status.setValue("");
                model.position.setValue(null);
            }
        }
    }
    private void refreshNotice() {
        if (getView() == null) return;
        TextView notice = requireView().findViewById(R.id.mapNotice);
        android.net.ConnectivityManager connectivity = requireContext().getSystemService(android.net.ConnectivityManager.class);
        boolean offline = connectivity != null && connectivity.getActiveNetwork() == null;
        notice.setText(offline ? R.string.map_offline
                : tilesDelayed ? R.string.map_tiles_unavailable : R.string.map_no_key);
        notice.setVisibility(offline || tilesDelayed || !BuildConfig.HAS_MAPS_KEY ? View.VISIBLE : View.GONE);
    }
    @Override public void onDestroyView() {
        requireView().removeCallbacks(tileTimeout);
        sheet.removeBottomSheetCallback(sheetMotion);
        sheetMotion = null;
        sheetSpring.cancel();
        sheetSpring = null;
        model.cancelLocation();
        if (map != null) {
            map.setOnMarkerClickListener(null);
            map.setOnInfoWindowClickListener(null);
            for (Marker marker : markers.values()) marker.remove();
        }
        if (scene != null) scene.close();
        markers.clear();
        searchIndex.clear();
        scene = null;
        sheet = null;
        pin = selectedPin = null;
        map = null;
        super.onDestroyView();
    }
}
