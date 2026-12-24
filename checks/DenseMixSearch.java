package app.superflow;
import java.util.*;
public class DenseMixSearch {
 public static void main(String[] args) {
 int n=Integer.parseInt(args[0]),p=Integer.parseInt(args[1]);long first=Long.parseLong(args[2]),count=Long.parseLong(args[3]);
 SparsePoolSearch.n=n; Set<String> seen=new HashSet<>(); int tested=0,found=0;int[] hits=new int[5];
 for(long seed=first;seed<first+count;seed++){
   Generator g=new Generator(n,p,seed);
   for(int j=0;j<4;j++)g.mix();
   if(g.paths.size()!=p || g.paths.stream().anyMatch(x->x.size()<3))continue;
   int[] t=new int[n*n];Arrays.fill(t,-1);int sum=0;
   for(int c=0;c<p;c++){List<Integer>a=g.paths.get(c);t[a.get(0)]=t[a.get(a.size()-1)]=c;sum+=SparsePoolSearch.dist(a.get(0),a.get(a.size()-1));}
   if(100*(n*n-p-sum)<40*(n*n-p)||SparsePoolSearch.blankRectangle(t)*100<15*n*n)continue;
   if(!seen.add(SparsePoolSearch.geometry(g.paths)))continue;
   tested++;
   if(!g.solver.unique(t))continue;
   SparseSolver s=new SparseSolver(n,p,60000);
   if(!s.unique(t))continue;
   found++;
   SparseDifficulty d=SparseDifficulty.assess(n,t);int grade=d.grade(s.wrongTurns,p);
   System.out.printf("HIT %d %d %d seed=%d visits=%d wrong=%d detour=%d vacant=%d probe=%d/%d %s%n",n,p,grade,seed,s.visits,s.wrongTurns,d.detourPercent,d.vacantAreaPercent,d.probeCells,d.probePairs,SparsePoolSearch.encode(s.solution));
   if(grade>=3)hits[grade]++;
   if(hits[3]>=8&&hits[4]>=8)break;
 }
 System.out.println("DONE "+n+" "+p+" tested="+tested+" unique="+found+" Expert="+hits[3]+" Master="+hits[4]);
 }
}
