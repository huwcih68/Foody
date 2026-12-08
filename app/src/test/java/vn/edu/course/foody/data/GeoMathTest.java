package vn.edu.course.foody.data;
import org.junit.Test;
import static org.junit.Assert.*;
public class GeoMathTest {
    @Test public void samePointIsZero() { assertEquals(0,GeoMath.distance(10,106,10,106),1e-9); }
    @Test public void equatorDegree() { assertEquals(111.195080,GeoMath.distance(0,0,0,1),0.00001); }
    @Test public void symmetric() { assertEquals(GeoMath.distance(10,106,21,105),GeoMath.distance(21,105,10,106),1e-9); }
    @Test public void antimeridianUsesShortArc() { assertEquals(222.39016,GeoMath.distance(0,179,0,-179),0.001); }
    @Test public void antipodesStayFinite() { assertEquals(Math.PI*GeoMath.EARTH_KM,GeoMath.distance(90,0,-90,0),1e-6); }
    @Test public void rejectsNonFiniteAndOutOfRange() { assertFalse(GeoMath.valid(Double.NaN,0));assertFalse(GeoMath.valid(0,Double.POSITIVE_INFINITY));assertFalse(GeoMath.valid(91,0));assertFalse(GeoMath.valid(0,181));assertTrue(GeoMath.valid(-90,-180)); }
    @Test(expected=IllegalArgumentException.class) public void invalidInputCannotCalculate() { GeoMath.distance(0,0,91,0); }
    @Test public void finalStageIsExactDistance() { double[] s=GeoMath.stages(10.7725,106.6980,10.7798,106.6990);assertEquals(s[5]*GeoMath.EARTH_KM,s[6],0);assertEquals(s[6],GeoMath.distance(10.7725,106.6980,10.7798,106.6990),0);assertTrue(s[6]>0.8 && s[6]<0.9); }
}
