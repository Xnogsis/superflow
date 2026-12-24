package app.superflow;
import java.util.Arrays;
public class SparseRequestCheck {
    public static void main(String[] args) {
        int supported=0;
        for(int n=5;n<=10;n++) for(int pairs=3;pairs<=10;pairs++) for(int mode=0;mode<=4;mode++) {
            int m=PlayRequest.coerceMode(n,mode);
            PlayRequest request=PlayRequest.custom(n,pairs,mode,123456789L);
            boolean sparse=PlayRequest.sparseSupported(n,pairs,m);
            int expected=sparse?pairs:Math.max(n-2,Math.min(n,pairs));
            assert request.colors==expected && request.mode==m;
            PlayRequest recovered=PlayRequest.fromState(request.state());
            assert recovered!=null && Arrays.equals(request.state(),recovered.state());
            assert request.key().equals("v2/0/"+n+"/"+expected+"/"+m+"/123456789");
            if (sparse) {
                supported++;
                assert PlayRequest.sparseSupported(n,pairs,m) && n>=8 && m>=3 && pairs<n-2;
                assert PlayRequest.fromState(new long[]{1,n,pairs,m,123456789L})==null;
                assert PlayRequest.fromState(new long[]{-1,n,pairs,m,123456789L})==null;
                assert PlayRequest.fromState(new long[]{0,n,pairs,2,123456789L})==null;
            }
        }
        for(int level=1;level<=78;level++) {
            PlayRequest legacy=PlayRequest.campaign(level);
            assert legacy.colors>=legacy.width-2;
            assert Arrays.equals(legacy.state(),PlayRequest.fromState(legacy.state()).state());
        }
        assert supported>0;
        System.out.println("Sparse request checks passed: " + supported + " supported selections");
    }
}
