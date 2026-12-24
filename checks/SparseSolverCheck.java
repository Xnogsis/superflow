package app.superflow;
import java.util.*;

public class SparseSolverCheck {
    static final int N=3, AREA=N*N;
    static final int[][] NB=new int[AREA][];
    static {for(int x=0;x<AREA;x++){List<Integer> list=new ArrayList<>();if(x>=N)list.add(x-N);if(x%N>0)list.add(x-1);if(x%N<N-1)list.add(x+1);if(x<AREA-N)list.add(x+N);NB[x]=list.stream().mapToInt(i->i).toArray();}}
    static int checked;
    static final class Oracle {
        int full,partial;
        final int[][] ends;
        Oracle(int[][] endpoints){ends=endpoints;int used=0;for(int[] e:ends)used|=1<<e[0]|1<<e[1];pair(0,used);}
        void pair(int color,int used){
            if(full>=2)return;
            if(color==ends.length){if(Integer.bitCount(used)==AREA)full++;else partial++;return;}
            walk(color,ends[color][0],used);
        }
        void walk(int color,int cell,int used){
            if(full>=2)return;
            int goal=ends[color][1];
            for(int next:NB[cell]){
                if(next==goal)pair(color+1,used);
                else if((used&(1<<next))==0)walk(color,next,used|(1<<next));
            }
        }
    }
    static int[] terminals(int[][] ends){int[] t=new int[AREA];Arrays.fill(t,-1);for(int c=0;c<ends.length;c++){t[ends[c][0]]=c;t[ends[c][1]]=c;}return t;}
    static void check(int[][] ends){
        Oracle oracle=new Oracle(ends); SparseSolver solver=new SparseSolver(N,ends.length);
        boolean unique=solver.unique(terminals(ends));
        assert !solver.timedOut && solver.solutions==oracle.full : Arrays.deepToString(ends)+" solver="+solver.solutions+" oracle="+oracle.full;
        assert unique==(oracle.full==1);
        if(unique){
            Set<Integer> used=new HashSet<>();
            assert solver.solution.size()==ends.length;
            for(int c=0;c<ends.length;c++){
                List<Integer> route=solver.solution.get(c);
                assert route.get(0)==ends[c][0] && route.get(route.size()-1)==ends[c][1];
                for(int i=0;i<route.size();i++){
                    int cell=route.get(i);assert used.add(cell);
                    if(i>0){int prev=route.get(i-1);assert Math.abs(cell%N-prev%N)+Math.abs(cell/N-prev/N)==1;}
                }
            }
            assert used.size()==AREA;
        }
        checked++;
    }
    static void matching(int remaining,int[][] ends,int color){
        if(remaining==0){check(ends);return;}
        int a=Integer.numberOfTrailingZeros(remaining);remaining&=~(1<<a);
        for(int b=a+1;b<AREA;b++)if((remaining&(1<<b))!=0){ends[color][0]=a;ends[color][1]=b;matching(remaining&~(1<<b),ends,color+1);}
    }
    public static void main(String[] args){
        int[][] shortcut={{0,1},{6,8}};
        Oracle o=new Oracle(shortcut);assert o.full==1&&o.partial>0;
        int[] t=terminals(shortcut);SparseSolver s=new SparseSolver(3,2);
        assert s.unique(t) && s.solution.get(0).equals(Arrays.asList(0,3,4,5,2,1));
        assert !new Solver(3,2).unique(t);
        int[][] multiple={{0,1},{2,6}};assert new Oracle(multiple).full==2;
        assert !s.unique(terminals(multiple)) && s.solutions==2 && !s.timedOut;
        SparseSolver bounded=new SparseSolver(3,2,1);
        assert !bounded.unique(terminals(multiple)) && bounded.timedOut;
        int[][] noFull={{0,1},{2,3}};assert new Oracle(noFull).full==0&&new Oracle(noFull).partial>0;
        assert !s.unique(terminals(noFull)) && s.solutions==0 && !s.timedOut;
        for(int p=1;p<=3;p++)for(int mask=1;mask<(1<<AREA);mask++)if(Integer.bitCount(mask)==2*p)matching(mask,new int[p][2],0);
        assert checked==1674 : checked;
        System.out.println(checked+" exhaustive small-board sparse solver comparisons passed");
    }
}
