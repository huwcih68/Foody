package vn.edu.course.foody.data;

import android.content.Context;
import androidx.room.Room;
import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class CatalogCleanupTest {
    @Test public void retiredVenueRelationsAreRemovedAndOtherDataSurvives() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        FoodyDatabase database = Room.inMemoryDatabaseBuilder(context, FoodyDatabase.class).build();
        try {
            SupportSQLiteDatabase db = database.getOpenHelper().getWritableDatabase();
            db.execSQL("INSERT INTO restaurants (id,name,address,phone,category,favorite,coverPhoto) VALUES (101, 'Trà Cháy', 'A', '', 'cafe', 1, ''), (102, 'Trà Chay', 'B', '', 'cafe', 1, '')");
            db.execSQL("INSERT INTO dishes (restaurantId,name,price) VALUES (101,'Drink',10000), (102,'Tea',20000)");
            db.execSQL("INSERT INTO reviews (id,restaurantId,rating,comment,author,photos) VALUES (101,101,4,'A','User','[]'),(102,102,5,'B','User','[]')");
            db.execSQL("INSERT INTO restaurant_info (restaurantId,submissionId,ownerId,payload,createdAt) VALUES (101,'a','user','{}',0),(102,'b','user','{}',0)");
            FoodyDatabase.MIGRATION_6_7.migrate(db);
            assertEquals(1, database.restaurantDao().readAll().size());
            Restaurant kept = database.restaurantDao().readAll().get(0);
            assertEquals(102, kept.id); assertTrue(kept.favorite);
            for (String table : new String[]{"dishes", "reviews", "restaurant_info"}) {
                try (android.database.Cursor rows = db.query("SELECT restaurantId FROM " + table)) {
                    assertEquals(1, rows.getCount()); assertTrue(rows.moveToFirst()); assertEquals(102, rows.getLong(0));
                }
            }
            try (android.database.Cursor foreignKeys = db.query("PRAGMA foreign_key_check")) { assertEquals(0, foreignKeys.getCount()); }
        } finally { database.close(); }
    }
}
