package vn.edu.course.foody.data;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.UUID;

/** Local installation ownership only. This is not account authentication or server moderation. */
public final class LocalDraftStore {
    private final SharedPreferences prefs;
    public LocalDraftStore(Context c) { prefs = c.getSharedPreferences("foody_contribution", Context.MODE_PRIVATE); }
    public synchronized String ownerId() {
        String owner = prefs.getString("owner", null);
        if (owner == null) { owner = UUID.randomUUID().toString(); prefs.edit().putString("owner", owner).apply(); }
        return owner;
    }
    public String load() { return prefs.getString("draft", ""); }
    public void save(String encoded) { prefs.edit().putString("draft", encoded).apply(); }
    /** Flush the latest draft, including edits made after the save button was tapped. Worker thread only. */
    public boolean flush() {
        // commit waits for earlier apply writes without overwriting the draft with an old snapshot.
        // No lock is held by the worker while the UI continues editing.
        return prefs.edit().putLong("lastDraftFlush", System.currentTimeMillis()).commit();
    }
    public void clear() { prefs.edit().remove("draft").apply(); }
}
