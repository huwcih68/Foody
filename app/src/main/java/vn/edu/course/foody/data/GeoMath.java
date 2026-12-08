package vn.edu.course.foody.data;

/** Khoảng cách đường chim bay trên mô hình cầu; không phải độ dài tuyến đường. */
public final class GeoMath {
    public static final double EARTH_KM = 6371.0088;
    private GeoMath() { }
    public static boolean valid(double lat, double lng) {
        return Double.isFinite(lat) && Double.isFinite(lng) && Math.abs(lat) <= 90 && Math.abs(lng) <= 180;
    }
    public static double[] stages(double lat1, double lng1, double lat2, double lng2) {
        if (!valid(lat1, lng1) || !valid(lat2, lng2)) throw new IllegalArgumentException("Tọa độ ngoài phạm vi");
        double p1 = Math.toRadians(lat1), p2 = Math.toRadians(lat2);
        double dp = p2 - p1, dl = Math.toRadians(lng2 - lng1);
        double a = Math.pow(Math.sin(dp / 2), 2) + Math.cos(p1) * Math.cos(p2) * Math.pow(Math.sin(dl / 2), 2);
        a = Math.max(0, Math.min(1, a));
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return new double[]{p1, p2, dp, dl, a, c, EARTH_KM * c};
    }
    public static double distance(double lat1, double lng1, double lat2, double lng2) {
        return stages(lat1, lng1, lat2, lng2)[6];
    }
}
