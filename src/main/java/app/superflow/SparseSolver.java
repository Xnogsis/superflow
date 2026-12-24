package app.superflow;

import java.util.*;
import java.util.concurrent.CancellationException;

/** Exact bounded full-cover Numberlink solver: edges, not shortest paths. */
final class SparseSolver {
    static final int DEFAULT_LIMIT = 60_000;
    final int size, pairs, area, nodeLimit;
    private final int[] a, b, degree;
    private final int[][] edges, endpoints;
    private int[] terminal;
    private final int[] parent, rank, color, endCount, seen, queue;
    private final int[] time, low, mask, balance, regionEnds;
    private final byte[] cutDecisions;
    private int stamp, clock;
    private boolean cutInvalid;
    int work, visits, solutions, wrongTurns;
    boolean timedOut;
    List<List<Integer>> solution = Collections.emptyList();

    SparseSolver(int size, int pairs) { this(size, pairs, DEFAULT_LIMIT); }
    SparseSolver(int size, int pairs, int nodeLimit) {
        if (size < 2 || size > 10 || pairs < 1 || pairs > 30 || pairs * 2 > size * size || nodeLimit < 1)
            throw new IllegalArgumentException();
        this.size=size; this.pairs=pairs; this.nodeLimit=nodeLimit; area=size*size;
        int nEdges=2*size*(size-1);
        a=new int[nEdges]; b=new int[nEdges]; degree=new int[area]; edges=new int[area][4];
        endpoints=new int[pairs][2]; parent=new int[area]; rank=new int[area]; color=new int[area];
        endCount=new int[area]; seen=new int[area]; queue=new int[area];
        time=new int[area]; low=new int[area]; mask=new int[area]; balance=new int[area]; regionEnds=new int[area];
        cutDecisions=new byte[nEdges];
        for (int cell=0,e=0;cell<area;cell++) {
            if (cell%size+1<size) { a[e]=cell; b[e]=cell+1; edges[cell][degree[cell]++]=e; edges[cell+1][degree[cell+1]++]=e++; }
            if (cell/size+1<size) { a[e]=cell; b[e]=cell+size; edges[cell][degree[cell]++]=e; edges[cell+size][degree[cell+size]++]=e++; }
        }
    }

    boolean unique(int[] terminals) {
        if (terminals.length!=area) throw new IllegalArgumentException("Invalid endpoint grid");
        terminal=terminals.clone();
        for (int[] ends:endpoints) Arrays.fill(ends,-1);
        for (int cell=0;cell<area;cell++) {
            int c=terminal[cell]; if (c==-1) continue;
            if (c<0 || c>=pairs || endpoints[c][1]>=0) throw new IllegalArgumentException("Invalid color endpoints");
            endpoints[c][endpoints[c][0]<0?0:1]=cell;
        }
        for (int[] ends:endpoints) if (ends[1]<0) throw new IllegalArgumentException("Missing endpoint");
        visits=solutions=wrongTurns=0; timedOut=false; solution=Collections.emptyList();
        search(new byte[a.length]);
        return !timedOut && solutions==1;
    }

    private int other(int edge,int cell) { return a[edge]==cell?b[edge]:a[edge]; }
    private int required(int cell) { return terminal[cell]<0?2:1; }
    private int find(int x) { while(parent[x]!=x) { parent[x]=parent[parent[x]]; x=parent[x]; } return x; }
    private boolean canJoin(int edge) {
        int x=find(a[edge]),y=find(b[edge]);
        return x!=y && endCount[x]<2 && endCount[y]<2 && (color[x]<0 || color[y]<0 || color[x]==color[y]);
    }
    private boolean join(int edge) {
        if(!canJoin(edge)) return false;
        int x=find(a[edge]),y=find(b[edge]);
        if(rank[x]<rank[y]) { int z=x;x=y;y=z; }
        parent[y]=x; if(rank[x]==rank[y])rank[x]++;
        if(color[x]<0)color[x]=color[y]; endCount[x]+=endCount[y];
        return true;
    }

    // -1 forbidden, 0 unknown, 1 required. Rebuild required-edge components after cuts.
    private boolean propagate(byte[] state) {
        while(true) {
            for(int cell=0;cell<area;cell++) { parent[cell]=cell; rank[cell]=0; color[cell]=terminal[cell]; endCount[cell]=terminal[cell]<0?0:1; }
            for(int e=0;e<state.length;e++) if(state[e]==1 && !join(e))return false;
            boolean changed;
            do {
                changed=false;
                for(int e=0;e<state.length;e++) if(state[e]==0 && !canJoin(e)) { state[e]=-1; changed=true; }
                for(int cell=0;cell<area;cell++) {
                    int fixed=0,unknown=0,need=required(cell);
                    for(int i=0;i<degree[cell];i++) { byte value=state[edges[cell][i]]; if(value==1)fixed++; if(value==0)unknown++; }
                    if(fixed>need || fixed+unknown<need)return false;
                    if(unknown==0)continue;
                    int decision=fixed==need?-1:fixed+unknown==need?1:0;
                    if(decision==0)continue;
                    for(int i=0;i<degree[cell];i++) {
                        int e=edges[cell][i]; if(state[e]!=0)continue;
                        if(decision==1 && !join(e))return false;
                        state[e]=(byte)decision; changed=true;
                    }
                }
            } while(changed);
            int cuts=cuts(state);
            if(cuts<0)return false;
            if(cuts>0)continue;
            return reachablePairs(state);
        }
    }

