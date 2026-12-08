package vn.edu.course.foody.data;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import androidx.room.Room;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import static org.junit.Assert.*;
public class CoordinateMigrationTest {
    @Test public void migrationPreservesOldRestaurantAndStoresCoordinates() {
        Context c=InstrumentationRegistry.getInstrumentation().getTargetContext();
        String name="coordinate-migration-test.db"; c.deleteDatabase(name);
        SQLiteDatabase old=SQLiteDatabase.openOrCreateDatabase(c.getDatabasePath(name),null);
        old.execSQL("CREATE TABLE IF NOT EXISTS `restaurants` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `address` TEXT NOT NULL, `phone` TEXT NOT NULL, `category` TEXT NOT NULL, `favorite` INTEGER NOT NULL, `coverPhoto` TEXT NOT NULL DEFAULT '')");
        old.execSQL("CREATE TABLE IF NOT EXISTS `dishes` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `restaurantId` INTEGER NOT NULL, `name` TEXT NOT NULL, `price` INTEGER NOT NULL, FOREIGN KEY(`restaurantId`) REFERENCES `restaurants`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )");
        old.execSQL("CREATE INDEX IF NOT EXISTS `index_dishes_restaurantId` ON `dishes` (`restaurantId`)");
        old.execSQL("CREATE TABLE IF NOT EXISTS `reviews` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `restaurantId` INTEGER NOT NULL, `rating` INTEGER NOT NULL, `comment` TEXT NOT NULL, `author` TEXT NOT NULL DEFAULT '', `photos` TEXT NOT NULL DEFAULT '[]', FOREIGN KEY(`restaurantId`) REFERENCES `restaurants`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )");
        old.execSQL("CREATE INDEX IF NOT EXISTS `index_reviews_restaurantId` ON `reviews` (`restaurantId`)");
        old.execSQL("CREATE TABLE IF NOT EXISTS `restaurant_info` (`restaurantId` INTEGER NOT NULL, `submissionId` TEXT NOT NULL, `ownerId` TEXT NOT NULL, `payload` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`restaurantId`), FOREIGN KEY(`restaurantId`) REFERENCES `restaurants`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )");
        old.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_restaurant_info_submissionId` ON `restaurant_info` (`submissionId`)");
        old.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)");
        old.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '536ea7af9eaad776298fc23fc6277b00')");
        old.execSQL("INSERT INTO restaurants (id,name,address,phone,category,favorite,coverPhoto) VALUES (1,'Test','Address','','rice',1,'')");
        old.setVersion(5);old.close();
        FoodyDatabase db=Room.databaseBuilder(c,FoodyDatabase.class,name).addMigrations(FoodyDatabase.MIGRATION_5_6, FoodyDatabase.MIGRATION_6_7).build();
        try {
            Restaurant r=db.restaurantDao().readAll().get(0);assertEquals("Test",r.name);assertTrue(r.favorite);assertNull(r.latitude);assertNull(r.longitude);
            assertEquals(1,db.restaurantDao().updateCoordinates(1,10.7725,106.698));
            r=db.restaurantDao().readAll().get(0);assertEquals(10.7725,r.latitude,0);assertEquals(106.698,r.longitude,0);
        } finally {db.close();c.deleteDatabase(name);}
    }
}
