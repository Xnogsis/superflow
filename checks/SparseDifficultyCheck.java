package app.superflow;
import java.util.*;
public class SparseDifficultyCheck {
    static int[] transform(int n, int[] x, int t) {
        int[] y = new int[x.length];
        for(int c=0;c<x.length;c++) {
            int r=c/n, k=c%n;
            if((t&4)!=0) k=n-1-k;
            for(int i=0;i<(t&3);i++){int a=r;r=k;k=n-1-a;}
            y[r*n+k]=x[c];
        }
        return y;
    }
    static int[] snake(int n,int pairs,Random r) {
        int[] path=new int[n*n], t=new int[n*n]; Arrays.fill(t,-1);
        for(int i=0;i<path.length;i++){int row=i/n, col=i%n;path[i]=row*n+(row%2==0?col:n-1-col);}
        int prev=0;
        for(int p=0;p<pairs;p++){
            int end=p==pairs-1?path.length-1:prev+2+r.nextInt(path.length-prev-3*(pairs-p-1)-2);
            t[path[prev]]=t[path[end]]=p;prev=end+1;
        }
        return t;
    }
    static void same(SparseDifficulty a,SparseDifficulty b){
        assert a.detourPercent==b.detourPercent && a.vacantAreaPercent==b.vacantAreaPercent;
        assert a.unresolvedCells==b.unresolvedCells && a.unresolvedPairs==b.unresolvedPairs && a.unresolvedEdges==b.unresolvedEdges;
        assert a.probeCells==b.probeCells && a.probeEdges==b.probeEdges && a.probePairs==b.probePairs;
    }
    static int[] endpoints(int n, int... ends) {
        int[] t=new int[n*n]; Arrays.fill(t,-1);
        for(int i=0;i<ends.length;i++)t[ends[i]]=i/2;
        return t;
    }
    static void known(int[] t,int pairs,int expected) {
        SparseDifficulty original=SparseDifficulty.assess(8,t);
        assert original.grade(0,pairs)==expected;
        for(int d4=0;d4<8;d4++) {
            int[] variant=transform(8,t,d4);
            for(int j=0;j<variant.length;j++)if(variant[j]>=0)variant[j]=pairs-1-variant[j];
            SparseDifficulty other=SparseDifficulty.assess(8,variant);
            same(original,other);
            assert other.grade(0,pairs)==expected;
        }
    }
    public static void main(String[] args){
        Random r=new Random(12); int tests=0;
        for(int n=8;n<=10;n++) for(int p=3;p<=5;p++) for(int seed=0;seed<3;seed++){
            int[] t=snake(n,p,r);
            SparseDifficulty d=SparseDifficulty.assess(n,t);
            assert d.probeCells<=d.unresolvedCells && d.probeEdges<=d.unresolvedEdges && d.probePairs<=d.unresolvedPairs;
            same(d,SparseDifficulty.assess(n,transform(n,t,seed+1)));
            tests+=2;
        }
        int[] straight=new int[64];Arrays.fill(straight,-1);for(int row=0;row<8;row++)straight[row*8]=straight[row*8+7]=row;
        SparseDifficulty easy=SparseDifficulty.assess(8,straight);
        assert easy.probeCells==0 && easy.probePairs==0 && easy.grade(9999,8)==-1;
        int[] master=endpoints(8,2,18,1,12,21,35,0,36);
        int[] expert=endpoints(8,22,61,53,59,28,37,27,36,39,62);
        known(master,4,4); known(expert,5,3);
        SparseDifficulty m=SparseDifficulty.assess(8,master),e=SparseDifficulty.assess(8,expert);
        assert m.detourPercent==70 && m.vacantAreaPercent==37 && m.probeCells==58 && m.probePairs==4;
        assert e.detourPercent==71 && e.vacantAreaPercent==37 && e.unresolvedCells==49 && e.probeCells==0
            && e.probePairs==0 && e.probeDecisions>=3;
        System.out.println(tests+" valid sparse snake fixtures/rotations/mirrors, easy control, and certified tier fixtures incl. all D4/color transforms OK");
    }
}
