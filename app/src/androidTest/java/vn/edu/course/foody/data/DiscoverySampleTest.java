package vn.edu.course.foody.data;

import android.content.Context;
import androidx.room.Room;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class DiscoverySampleTest {
    @Test public void freshInstallHasTenAdditionalVenuesWithMenus() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        FoodyDatabase db = Room.inMemoryDatabaseBuilder(context, FoodyDatabase.class)
                .addCallback(FoodyDatabase.CATALOG_DATA).build();
        try {
            assertEquals(29, db.restaurantDao().readAll().size());
            try (android.database.Cursor rows = db.getOpenHelper().getReadableDatabase().query(
                    "SELECT r.id, COUNT(d.id) FROM restaurants r LEFT JOIN dishes d "
                    + "ON d.restaurantId=r.id WHERE r.id BETWEEN -26 AND -17 GROUP BY r.id")) {
                assertEquals(10, rows.getCount());
                while (rows.moveToNext()) assertEquals(2, rows.getInt(1));
            }
        } finally { db.close(); }
    }
}
