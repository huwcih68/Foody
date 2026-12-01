package vn.edu.course.foody.data;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.RoomDatabase;
import androidx.sqlite.db.SupportSQLiteDatabase;

@Database(entities = {Restaurant.class, Dish.class, Review.class}, version = 1, exportSchema = true)
public abstract class FoodyDatabase extends RoomDatabase {
    public abstract RestaurantDao restaurantDao();

    public static final Callback SAMPLE_DATA = new Callback() {
        @Override
        public void onCreate(@NonNull SupportSQLiteDatabase db) {
            addRestaurant(db, 3, "Phở Nhà Mộc", "28 Nguyễn Du, Quận 1", "02800000001", "noodles");
            addRestaurant(db, 2, "Cơm Tấm Bếp Nhà", "115 Võ Văn Tần, Quận 3", "02800000002", "rice");
            addRestaurant(db, 1, "Cà Phê Hiên Nhỏ", "40 Nguyễn Hữu Cảnh, Bình Thạnh", "02800000003", "cafe");
            addDish(db, 3, "Phở bò tái", 65000);
            addDish(db, 3, "Phở bò đặc biệt", 79000);
            addDish(db, 2, "Cơm tấm sườn bì", 55000);
            addDish(db, 2, "Cơm tấm sườn trứng", 59000);
            addDish(db, 1, "Cà phê sữa đá", 35000);
            addDish(db, 1, "Bạc xỉu", 39000);
        }
    };

    private static void addRestaurant(SupportSQLiteDatabase db, long id, String name,
                                      String address, String phone, String category) {
        db.execSQL("INSERT INTO restaurants (id, name, address, phone, category, favorite) "
                        + "VALUES (?, ?, ?, ?, ?, 0)",
                new Object[]{id, name, address, phone, category});
    }

    private static void addDish(SupportSQLiteDatabase db, long restaurantId, String name, int price) {
        db.execSQL("INSERT INTO dishes (restaurantId, name, price) VALUES (?, ?, ?)",
                new Object[]{restaurantId, name, price});
    }
}
