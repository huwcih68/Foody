package vn.edu.course.foody.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Bitmap;
import android.net.Uri;
import androidx.room.Room;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.io.OutputStream;
import java.io.IOException;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class ContributionStorageTest {
    private final Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();

    @Test public void migrationPreservesExistingRestaurantsFavouritesAndReviews() {
        String name = "migration-" + System.nanoTime() + ".db";
        try {
            SQLiteDatabase old = context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null);
            old.execSQL("CREATE TABLE IF NOT EXISTS `restaurants` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `address` TEXT NOT NULL, `phone` TEXT NOT NULL, `category` TEXT NOT NULL, `favorite` INTEGER NOT NULL)");
            old.execSQL("CREATE TABLE IF NOT EXISTS `dishes` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `restaurantId` INTEGER NOT NULL, `name` TEXT NOT NULL, `price` INTEGER NOT NULL, FOREIGN KEY(`restaurantId`) REFERENCES `restaurants`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )");
            old.execSQL("CREATE INDEX IF NOT EXISTS `index_dishes_restaurantId` ON `dishes` (`restaurantId`)");
            old.execSQL("CREATE TABLE IF NOT EXISTS `reviews` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `restaurantId` INTEGER NOT NULL, `rating` INTEGER NOT NULL, `comment` TEXT NOT NULL, `author` TEXT NOT NULL DEFAULT '', `photos` TEXT NOT NULL DEFAULT '[]', FOREIGN KEY(`restaurantId`) REFERENCES `restaurants`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )");
            old.execSQL("CREATE INDEX IF NOT EXISTS `index_reviews_restaurantId` ON `reviews` (`restaurantId`)");
            old.execSQL("INSERT INTO restaurants VALUES (42, 'Quán cũ', '42 Nguyễn Huệ', '', 'rice', 1)");
            old.execSQL("INSERT INTO reviews (id, restaurantId, rating, comment, author, photos) VALUES (1, 42, 5, 'Ngon', 'An', '[]')");
            old.setVersion(3); old.close();
            FoodyDatabase db = Room.databaseBuilder(context, FoodyDatabase.class, name)
                    .addMigrations(FoodyDatabase.MIGRATION_3_4, FoodyDatabase.MIGRATION_4_5, FoodyDatabase.MIGRATION_5_6, FoodyDatabase.MIGRATION_6_7).build();
            try {
                Restaurant row = db.restaurantDao().readAll().stream()
                        .filter(r -> r.id == 42).findFirst().get();
                assertEquals(11, db.restaurantDao().readAll().size());
                assertEquals("Quán cũ", row.name); assertTrue(row.favorite); assertEquals("", row.coverPhoto);
                try (android.database.Cursor cursor = db.getOpenHelper().getReadableDatabase().query("SELECT comment FROM reviews WHERE restaurantId=42")) {
                    assertTrue(cursor.moveToFirst()); assertEquals("Ngon", cursor.getString(0));
                }
            } finally { db.close(); }
        } finally { context.deleteDatabase(name); }
    }

    @Test public void publishIsAtomicIdempotentAndRejectsDuplicateAndWrongOwner() {
        FoodyDatabase db = Room.inMemoryDatabaseBuilder(context, FoodyDatabase.class).build();
        try {
            RestaurantDao dao = db.restaurantDao(); RestaurantSubmission d = valid();
            long id = dao.publish(d, "owner"); assertEquals(id, dao.publish(d, "owner"));
            assertEquals(1, dao.readAll().size()); assertEquals(d.encode(), dao.findSubmission(d.id).payload);
            try { dao.publish(d, "someone-else"); fail("Owner must be checked"); } catch (SecurityException expected) { }
            RestaurantSubmission duplicate = valid(); duplicate.name = "  QUAN   AN  ";
            try { dao.publish(duplicate, "owner"); fail("Duplicate must be rejected"); }
            catch (RestaurantDao.DuplicateRestaurant expected) { assertEquals(id, expected.id); }
            RestaurantSubmission invalid = valid(); invalid.name = "Khác"; invalid.minPrice = "90000"; invalid.maxPrice = "10000";
            try { dao.publish(invalid, "owner"); fail("Invalid price must be rejected"); } catch (IllegalArgumentException expected) { }
            assertEquals(1, dao.readAll().size());
            assertEquals(0, dao.deleteOwned(id, "someone-else")); assertEquals(1, dao.deleteOwned(id, "owner"));
            assertNull(dao.findSubmission(d.id));
        } finally { db.close(); }
    }

    @Test public void validatesOvernightHoursPricesContactAndDraftRoundTrip() {
        RestaurantSubmission d = valid(); d.openingMinutes = 1200; d.closingMinutes = 120;
        d.minPrice = "0"; d.maxPrice = "90000"; d.phone = "+84 (90) 123-4567"; d.website = "example.com/quan";
        assertTrue(d.validHours()); assertTrue(d.validPrices()); assertTrue(d.validPhone()); assertTrue(d.validWebsite());
        d.city = "Huế"; d.ward = "Phường A"; d.facilities = 1023; d.step = 3;
        RestaurantSubmission restored = RestaurantSubmission.decode(d.encode());
        assertEquals(d.encode(), restored.encode()); assertEquals(d.fullAddress(), restored.fullAddress());
        d.closingMinutes = d.openingMinutes; assertFalse(d.validHours()); d.allDay = true; assertTrue(d.validHours());
        d.days = 0; assertFalse(d.validHours()); d.phone = "abc123"; assertFalse(d.validPhone());
        d.website = "javascript:alert(1)"; assertFalse(d.validWebsite());
        d.minPrice = "100000"; assertFalse(d.validPrices());
    }

    @Test public void importedImageIsBoundedOwnedAndSurvivesDraftReload() throws Exception {
        RestaurantSubmission d = new RestaurantSubmission(); Uri source = ContributionPhotos.createCamera(context);
        String photo = null;
        try {
            Bitmap bitmap = Bitmap.createBitmap(1800, 2400, Bitmap.Config.ARGB_8888);
            bitmap.eraseColor(0xffff8844);
            try (OutputStream out = context.getContentResolver().openOutputStream(source)) { assertTrue(bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)); }
            bitmap.recycle(); photo = ContributionPhotos.importPhoto(context, d.id, source);
            assertTrue(ContributionPhotos.isOwned(context, d.id, photo));
            assertFalse(ContributionPhotos.isOwned(context, new RestaurantSubmission().id, photo));
            android.graphics.BitmapFactory.Options bounds = new android.graphics.BitmapFactory.Options(); bounds.inJustDecodeBounds = true;
            try (java.io.InputStream in = context.getContentResolver().openInputStream(Uri.parse(photo))) { android.graphics.BitmapFactory.decodeStream(in, null, bounds); }
            assertEquals(1600, Math.max(bounds.outWidth, bounds.outHeight));
            d.photos.add(photo); d.coverPhoto = photo;
            assertEquals(photo, RestaurantSubmission.decode(d.encode()).cover());
            try (OutputStream out = context.getContentResolver().openOutputStream(source, "wt")) { out.write(new byte[]{1,2,3}); }
            try { ContributionPhotos.importPhoto(context, d.id, source); fail("Invalid image must be rejected"); } catch (IOException expected) { }
        } finally {
            if (photo != null) ContributionPhotos.deleteDraftPhoto(context, d.id, photo);
            ContributionPhotos.deleteCamera(context, source.toString());
        }
    }
    private RestaurantSubmission valid() {
        RestaurantSubmission d = new RestaurantSubmission(); d.name = "Quán ăn"; d.address = "42 Nguyễn Huệ"; d.category = "other";
        d.photos.add("content://vn.edu.course.foody.files/contributions/fixture/test.jpg"); return d;
    }
}
