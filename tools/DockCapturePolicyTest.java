package ink.pengfei.douyin.ui;
public final class DockCapturePolicyTest {
    private static int checks;
    private static void check(boolean pass,String label){if(!pass)throw new AssertionError(label);checks++;}
    public static void main(String[] args) {
        for(int[] dims:new int[][]{{0,0},{1,1},{320,88},{1080,264},{1440,352},{3840,480},{100,1600}})
            for(boolean low:new boolean[]{false,true}) {
                DockCapturePolicy.Plan p=new DockCapturePolicy.Plan(dims[0],dims[1],low);
                check(p.width>=1 && p.height>=1,"positive dimensions");
                check(p.width<=(low?360:540) && p.height<=(low?100:150),"bounded pixels");
                check(p.scaleX>0 && p.scaleX<=1 && p.scaleY>0 && p.scaleY<=1,"valid scales");
                check(p.width<=Math.max(1,dims[0]) && p.height<=Math.max(1,dims[1]),"no upscaling");
            }
        check(DockCapturePolicy.interval(true,false)>DockCapturePolicy.interval(false,false),"live cadence");
        check(DockCapturePolicy.interval(true,true)>DockCapturePolicy.interval(true,false),"low RAM live cadence");
        check(DockCapturePolicy.interval(false,true)>DockCapturePolicy.interval(false,false),"low RAM page cadence");
        System.out.println("PASS: "+checks+" COUI backdrop capture size and cadence checks.");
    }
}
