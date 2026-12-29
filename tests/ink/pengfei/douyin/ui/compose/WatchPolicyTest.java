package ink.pengfei.douyin.ui.compose;
import org.junit.Test;
import static org.junit.Assert.*;

public class WatchPolicyTest {
    @Test public void horizontalAndVerticalAreMutuallyExclusive() {
        assertEquals(WatchPolicy.Axis.UNDECIDED,WatchPolicy.axis(3,4,8));
        assertEquals(WatchPolicy.Axis.HORIZONTAL,WatchPolicy.axis(21,9,8));
        assertEquals(WatchPolicy.Axis.VERTICAL,WatchPolicy.axis(-7,-22,8));
        assertTrue(WatchPolicy.shouldOpenDetail(-81,64,WatchPolicy.Axis.VERTICAL,false));
        assertFalse(WatchPolicy.shouldOpenDetail(-81,64,WatchPolicy.Axis.VERTICAL,true));
        assertFalse(WatchPolicy.shouldOpenDetail(-81,64,WatchPolicy.Axis.HORIZONTAL,false));
        assertFalse(WatchPolicy.shouldOpenDetail(81,64,WatchPolicy.Axis.VERTICAL,false));
    }
    @Test public void relativeProgressNeverJumpsAtGestureStart() {
        assertEquals(410,WatchPolicy.relativeProgress(410,0,200));
        assertEquals(660,WatchPolicy.relativeProgress(410,50,200));
        assertEquals(1000,WatchPolicy.relativeProgress(990,50,200));
        assertEquals(0,WatchPolicy.relativeProgress(10,-50,200));
        assertEquals(410,WatchPolicy.relativeProgress(410,1,0));
        assertEquals(410,WatchPolicy.relativeProgress(410,Float.NaN,200));
    }
    @Test public void speedLockOnlyOnUpwardDominantMotion() {
        assertTrue(WatchPolicy.shouldLockSpeed(5,-80,64));
        assertFalse(WatchPolicy.shouldLockSpeed(5,80,64));
        assertFalse(WatchPolicy.shouldLockSpeed(90,-80,64));
        assertFalse(WatchPolicy.shouldLockSpeed(0,-64,64));
    }
    @Test public void compactAndWideDockGeometry() {
        WatchPolicy.DockGeometry compact=WatchPolicy.geometry(280,700,1,1,false);
        assertTrue(compact.getStackTools());
        assertEquals(256,compact.getBarWidth());
        WatchPolicy.DockGeometry normal=WatchPolicy.geometry(390,840,1,1,false);
        assertFalse(normal.getStackTools());
        assertEquals(304,normal.getBarWidth());
        assertTrue(normal.getToolHeight()>=96);
        WatchPolicy.DockGeometry wide=WatchPolicy.geometry(1300,700,1,1.5f,false);
        assertEquals(450,wide.getBarWidth());
        assertEquals(72,wide.getBarHeight());
        WatchPolicy.DockGeometry clean=WatchPolicy.geometry(390,840,1,1,true);
        assertEquals(300,clean.getBarWidth());
        assertTrue(WatchPolicy.geometry(1,1,1,1,false).getToolHeight()>0);
    }
}
