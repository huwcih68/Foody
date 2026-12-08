package vn.edu.course.foody.ui;

import android.app.Application;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import androidx.annotation.NonNull;
import androidx.lifecycle.*;
import java.util.*;
import vn.edu.course.foody.FoodyApplication;
import vn.edu.course.foody.R;
import vn.edu.course.foody.data.*;

public final class RestaurantContributionViewModel extends AndroidViewModel {
    public enum Stage { READY, IMPORTING, SAVING, SAVED, DUPLICATE }
    public static final class State {
        final Stage stage; final int done, total, message; final long restaurantId;
        State(Stage stage, int done, int total, int message, long restaurantId) {
            this.stage = stage; this.done = done; this.total = total; this.message = message; this.restaurantId = restaurantId;
        }
    }
    public final RestaurantSubmission draft;
    private final SavedStateHandle saved;
    private final LocalDraftStore store;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final MutableLiveData<State> state = new MutableLiveData<>();
    private final MutableLiveData<Uri> cameraLaunch = new MutableLiveData<>();
    private Stage stage = Stage.READY;
    private int done, total;
    private long restaurantId;
    public RestaurantContributionViewModel(@NonNull Application app, SavedStateHandle saved) {
        super(app); this.saved = saved; store = new LocalDraftStore(app);
        String encoded = saved.get("contribution"); draft = RestaurantSubmission.decode(encoded == null ? store.load() : encoded);
        Long id = saved.get("publishedId"); if (id != null && id > 0) { restaurantId = id; stage = Stage.SAVED; }
        emit(0);
    }
    LiveData<State> state() { return state; }
    LiveData<Uri> cameraLaunch() { return cameraLaunch; }
    void consumeCameraLaunch() { cameraLaunch.setValue(null); }
    public boolean busy() { return stage == Stage.IMPORTING || stage == Stage.SAVING; }
    public void changed() {
        if (stage == Stage.SAVED) return;
        String encoded = draft.encode(); saved.set("contribution", encoded); store.save(encoded);
    }
    void setStep(int step) { if (!busy()) { draft.step = Math.max(0, Math.min(4, step)); changed(); emit(0); } }
    void refresh() { changed(); emit(0); }
    void acknowledge() { if (stage == Stage.DUPLICATE) stage = Stage.READY; emit(0); }
    void saveDraft() {
        changed();
        ContributionPhotos.IO.execute(() -> {
            boolean success = store.flush();
            main.post(() -> emit(success ? R.string.contribution_draft_saved : R.string.error_save));
        });
    }
    void requestCamera() {
        if (busy() || draft.photos.size() >= RestaurantSubmission.PHOTO_LIMIT) { emit(R.string.contribution_limit_error); return; }
        try {
            Uri uri = ContributionPhotos.createCamera(getApplication());
            saved.set("cameraUri", uri.toString()); cameraLaunch.setValue(uri);
        } catch (java.io.IOException e) { emit(R.string.contribution_camera_error); }
    }
    void cameraResult(boolean success) {
        String uri = saved.get("cameraUri"); saved.remove("cameraUri");
        if (uri != null && success) importPhotos(Collections.singletonList(Uri.parse(uri)), -1, uri);
        else ContributionPhotos.IO.execute(() -> ContributionPhotos.deleteCamera(getApplication(), uri));
    }
    void prepareReplace(int position) { saved.set("replacePhoto", position); }
    int consumeReplace() { Integer value = saved.remove("replacePhoto"); return value == null ? -1 : value; }
    public void importPhotos(List<Uri> uris, int replacement) { importPhotos(uris, replacement, null); }
    private void importPhotos(List<Uri> uris, int replacement, String camera) {
        if (busy() || uris.isEmpty()) return;
        int available = replacement >= 0 ? 1 : RestaurantSubmission.PHOTO_LIMIT - draft.photos.size();
        if (available <= 0) { emit(R.string.contribution_limit_error); return; }
        List<Uri> sources = new ArrayList<>(uris.subList(0, Math.min(available, uris.size())));
        stage = Stage.IMPORTING; done = 0; total = sources.size(); emit(0);
        ContributionPhotos.IO.execute(() -> {
            boolean failed = false;
            for (Uri source : sources) {
                try {
                    String photo = ContributionPhotos.importPhoto(getApplication(), draft.id, source);
                    main.post(() -> {
                        if (replacement >= 0 && replacement < draft.photos.size()) {
                            String old = draft.photos.set(replacement, photo);
                            if (old.equals(draft.coverPhoto)) draft.coverPhoto = photo;
                            ContributionPhotos.IO.execute(() -> ContributionPhotos.deleteDraftPhoto(getApplication(), draft.id, old));
                        } else draft.photos.add(photo);
                        if (draft.coverPhoto.isEmpty()) draft.coverPhoto = photo;
                        done++; changed(); emit(0);
                    });
                } catch (java.io.IOException | RuntimeException e) { failed = true; }
            }
            if (camera != null) ContributionPhotos.deleteCamera(getApplication(), camera);
            final int message = failed ? R.string.contribution_photo_error : uris.size() > available ? R.string.contribution_limit_error : 0;
            main.post(() -> { stage = Stage.READY; changed(); emit(message); });
        });
    }
    void removePhoto(int index) {
        if (busy() || index < 0 || index >= draft.photos.size()) return;
        String old = draft.photos.remove(index);
        if (old.equals(draft.coverPhoto)) draft.coverPhoto = draft.photos.isEmpty() ? "" : draft.photos.get(0);
        changed(); emit(0);
        ContributionPhotos.IO.execute(() -> ContributionPhotos.deleteDraftPhoto(getApplication(), draft.id, old));
    }
    void coverPhoto(int index) { if (!busy() && index >= 0 && index < draft.photos.size()) { draft.coverPhoto = draft.photos.get(index); changed(); emit(0); } }
    void movePhoto(int from, int to) {
        if (busy() || from < 0 || to < 0 || from >= draft.photos.size() || to >= draft.photos.size()) return;
        draft.photos.add(to, draft.photos.remove(from)); changed(); emit(0);
    }
    public Map<String, Integer> validate(int step) {
        Map<String, Integer> errors = new LinkedHashMap<>();
        if (step == 0) {
            if (draft.name.trim().isEmpty()) errors.put("name", R.string.required);
            if (!Arrays.asList("noodles", "rice", "cafe", "other").contains(draft.category)) errors.put("category", R.string.contribution_category_required);
        } else if (step == 1) {
            if (!draft.validPhone()) errors.put("phone", R.string.invalid_phone);
            if (!draft.validWebsite()) errors.put("website", R.string.contribution_website_error);
            if (draft.address.trim().isEmpty()) errors.put("address", R.string.required);
        } else if (step == 2) {
            if (draft.photos.isEmpty()) errors.put("photos", R.string.contribution_photo_required);
        } else if (step == 3) {
            if (!draft.validHours()) errors.put("hours", R.string.contribution_hours_error);
            if (!draft.validPrices()) errors.put("price", R.string.contribution_price_error);
        }
        return errors;
    }
    public void publish() {
        if (busy() || stage == Stage.SAVED) return;
        for (int i = 0; i < 4; i++) if (!validate(i).isEmpty()) { setStep(i); return; }
        stage = Stage.SAVING; changed(); emit(0);
        RestaurantSubmission snapshot = RestaurantSubmission.decode(draft.encode());
        ContributionPhotos.IO.execute(() -> {
            boolean valid = snapshot.photos.size() <= RestaurantSubmission.PHOTO_LIMIT;
            for (String uri : snapshot.photos) valid &= ContributionPhotos.isOwned(getApplication(), snapshot.id, uri);
            if (!valid) { main.post(() -> { stage = Stage.READY; emit(R.string.contribution_photo_error); }); return; }
            ((FoodyApplication) getApplication()).repository().publish(snapshot, store.ownerId(), (id, duplicate, success) -> {
                restaurantId = id;
                if (success) { saved.set("publishedId", id); store.clear(); stage = Stage.SAVED; }
                else stage = duplicate ? Stage.DUPLICATE : Stage.READY;
                emit(!success && !duplicate ? R.string.error_save : 0);
            });
        });
    }
    private void emit(int message) { state.setValue(new State(stage, done, total, message, restaurantId)); }
}
