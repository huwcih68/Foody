package vn.edu.course.foody.ui;

import android.content.*;
import android.graphics.Rect;
import android.graphics.drawable.Animatable;
import android.net.Uri;
import android.os.Bundle;
import android.text.*;
import android.view.*;
import android.widget.*;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.*;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.core.view.*;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.*;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.*;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.*;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.*;
import com.google.android.material.timepicker.*;
import java.util.*;
import java.util.function.Consumer;
import com.google.android.material.snackbar.Snackbar;
import vn.edu.course.foody.R;
import vn.edu.course.foody.data.RestaurantSubmission;

public final class RestaurantFormFragment extends Fragment {
    private RestaurantContributionViewModel model;
    private ContributionPhotoAdapter photoAdapter;
    private int shownStep = -1;
    private long savedId;
    private boolean successAnimated;
    private androidx.appcompat.app.AlertDialog duplicateDialog;
    private androidx.appcompat.app.AlertDialog exitDialog;
    private final ActivityResultLauncher<PickVisualMediaRequest> pickMany = registerForActivityResult(
            new ActivityResultContracts.PickMultipleVisualMedia(RestaurantSubmission.PHOTO_LIMIT), uris -> model.importPhotos(uris, -1));
    private final ActivityResultLauncher<PickVisualMediaRequest> pickOne = registerForActivityResult(
            new ActivityResultContracts.PickVisualMedia(), uri -> { int at = model.consumeReplace(); if (uri != null) model.importPhotos(Collections.singletonList(uri), at); });
    private final ActivityResultLauncher<Uri> takePicture = registerForActivityResult(new ActivityResultContracts.TakePicture() {
        @NonNull @Override public Intent createIntent(@NonNull Context context, @NonNull Uri input) {
            Intent intent = super.createIntent(context, input).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            intent.setClipData(ClipData.newRawUri("Foody camera", input));
            return intent;
        }
    }, success -> model.cameraResult(success));

