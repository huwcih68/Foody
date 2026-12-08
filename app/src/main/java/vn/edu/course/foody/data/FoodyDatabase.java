package vn.edu.course.foody.data;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

@Database(entities = {Restaurant.class, Dish.class, Review.class, RestaurantInfo.class}, version = 6, exportSchema = true)
public abstract class FoodyDatabase extends RoomDatabase {
    public abstract RestaurantDao restaurantDao();

    public static final Migration MIGRATION_5_6 = new Migration(5, 6) {
        @Override public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE restaurants ADD COLUMN latitude REAL");
            db.execSQL("ALTER TABLE restaurants ADD COLUMN longitude REAL");
        }
    };

    public static final Migration MIGRATION_4_5 = new Migration(4, 5) {
        @Override public void migrate(@NonNull SupportSQLiteDatabase db) {
            addDiscoverySample(db);
        }
    };

    public static final Migration MIGRATION_3_4 = new Migration(3, 4) {
        @Override public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE restaurants ADD COLUMN coverPhoto TEXT NOT NULL DEFAULT ''");
            db.execSQL("CREATE TABLE IF NOT EXISTS restaurant_info (restaurantId INTEGER NOT NULL, "
                    + "submissionId TEXT NOT NULL, ownerId TEXT NOT NULL, payload TEXT NOT NULL, createdAt INTEGER NOT NULL, "
                    + "PRIMARY KEY(restaurantId), FOREIGN KEY(restaurantId) REFERENCES restaurants(id) ON UPDATE NO ACTION ON DELETE CASCADE)");
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_restaurant_info_submissionId ON restaurant_info(submissionId)");
        }
    };

    public static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE reviews ADD COLUMN author TEXT NOT NULL DEFAULT ''");
            db.execSQL("ALTER TABLE reviews ADD COLUMN photos TEXT NOT NULL DEFAULT '[]'");
            addVegetarianSample(db);
            addSampleReviews(db);
        }
    };

    public static final Migration MIGRATION_2_3 = new Migration(2, 3) {
        @Override public void migrate(@NonNull SupportSQLiteDatabase db) {
            addExpandedSample(db);
        }
    };

    public static final Callback SAMPLE_DATA = new Callback() {
        @Override
        public void onCreate(@NonNull SupportSQLiteDatabase db) {
            addRestaurant(db, 3, "Phở Nhà Mộc", "28 Nguyễn Du, Quận 1", "02800000001", "noodles");
            addRestaurant(db, 2, "Cơm Tấm Bếp Nhà", "115 Võ Văn Tần, Quận 3", "02800000002", "rice");
            addRestaurant(db, 1, "Cà Phê Hiên Nhỏ", "40 Nguyễn Hữu Cảnh, Bình Thạnh", "02800000003", "cafe");
            addVegetarianSample(db);
            addDish(db, 3, "Phở bò tái", 65000);
            addDish(db, 3, "Phở bò đặc biệt", 79000);
            addDish(db, 2, "Cơm tấm sườn bì", 55000);
            addDish(db, 2, "Cơm tấm sườn trứng", 59000);
            addDish(db, 1, "Cà phê sữa đá", 35000);
            addDish(db, 1, "Bạc xỉu", 39000);
            addExpandedSample(db);
            addSampleReviews(db);
            addDiscoverySample(db);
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

    private static void addVegetarianSample(SupportSQLiteDatabase db) {
        addRestaurant(db, -1, "Bếp chay Vườn Nhỏ Nguyễn Thị Minh Khai",
                "112 Nguyễn Thị Minh Khai, Quận 3", "", "other");
    }

    private static void addExpandedSample(SupportSQLiteDatabase db) {
        // Negative IDs keep bundled examples separate from user-created auto IDs.
        addDish(db, -1, "Cơm chay thập cẩm", 49000);
        addDish(db, -1, "Đậu hũ sốt cà", 39000);
        addRestaurant(db, -2, "Quán Góc Phố", "18 Nguyễn Trãi, Quận 1", "", "other");
        addDish(db, -2, "Burger bò phô mai", 69000);
        addDish(db, -2, "Khoai tây chiên", 35000);
        addRestaurant(db, -3, "Pizza Nhà Mình", "72 Lê Văn Sỹ, Phú Nhuận", "", "other");
        addDish(db, -3, "Pizza Margherita", 129000);
        addDish(db, -3, "Pizza rau củ", 139000);
        addRestaurant(db, -4, "Bếp Việt", "46 Nguyễn Đình Chiểu, Quận 3", "", "rice");
        addDish(db, -4, "Cơm tấm sườn nướng", 59000);
        addDish(db, -4, "Cơm phần gà nướng", 65000);
        addRestaurant(db, -5, "Tiệm Bánh Nhỏ", "25 Trần Quang Diệu, Quận 3", "", "other");
        addDish(db, -5, "Bánh sô cô la", 49000);
        addDish(db, -5, "Bánh kem lát", 55000);
        addRestaurant(db, -6, "Cà phê Hy Vọng", "91 Đinh Tiên Hoàng, Bình Thạnh", "", "cafe");
        addDish(db, -6, "Cà phê sữa đá", 39000);
        addDish(db, -6, "Bạc xỉu", 42000);
        addRestaurant(db, -7, "Tiệm Mây", "12 Phan Xích Long, Phú Nhuận", "", "cafe");
        addDish(db, -7, "Sữa lắc dâu", 59000);
        addDish(db, -7, "Sữa lắc vani", 55000);
        addRestaurant(db, -8, "Cà phê Ban Mai", "80 Võ Thị Sáu, Quận 1", "", "cafe");
        addDish(db, -8, "Cappuccino", 55000);
        addDish(db, -8, "Latte", 58000);
        addRestaurant(db, -9, "Nước Ép Tươi", "30 Hoàng Sa, Quận 1", "", "cafe");
        addDish(db, -9, "Sinh tố xoài", 49000);
        addDish(db, -9, "Nước cam", 42000);
        addRestaurant(db, -10, "Bún Bò Gánh Huế", "61 Nguyễn Thiện Thuật, Quận 3", "", "noodles");
        addDish(db, -10, "Bún bò Huế", 65000);
        addDish(db, -10, "Bún bò đặc biệt", 79000);
        addRestaurant(db, -11, "Phở Sáng Sớm", "23 Nguyễn Thượng Hiền, Quận 3", "", "noodles");
        addDish(db, -11, "Phở bò tái", 60000);
        addDish(db, -11, "Phở gầu", 68000);
        addRestaurant(db, -12, "Cơm Tấm Cô Ba", "110 Cách Mạng Tháng Tám, Quận 3", "", "rice");
        addDish(db, -12, "Cơm tấm sườn", 55000);
        addDish(db, -12, "Cơm tấm bì chả", 59000);
        addRestaurant(db, -13, "Bún Bò Hẻm Nhỏ", "44 Huỳnh Mẫn Đạt, Bình Thạnh", "", "noodles");
        addDish(db, -13, "Bún bò chả cua", 69000);
        addDish(db, -13, "Bún bò giò heo", 75000);
        addRestaurant(db, -14, "Cà phê Góc Ban Công", "15 Nguyễn Văn Tráng, Quận 1", "", "cafe");
        addDish(db, -14, "Cà phê đen đá", 32000);
        addDish(db, -14, "Cà phê sữa đá", 38000);
        addRestaurant(db, -15, "Bánh Ngọt Cuối Hẻm", "28 Nguyễn Cư Trinh, Quận 1", "", "other");
        addDish(db, -15, "Bánh sô cô la", 52000);
        addDish(db, -15, "Bánh mousse", 58000);
        addRestaurant(db, -16, "Burger Bếp Nhỏ", "19 Lý Tự Trọng, Quận 1", "", "other");
        addDish(db, -16, "Burger bò", 72000);
        addDish(db, -16, "Burger gà", 68000);
    }

    private static void addDiscoverySample(SupportSQLiteDatabase db) {
        // Fictional demo venues; reserved negative IDs never consume user auto IDs.
        addRestaurant(db, -17, "Burger Góc Vườn", "36 Nguyễn Văn Thủ, Quận 1", "", "other");
        addDish(db, -17, "Burger bò hai tầng", 89000);
        addDish(db, -17, "Khoai tây phô mai", 39000);
        addRestaurant(db, -18, "Bánh Nhà Nắng", "52 Hoa Lan, Phú Nhuận", "", "other");
        addDish(db, -18, "Bánh kem dâu", 59000);
        addDish(db, -18, "Bánh sô cô la", 55000);
        addRestaurant(db, -19, "Bếp Cơm Quê", "74 Trần Quốc Thảo, Quận 3", "", "rice");
        addDish(db, -19, "Cơm phần thập cẩm", 65000);
        addDish(db, -19, "Cơm rau củ", 49000);
        addRestaurant(db, -20, "Pizza Lò Gạch", "21 Phan Đăng Lưu, Bình Thạnh", "", "other");
        addDish(db, -20, "Pizza phô mai", 139000);
        addDish(db, -20, "Pizza nấm", 149000);
        addRestaurant(db, -21, "Cà Phê Trạm Nhỏ", "83 Nguyễn Bỉnh Khiêm, Quận 1", "", "cafe");
        addDish(db, -21, "Cappuccino", 49000);
        addDish(db, -21, "Latte", 55000);
        addRestaurant(db, -22, "Cà Phê Sân Gạch", "16 Tú Xương, Quận 3", "", "cafe");
        addDish(db, -22, "Cà phê sữa đá", 35000);
        addDish(db, -22, "Bạc xỉu", 39000);
        addRestaurant(db, -23, "Xoài Và Nắng", "45 Vạn Kiếp, Bình Thạnh", "", "cafe");
        addDish(db, -23, "Sinh tố xoài", 45000);
        addDish(db, -23, "Nước ép dứa", 39000);
        addRestaurant(db, -24, "Sữa Lắc Mơ Màng", "67 Hoa Sứ, Phú Nhuận", "", "cafe");
        addDish(db, -24, "Sữa lắc dâu", 55000);
        addDish(db, -24, "Sữa lắc vani", 49000);
        addRestaurant(db, -25, "Bếp Chay An Nhiên", "92 Trần Huy Liệu, Phú Nhuận", "", "other");
        addDish(db, -25, "Mâm chay rau củ", 69000);
        addDish(db, -25, "Cơm nấm", 55000);
        addRestaurant(db, -26, "Bếp Nướng Đầu Hẻm", "34 Trường Sa, Bình Thạnh", "", "rice");
        addDish(db, -26, "Cơm bò nướng", 89000);
        addDish(db, -26, "Cơm gà nướng", 69000);
    }

    private static void addSampleReviews(SupportSQLiteDatabase db) {
        addSampleReview(db, -1, 2, 5, "Minh An", "Sườn nướng thơm, cơm và đồ chua vừa miệng.");
        addSampleReview(db, -2, 3, 5, "Nguyễn Thị Phương Thảo",
                "Nước dùng thơm, vị thanh. Mình ghé buổi sáng và lên món nhanh.");
        addSampleReview(db, -3, 3, 4, "Minh An", "Bánh phở mềm, phần tái vừa chín.");
    }

    private static void addSampleReview(SupportSQLiteDatabase db, long id, long restaurantId,
                                        int rating, String author, String comment) {
        db.execSQL("INSERT INTO reviews (id, restaurantId, rating, author, comment) "
                        + "SELECT ?, id, ?, ?, ? FROM restaurants WHERE id = ?",
                new Object[]{id, rating, author, comment, restaurantId});
    }
}
