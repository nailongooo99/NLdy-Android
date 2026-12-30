package ink.pengfei.douyin.ui.widget;

public class GridLayoutPolicyTest {
    private static int checks;
    private static void check(boolean ok,String label) {
        checks++;
        if(!ok) throw new AssertionError(label);
    }
    public static void main(String[] args) {
        check(GridLayoutPolicy.DEFAULT==3,"default");
        check(GridLayoutPolicy.normalize(-1)==2,"min");
        check(GridLayoutPolicy.normalize(99)==5,"max");
        for (float d : new float[]{1f,1.5f,2f,2.625f,3f,4f})
            for (int dp : new int[]{260,320,360,393,412,600,840})
                for (int request=2;request<=5;request++) {
                    int width=Math.round(dp*d);
                    int cols=GridLayoutPolicy.columns(width,d,request);
                    int gap=GridLayoutPolicy.gap(width,d,cols);
                    int card=GridLayoutPolicy.cardDp(width,d,cols,gap);
                    check(cols==request,"requested columns "+dp+"/"+request);
                    check(card>0 && cols*Math.round((card+4)*d)+gap*(cols-1)<=width,"fits "+dp+"/"+request);
                }
        check(GridLayoutPolicy.columns(80,1f,5)==2,"narrow safe reduction");
        check(GridLayoutPolicy.columns(20,1f,5)==1,"extreme width fallback");
        System.out.println("PASS: "+checks+" grid preference and layout checks.");
    }
}