    // Potential regions include every not-forbidden edge. Each disconnected region
    // must contain whole matching pairs and equal total degree on the two grid parities.
    // Bridges give a stronger exact cut: at most one color can cross; the crossing
    // edge is required iff exactly one pair is split. Degree parity fixes its value too.
    private int cuts(byte[] state) {
        Arrays.fill(time,0); Arrays.fill(cutDecisions,(byte)0); clock=0; cutInvalid=false;
        for(int cell=0;cell<area;cell++) if(time[cell]==0) {
            region(state,cell,-1);
            if(cutInvalid || mask[cell]!=0 || regionEnds[cell]==0 || balance[cell]!=0)return -1;
        }
        int changed=0;
        for(int e=0;e<state.length;e++)if(cutDecisions[e]!=0 && state[e]==0){state[e]=cutDecisions[e];changed++;}
        return changed;
    }
    private int sign(int cell) { return ((cell/size+cell%size)&1)==0?1:-1; }
    private void region(byte[] state,int u,int incoming) {
        time[u]=low[u]=++clock;
        mask[u]=terminal[u]<0?0:1<<terminal[u];
        balance[u]=sign(u)*required(u); regionEnds[u]=terminal[u]<0?0:1;
        for(int i=0;i<degree[u];i++) {
            int e=edges[u][i]; if(e==incoming || state[e]<0)continue;
            int v=other(e,u);
            if(time[v]==0) {
                region(state,v,e); if(cutInvalid)return;
                low[u]=Math.min(low[u],low[v]); mask[u]^=mask[v]; balance[u]+=balance[v]; regionEnds[u]+=regionEnds[v];
                if(low[v]>time[u]) {
                    int split=Integer.bitCount(mask[v]);
                    int decision=split==1?1:-1;
                    if(split>1 || regionEnds[v]==0 || balance[v]!=(decision==1?sign(v):0)
                            || (state[e]!=0 && state[e]!=decision)) { cutInvalid=true;return; }
                    if(state[e]==0)cutDecisions[e]=(byte)decision;
                }
            } else low[u]=Math.min(low[u],time[v]);
        }
    }

    // Every unfinished color must still connect through edges that are possible
    // and components without foreign terminals. This is necessary, not sufficient.
    private boolean reachablePairs(byte[] state) {
        for(int c=0;c<pairs;c++) {
            int start=endpoints[c][0],goal=endpoints[c][1];
            if(find(start)==find(goal))continue;
            int mark=++stamp,count=1; queue[0]=start; seen[start]=mark;
            boolean reached=false;
            for(int i=0;i<count && !reached;i++) {
                int u=queue[i];
                for(int j=0;j<degree[u];j++) {
                    int e=edges[u][j]; if(state[e]<0)continue;
                    int v=other(e,u),root=find(v);
                    if(seen[v]==mark || (color[root]>=0 && color[root]!=c))continue;
                    if(v==goal){reached=true;break;}
                    seen[v]=mark;queue[count++]=v;
                }
            }
            if(!reached)return false;
        }
        return true;
    }

    private void search(byte[] state) {
        if(solutions>=2 || timedOut)return;
        if(Thread.currentThread().isInterrupted())throw new CancellationException();
        if(visits>=nodeLimit){timedOut=true;return;}
        visits++;work++;
        if(!propagate(state))return;
        int selected=-1,best=7,selectedNeed=0,bestColor=-1;
        for(int cell=0;cell<area;cell++) {
            int fixed=0,unknown=0;
            for(int i=0;i<degree[cell];i++){byte value=state[edges[cell][i]];if(value==1)fixed++;if(value==0)unknown++;}
            if(unknown==0)continue;
            int need=required(cell)-fixed;
            int alternatives=(need==1 || need==unknown-1)?unknown:6;
            int hasColor=color[find(cell)]>=0?1:0;
            if(alternatives<best || (alternatives==best && hasColor>bestColor)){
                selected=cell;selectedNeed=need;best=alternatives;bestColor=hasColor;
            }
        }
        if(selected<0) {
            solutions++;
            if(solutions==1)solution=extract(state);
            return;
        }
        int[] undecided=new int[4];int count=0;
        for(int i=0;i<degree[selected];i++){int e=edges[selected][i];if(state[e]==0)undecided[count++]=e;}
        // Branch on complete degree choices; branches partition the remaining solution space.
        for(int bits=1;bits<(1<<count)-1;bits++) {
            if(Integer.bitCount(bits)!=selectedNeed)continue;
            byte[] child=state.clone();
            for(int i=0;i<count;i++)child[undecided[i]]=(byte)((bits&(1<<i))!=0?1:-1);
            int found=solutions;search(child);
            if(solutions>=2 || timedOut)return;
            if(solutions==found)wrongTurns++;
        }
    }

    // With every edge decided and degrees valid, acyclic components are disjoint
    // paths with exactly two matching terminal endpoints; all cells have degree 1/2.
    private List<List<Integer>> extract(byte[] state) {
        List<List<Integer>> result=new ArrayList<>();
        for(int c=0;c<pairs;c++) {
            List<Integer> route=new ArrayList<>();int last=-1,cell=endpoints[c][0];
            while(true){route.add(cell);if(cell==endpoints[c][1])break;
                int next=-1;for(int i=0;i<degree[cell];i++){int e=edges[cell][i];if(state[e]==1 && other(e,cell)!=last){next=other(e,cell);break;}}
                if(next<0 || route.size()>area)throw new IllegalStateException("Invalid certified route");
                last=cell;cell=next;
            }
            result.add(route);
        }
        return result;
    }
}
