package app.superflow;
import java.util.*;
public class NeighborSearch {
 static List<List<Integer>> decode(int n,String encoded){List<List<Integer>> paths=new ArrayList<>();for(String route:encoded.split(";")){String[] parts=route.split(":",2);int cell=Integer.parseInt(parts[0]);List<Integer>path=new ArrayList<>();path.add(cell);for(char m:parts[1].toCharArray()){cell+=m=='L'?-1:m=='R'?1:m=='U'?-n:n;path.add(cell);}paths.add(path);}return paths;}
 static int distance(int n,int a,int b){return Math.abs(a/n-b/n)+Math.abs(a%n-b%n);}
 static void mutate(int n,List<List<Integer>> paths,Random r){
   List<Integer>a=paths.get(r.nextInt(paths.size()));if(r.nextBoolean())Collections.reverse(a);int x=a.get(a.size()-1);
   int[] neighbors=new int[4];int count=0;if(x%n>0)neighbors[count++]=x-1;if(x%n<n-1)neighbors[count++]=x+1;if(x>=n)neighbors[count++]=x-n;if(x<n*n-n)neighbors[count++]=x+n;
   int y=neighbors[r.nextInt(count)];List<Integer>b=null;for(List<Integer> route:paths)if(route.contains(y)){b=route;break;}
   if(a==b){int j=a.indexOf(y);if(j<a.size()-2)Collections.reverse(a.subList(j+1,a.size()));}
   else{if(r.nextBoolean())Collections.reverse(b);int j=b.indexOf(y);if(j>=3){a.addAll(b.subList(j,b.size()));b.subList(j,b.size()).clear();}}
 }
 public static void main(String[] args){
   int n=Integer.parseInt(args[0]), p=Integer.parseInt(args[1]);long seed=Long.parseLong(args[2]);int tries=Integer.parseInt(args[3]);
   Random r=new Random(seed);SparsePoolSearch.n=n;
   ArrayList<List<List<Integer>>> bases=new ArrayList<>();for(int i=4;i<args.length;i++)bases.add(decode(n,args[i]));
   Set<String> seen=new HashSet<>(); int[] hits=new int[5];int tested=0;
   for(int i=0;i<tries;i++){
     List<List<Integer>> base=bases.get(r.nextInt(bases.size()));List<List<Integer>> paths=new ArrayList<>();for(List<Integer> a:base)paths.add(new ArrayList<>(a));
     int step=1+r.nextInt(8);for(int j=0;j<step;j++)mutate(n,paths,r);
     if(!seen.add(SparsePoolSearch.geometry(paths)))continue;
     int[] t=new int[n*n];Arrays.fill(t,-1);int sum=0;
     for(int c=0;c<p;c++){List<Integer>a=paths.get(c);t[a.get(0)]=t[a.get(a.size()-1)]=c;sum+=distance(n,a.get(0),a.get(a.size()-1));}
     if(100*(n*n-p-sum)<40*(n*n-p)||SparsePoolSearch.blankRectangle(t)*100<15*n*n)continue;
     tested++;SparseSolver s=new SparseSolver(n,p,30000);
     if(!s.unique(t))continue;
     SparseDifficulty d=SparseDifficulty.assess(n,t);int grade=d.grade(s.wrongTurns,p);
     System.out.printf("HIT %d %d %d seed=%d visits=%d wrong=%d detour=%d vacant=%d probe=%d/%d %s%n",n,p,grade,i,s.visits,s.wrongTurns,d.detourPercent,d.vacantAreaPercent,d.probeCells,d.probePairs,SparsePoolSearch.encode(s.solution));
     if(grade>=3){hits[grade]++;if(bases.size()<100)bases.add(s.solution);}
     if(hits[3]>=12&&hits[4]>=12)break;
   }
   System.out.println("DONE "+n+" "+p+" tested="+tested+" Expert="+hits[3]+" Master="+hits[4]);
 }
}