    public RestaurantFormFragment() { super(R.layout.fragment_restaurant_form); }
    @Override public void onCreate(Bundle state) { super.onCreate(state); model = new ViewModelProvider(this).get(RestaurantContributionViewModel.class); }
    @Override public void onViewCreated(@NonNull View root, Bundle state) {
        FormViewport.install(root);
        shownStep = -1; successAnimated = false;
        ViewCompat.setAccessibilityHeading(root.findViewById(R.id.formStepTitle), true);
        root.<LiquidGlassButton>findViewById(R.id.saveRestaurant).setPrimary(true);
        RestaurantSubmission d = model.draft;
        bind(root, R.id.restaurantName, d.name, s -> d.name = s);
        bind(root, R.id.restaurantDescription, d.description, s -> d.description = s);
        bind(root, R.id.restaurantSignature, d.signatureDishes, s -> d.signatureDishes = s);
        bind(root, R.id.restaurantAddress, d.address, s -> d.address = s);
        bind(root, R.id.restaurantWard, d.ward, s -> d.ward = s);
        bind(root, R.id.restaurantMinPrice, d.minPrice, s -> d.minPrice = s);
        bind(root, R.id.restaurantMaxPrice, d.maxPrice, s -> d.maxPrice = s);
        bind(root, R.id.restaurantPhone, d.phone, s -> d.phone = s);
        bind(root, R.id.restaurantWebsite, d.website, s -> d.website = s);
        bind(root, R.id.restaurantHolidays, d.holidays, s -> d.holidays = s);
        bind(root, R.id.restaurantCuisine, d.cuisine, s -> d.cuisine = s);
        bind(root, R.id.restaurantCity, d.city, s -> d.city = s);
        MaterialAutoCompleteTextView category = root.findViewById(R.id.categorySpinner);
        Cuisine[] categories = Cuisine.values(); String[] names = new String[categories.length];
        for (int i = 0; i < names.length; i++) { names[i] = getString(categories[i].label); if (categories[i].key.equals(d.category)) category.setText(names[i], false); }
        configureDropdown(category, names);
        category.setOnItemClickListener((parent, view, position, id) -> {
            d.category = categories[position].key;
            root.<TextInputLayout>findViewById(R.id.restaurantCategoryLayout).setError(null);
            model.changed();
        });
        configureDropdown(root.findViewById(R.id.restaurantCuisine),
                getResources().getStringArray(R.array.contribution_cuisines));
        createChips(root.findViewById(R.id.restaurantDays), getResources().getStringArray(R.array.contribution_weekdays), true);
        createChips(root.findViewById(R.id.restaurantFacilities), getResources().getStringArray(R.array.contribution_amenities), false);
        com.google.android.material.materialswitch.MaterialSwitch allDay = root.findViewById(R.id.restaurantAllDay);
        allDay.setChecked(d.allDay); allDay.setOnCheckedChangeListener((button, checked) -> { d.allDay = checked; model.refresh(); });
        root.findViewById(R.id.restaurantOpenTime).setOnClickListener(v -> chooseTime(true));
        root.findViewById(R.id.restaurantCloseTime).setOnClickListener(v -> chooseTime(false));
        Fragment restored = getParentFragmentManager().findFragmentByTag("contributionTime");
        if (restored instanceof MaterialTimePicker) bindTime((MaterialTimePicker) restored, restored.requireArguments().getBoolean("opening", true));
        root.findViewById(R.id.restaurantOpenMap).setOnClickListener(v -> {
            if (d.address.trim().isEmpty()) {
                showErrors(root, Collections.singletonMap("address", R.string.required));
                return;
            }
            hideKeyboard(root);
            if (!MapDirections.search(requireContext(), d.fullAddress())) {
                GlassNotice.make(root, R.string.contribution_no_maps, Snackbar.LENGTH_SHORT).show();
            }
        });
        photoAdapter = new ContributionPhotoAdapter(new ContributionPhotoAdapter.Actions() {
            public void remove(int index) { model.removePhoto(index); }
            public void cover(int index) { model.coverPhoto(index); }
            public void replace(int index) { chooseImages(index); }
            public void preview(String uri) { showPhoto(uri); }
        });
        RecyclerView gallery = root.findViewById(R.id.restaurantPhotoGrid);
        gallery.setLayoutManager(new GridLayoutManager(requireContext(), Math.max(2, Math.min(4, (getResources().getConfiguration().screenWidthDp - 40) / 128)))); gallery.setAdapter(photoAdapter);
        new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(ItemTouchHelper.UP | ItemTouchHelper.DOWN | ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT, 0) {
            public boolean onMove(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder a, @NonNull RecyclerView.ViewHolder b) {
                int from = a.getBindingAdapterPosition(), to = b.getBindingAdapterPosition();
                if (model.busy() || from < 0 || to < 0) return false;
                photoAdapter.move(from, to); model.movePhoto(from, to); return true;
            }
            public void onSwiped(@NonNull RecyclerView.ViewHolder h, int direction) { }
            public boolean isLongPressDragEnabled() { return !model.busy(); }
            public void onSelectedChanged(RecyclerView.ViewHolder h, int action) { photoAdapter.dragging = action == ItemTouchHelper.ACTION_STATE_DRAG; super.onSelectedChanged(h, action); }
            public void clearView(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder h) { super.clearView(rv, h); photoAdapter.dragging = false; photoAdapter.setPhotos(d.photos, d.cover()); }
        }).attachToRecyclerView(gallery);
        root.findViewById(R.id.pickRestaurantPhotos).setOnClickListener(v -> chooseImages(-1));
        root.findViewById(R.id.captureRestaurantPhoto).setOnClickListener(v -> model.requestCamera());
        model.cameraLaunch().observe(getViewLifecycleOwner(), uri -> {
            if (uri == null) return; model.consumeCameraLaunch();
            try { takePicture.launch(uri); } catch (ActivityNotFoundException | SecurityException e) { model.cameraResult(false); GlassNotice.make(requireView(), R.string.contribution_camera_error, Snackbar.LENGTH_LONG).show(); }
        });
        root.findViewById(R.id.saveContributionDraft).setOnClickListener(v -> model.saveDraft());
        root.findViewById(R.id.previousContributionStep).setOnClickListener(v -> leave());
        root.findViewById(R.id.back).setOnClickListener(v -> leave());
        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(), new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() { leave(); }
        });
        root.findViewById(R.id.saveRestaurant).setOnClickListener(v -> {
            if (savedId > 0) { openDetail(savedId); return; }
            if (model.busy()) return;
            clearErrors(root);
            if (d.step < 4) {
                Map<String, Integer> errors = model.validate(d.step);
                if (!errors.isEmpty()) { showErrors(root, errors); return; }
                hideKeyboard(root); model.setStep(d.step + 1);
            } else {
                for (int i = 0; i < 4; i++) {
                    Map<String, Integer> errors = model.validate(i);
                    if (!errors.isEmpty()) { model.setStep(i); showErrors(root, errors); return; }
                }
                hideKeyboard(root); model.publish();
            }
        });
        ((ContributionPreviewView) root.findViewById(R.id.restaurantPreview)).setPhotoAction(this::showPhoto);
        model.state().observe(getViewLifecycleOwner(), s -> render(root, s));
    }
    private void configureDropdown(MaterialAutoCompleteTextView field, String[] choices) {
        field.setDropDownBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
        field.setAdapter(new ArrayAdapter<>(requireContext(), R.layout.foody_dropdown_item,
                android.R.id.text1, choices));
    }
    private void chooseImages(int replacement) {
        if (model.busy()) return;
        int available = replacement >= 0 ? 1 : RestaurantSubmission.PHOTO_LIMIT - model.draft.photos.size();
        if (available <= 0) return;
        hideKeyboard(requireView());
        PickVisualMediaRequest.Builder request = new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE);
        try {
            if (available == 1) {
                model.prepareReplace(replacement);
                pickOne.launch(request.build());
            } else pickMany.launch(request.setMaxItems(available).build());
        } catch (ActivityNotFoundException | SecurityException error) {
            model.consumeReplace();
            GlassNotice.make(requireView(), R.string.form_picker_missing, Snackbar.LENGTH_LONG).show();
        }
    }
    private void bind(View root, int id, String value, Consumer<String> setter) {
        EditText edit = root.findViewById(id); edit.setText(value);
        edit.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            public void onTextChanged(CharSequence s, int start, int before, int count) { if (!model.busy()) { setter.accept(s.toString()); model.changed(); } }
            public void afterTextChanged(Editable e) {
                for (ViewParent parent = edit.getParent(); parent instanceof View; parent = parent.getParent()) {
                    if (parent instanceof TextInputLayout) {
                        ((TextInputLayout) parent).setError(null);
                        break;
                    }
                }
                if (id == R.id.restaurantMaxPrice && model.draft.validPrices()) {
                    root.<TextInputLayout>findViewById(R.id.restaurantMinPriceLayout).setError(null);
                }
            }
        });
    }
    private void createChips(ChipGroup group, String[] labels, boolean days) {
        for (int i = 0; i < labels.length; i++) {
            final int bit = 1 << i;
            LiquidGlassButton chip = new LiquidGlassButton(requireContext());
            chip.setText(labels[i]);
            chip.setTextAppearance(R.style.FoodyLabel);
            chip.setAllCaps(false);
            chip.setCheckable(true);
            chip.setPaddingRelative(dp(16), dp(8), dp(16), dp(8));
            chip.setChecked(((days ? model.draft.days : model.draft.facilities) & bit) != 0);
            chip.setPrimary(chip.isChecked());
            chip.addOnCheckedChangeListener((button, checked) -> {
                chip.setPrimary(checked);
                if (days) model.draft.days = checked ? model.draft.days | bit : model.draft.days & ~bit;
                else model.draft.facilities = checked ? model.draft.facilities | bit : model.draft.facilities & ~bit;
                model.changed();
                FoodyMotion.confirm(chip);
            });
            group.addView(chip, new ViewGroup.MarginLayoutParams(-2, -2));
        }
    }
    private void render(View root, RestaurantContributionViewModel.State state) {
        RestaurantSubmission d = model.draft;
        boolean success = state.stage == RestaurantContributionViewModel.Stage.SAVED;
        savedId = success ? state.restaurantId : 0;
        int[] pages = {R.id.formStep0, R.id.formStep1, R.id.formStep2, R.id.formStep3, R.id.formStep4};
        for (int i = 0; i < pages.length; i++) root.findViewById(pages[i]).setVisibility(!success && d.step == i ? View.VISIBLE : View.GONE);
        if (shownStep != d.step && !success) {
            View page = root.findViewById(pages[d.step]); page.animate().cancel();
            if (shownStep >= 0 && FoodyMotion.enabled(requireContext())) {
                page.setAlpha(0); page.setTranslationX(dp(d.step > shownStep ? 20 : -20));
                page.animate().alpha(1).translationX(0).setDuration(FoodyMotion.COMPONENT).setInterpolator(new android.view.animation.PathInterpolator(.2f, 0, 0, 1)).start();
            } else {
                page.setAlpha(1);
                page.setTranslationX(0);
            }
            shownStep = d.step; ((ScrollView) root.findViewById(R.id.formScroll)).scrollTo(0, 0);
            if (d.step == 4) ((ContributionPreviewView) root.findViewById(R.id.restaurantPreview)).bind(d, true);
        }
        ((TextView) root.findViewById(R.id.formStepTitle)).setText(getString(R.string.contribution_steps, d.step + 1,
                getResources().getStringArray(R.array.contribution_step_names)[d.step]));
        ((LinearProgressIndicator) root.findViewById(R.id.formStepProgress)).setProgressCompat(d.step + 1, FoodyMotion.enabled(requireContext()));
        root.findViewById(R.id.formStepProgress).setVisibility(success ? View.GONE : View.VISIBLE);
        root.findViewById(R.id.formStepTitle).setVisibility(success ? View.GONE : View.VISIBLE);
        root.findViewById(R.id.contributionSuccess).setVisibility(success ? View.VISIBLE : View.GONE);
        root.findViewById(R.id.saveContributionDraft).setVisibility(success ? View.GONE : View.VISIBLE);
        photoAdapter.setPhotos(d.photos, d.cover());
        ((TextView) root.findViewById(R.id.restaurantPhotoCount)).setText(getString(R.string.contribution_photo_count, d.photos.size(), RestaurantSubmission.PHOTO_LIMIT));
        ((MaterialButton) root.findViewById(R.id.restaurantOpenTime)).setText(getString(
                R.string.foody_labeled_time, getString(R.string.contribution_open), ContributionPreviewView.time(d.openingMinutes)));
        ((MaterialButton) root.findViewById(R.id.restaurantCloseTime)).setText(getString(
                R.string.foody_labeled_time, getString(R.string.contribution_close), ContributionPreviewView.time(d.closingMinutes)));
        enableTree(root.findViewById(R.id.formPages), !model.busy());
        root.findViewById(R.id.restaurantOpenTime).setEnabled(!model.busy() && !d.allDay);
        root.findViewById(R.id.restaurantCloseTime).setEnabled(!model.busy() && !d.allDay);
        root.findViewById(R.id.pickRestaurantPhotos).setEnabled(!model.busy() && d.photos.size() < RestaurantSubmission.PHOTO_LIMIT);
        root.findViewById(R.id.captureRestaurantPhoto).setEnabled(!model.busy() && d.photos.size() < RestaurantSubmission.PHOTO_LIMIT);
        root.findViewById(R.id.previousContributionStep).setVisibility(success ? View.GONE : View.VISIBLE);
        root.<MaterialButton>findViewById(R.id.previousContributionStep).setText(
                d.step == 0 ? R.string.form_cancel : R.string.contribution_previous);
        root.findViewById(R.id.previousContributionStep).setEnabled(!model.busy());
        root.findViewById(R.id.saveContributionDraft).setEnabled(!model.busy());
        MaterialButton next = root.findViewById(R.id.saveRestaurant); next.setEnabled(!model.busy());
        next.setText(success ? R.string.contribution_view_place : state.stage == RestaurantContributionViewModel.Stage.SAVING
                ? R.string.contribution_saving : d.step == 4 ? R.string.contribution_publish : R.string.contribution_next);
        LinearProgressIndicator progress = root.findViewById(R.id.contributionWorkProgress);
        progress.setVisibility(model.busy() ? View.VISIBLE : View.GONE);
        if (model.busy()) {
            boolean saving = state.stage == RestaurantContributionViewModel.Stage.SAVING;
            progress.setIndeterminate(saving);
            if (!saving && state.total > 0) {
                progress.setMax(state.total);
                progress.setProgressCompat(state.done, FoodyMotion.enabled(requireContext()));
                root.findViewById(R.id.restaurantPhotoError).setVisibility(View.GONE);
            }
        }
        TextView status = root.findViewById(R.id.contributionStatus); status.setVisibility(model.busy() ? View.VISIBLE : View.GONE);
        if (model.busy()) status.setText(state.stage == RestaurantContributionViewModel.Stage.IMPORTING
                ? getString(R.string.contribution_photo_progress, state.done, state.total) : getString(R.string.contribution_saving));
        if (state.message != 0) {
            if (d.step == 2 && (state.message == R.string.contribution_photo_error || state.message == R.string.contribution_limit_error)) {
                TextView error = root.findViewById(R.id.restaurantPhotoError); error.setText(state.message); error.setVisibility(View.VISIBLE);
            } else GlassNotice.make(requireView(), state.message, Snackbar.LENGTH_LONG).show();
            model.acknowledge();
        }
        if (state.stage == RestaurantContributionViewModel.Stage.DUPLICATE && duplicateDialog == null) {
            final long duplicateId = state.restaurantId;
            duplicateDialog = new FoodyDialogBuilder(requireContext()).setTitle(R.string.contribution_duplicate_title)
                    .setMessage(R.string.contribution_duplicate_body).setPositiveButton(R.string.contribution_view_place, (dialog, which) -> openDetail(duplicateId))
                    .setNegativeButton(R.string.contribution_edit_draft, null).create();
            duplicateDialog.setOnDismissListener(dialog -> { duplicateDialog = null; model.acknowledge(); }); duplicateDialog.show();
        }
        if (success && !successAnimated) {
            successAnimated = true; ImageView check = root.findViewById(R.id.contributionCheck);
            if (FoodyMotion.enabled(requireContext())) {
                if (check.getDrawable() instanceof Animatable) ((Animatable) check.getDrawable()).start();
                root.findViewById(R.id.contributionConfetti).post(() -> {
                    if (getView() == root) { CelebrationView confetti = root.findViewById(R.id.contributionConfetti); confetti.burst(confetti.getWidth() / 2f, confetti.getHeight() / 2f, true); }
                });
            } else check.setImageResource(R.drawable.ic_foody_check);
        }
    }
    private void clearErrors(View root) {
        for (int id : new int[]{R.id.restaurantNameLayout, R.id.restaurantCategoryLayout, R.id.restaurantAddressLayout,
                R.id.restaurantMinPriceLayout, R.id.restaurantPhoneLayout, R.id.restaurantWebsiteLayout}) ((TextInputLayout) root.findViewById(id)).setError(null);
        root.findViewById(R.id.restaurantPhotoError).setVisibility(View.GONE); root.findViewById(R.id.restaurantHoursError).setVisibility(View.GONE);
    }
    private void showErrors(View root, Map<String, Integer> errors) {
        View first = null;
        for (Map.Entry<String, Integer> error : errors.entrySet()) {
            int id;
            switch (error.getKey()) {
                case "name": id = R.id.restaurantNameLayout; break;
                case "category": id = R.id.restaurantCategoryLayout; break;
                case "address": id = R.id.restaurantAddressLayout; break;
                case "phone": id = R.id.restaurantPhoneLayout; break;
                case "website": id = R.id.restaurantWebsiteLayout; break;
                case "price": id = R.id.restaurantMinPriceLayout; break;
                case "hours": id = R.id.restaurantHoursError; break;
                default: id = R.id.restaurantPhotoError;
            }
            View field = root.findViewById(id);
            if (field instanceof TextInputLayout) ((TextInputLayout) field).setError(getString(error.getValue()));
            else { ((TextView) field).setText(error.getValue()); field.setVisibility(View.VISIBLE); }
            if (first == null) first = field;
        }
        final View target = first;
        if (target != null) target.post(() -> {
            if (getView() != root) return;
            ScrollView scroll = root.findViewById(R.id.formScroll); Rect rect = new Rect(); target.getDrawingRect(rect); scroll.offsetDescendantRectToMyCoords(target, rect);
            scroll.smoothScrollTo(0, Math.max(0, rect.top - dp(16)));
            if (target instanceof TextInputLayout && ((TextInputLayout) target).getEditText() != null) ((TextInputLayout) target).getEditText().requestFocus();
            target.sendAccessibilityEvent(android.view.accessibility.AccessibilityEvent.TYPE_VIEW_FOCUSED);
        });
    }
    private void chooseTime(boolean opening) {
        if (getParentFragmentManager().isStateSaved()
                || getParentFragmentManager().findFragmentByTag("contributionTime") != null) return;
        hideKeyboard(requireView());
        int time = opening ? model.draft.openingMinutes : model.draft.closingMinutes;
        MaterialTimePicker picker = new MaterialTimePicker.Builder().setTimeFormat(TimeFormat.CLOCK_24H).setHour(time / 60).setMinute(time % 60)
                .setTitleText(opening ? R.string.contribution_open : R.string.contribution_close).build();
        picker.requireArguments().putBoolean("opening", opening); bindTime(picker, opening); picker.showNow(getParentFragmentManager(), "contributionTime");
    }
    private void bindTime(MaterialTimePicker picker, boolean opening) {
        picker.addOnPositiveButtonClickListener(v -> { int time = picker.getHour() * 60 + picker.getMinute(); if (opening) model.draft.openingMinutes = time; else model.draft.closingMinutes = time; model.refresh(); });
        picker.getLifecycle().addObserver((androidx.lifecycle.LifecycleEventObserver) (source, event) -> {
            if (event == androidx.lifecycle.Lifecycle.Event.ON_START && picker.getDialog() != null && picker.getDialog().getWindow() != null)
                FoodyDialogBuilder.decorate(picker.getDialog());
        });
    }
    private void leave() {
        if (model.busy()) { GlassNotice.make(requireView(), R.string.contribution_wait, Snackbar.LENGTH_SHORT).show(); return; }
        hideKeyboard(requireView());
        RestaurantSubmission draft = model.draft;
        if (savedId > 0) exitForm();
        else if (draft.step > 0) model.setStep(draft.step - 1);
        else if (draft.name.trim().isEmpty() && draft.category.isEmpty() && draft.cuisine.trim().isEmpty()
                && draft.address.trim().isEmpty() && draft.photos.isEmpty()) exitForm();
        else if (exitDialog == null || !exitDialog.isShowing()) {
            exitDialog = new FoodyDialogBuilder(requireContext()).setTitle(R.string.form_exit_title)
                    .setMessage(R.string.form_exit_body)
                    .setNegativeButton(R.string.contribution_edit_draft, null)
                    .setPositiveButton(R.string.form_exit_save, (dialog, which) -> {
                        model.changed();
                        exitForm();
                    }).show();
        }
    }
    private void exitForm() {
        NavController controller = NavHostFragment.findNavController(this);
        if (controller.getCurrentDestination() != null
                && controller.getCurrentDestination().getId() == R.id.restaurantFormFragment) {
            controller.popBackStack();
        }
    }
    private void openDetail(long id) {
        NavController controller = NavHostFragment.findNavController(this);
        if (controller.getCurrentDestination() == null
                || controller.getCurrentDestination().getId() != R.id.restaurantFormFragment) return;
        Bundle args = new Bundle(); args.putLong("restaurantId", id);
        controller.navigate(R.id.detailFragment, args, new NavOptions.Builder().setPopUpTo(R.id.restaurantFormFragment, true).build());
    }
    private void showPhoto(String uri) { PhotoPreviewDialog.open(getChildFragmentManager(), uri); }
    private void hideKeyboard(View root) { WindowInsetsControllerCompat controller = ViewCompat.getWindowInsetsController(root); if (controller != null) controller.hide(WindowInsetsCompat.Type.ime()); }
    private void enableTree(View view, boolean enabled) { view.setEnabled(enabled); if (view instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) enableTree(((ViewGroup) view).getChildAt(i), enabled); }
    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
    @Override public void onDestroyView() {
        if (exitDialog != null) { exitDialog.dismiss(); exitDialog = null; }
        if (duplicateDialog != null) { duplicateDialog.setOnDismissListener(null); duplicateDialog.dismiss(); duplicateDialog = null; }
        View root = getView(); if (root != null) { RecyclerView gallery = root.findViewById(R.id.restaurantPhotoGrid); gallery.setAdapter(null); }
        photoAdapter = null; super.onDestroyView();
    }
}
