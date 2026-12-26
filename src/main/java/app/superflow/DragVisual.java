package app.superflow;

import java.util.List;

/** Continuous non-persistent orthogonal tip; never edits committed pipe cells. */
final class DragVisual {
    private static final double MAX_TAIL = .5 + DragTracker.HYSTERESIS;
    private static final double BLOCKED_TAIL = .22;
    final int color;
    final float x, y;
    final boolean shortenHead;

    private DragVisual(int color, double x, double y, boolean shortenHead) {
        this.color = color; this.x = (float)x; this.y = (float)y; this.shortenHead = shortenHead;
    }

    static DragVisual at(Game game, double fingerX, double fingerY) {
        int color = game.dragColor();
        if (color < 0 || !Double.isFinite(fingerX) || !Double.isFinite(fingerY)) return null;
        List<Integer> path = game.paths.get(color);
        if (path.isEmpty()) return null;
        int n = game.puzzle.size, head = path.get(path.size() - 1);
        double cx = head % n + .5, cy = head / n + .5;
        double dx = DragTracker.project(fingerX,n)-cx, dy = DragTracker.project(fingerY,n)-cy;
        // Outward movement at a board edge shouldn't compete with movement along it.
        if ((head%n==0 && dx<0) || (head%n==n-1 && dx>0)) dx=0;
        if ((head/n==0 && dy<0) || (head/n==n-1 && dy>0)) dy=0;
        boolean near = Math.max(Math.abs(dx),Math.abs(dy)) <= 1.15;
        if (path.size()>1 && near) {
            int previous=path.get(path.size()-2);
            if(dx*(head%n-previous%n)<-.001) return corner(game,color,path,head,cx,cy,dx,dy,true,near);
            if(dy*(head/n-previous/n)<-.001) return corner(game,color,path,head,cx,cy,dx,dy,false,near);
        }
        boolean horizontal = game.gesture.visualHorizontal(dx,dy);
        DragVisual primary=along(game,color,path,head,cx,cy,dx,dy,horizontal,near,false);
        if(primary!=null) return primary;
        DragVisual secondary=along(game,color,path,head,cx,cy,dx,dy,!horizontal,near,false);
        DragVisual bump=along(game,color,path,head,cx,cy,dx,dy,horizontal,near,true);
        if(secondary==null)return bump;
        if(bump==null)return secondary;
        // Tiny sideways jitter next to a blocked pipe must not make the tip
        // shrink or switch axes. An intentional turn moves through the corner.
        if(!game.gesture.turningToward(!horizontal))return bump;
        double transverse=Math.abs(horizontal?dy:dx);
        double setback=Math.hypot(bump.x-cx,bump.y-cy);
        double progress=transverse-setback*Math.max(0,1-transverse/MAX_TAIL);
        if(progress<-.001){
            double d=Math.copySign(-progress,horizontal?dx:dy);
            return new DragVisual(color,cx+(horizontal?d:0),cy+(horizontal?0:d),false);
        }
        if(progress<=.001)return null;
        double turn=Math.copySign(progress,horizontal?dy:dx);
        return along(game,color,path,head,cx,cy,horizontal?0:turn,horizontal?turn:0,!horizontal,near,false);
    }

    private static DragVisual corner(Game game,int color,List<Integer> path,int head,
                                     double cx,double cy,double dx,double dy,boolean incomingHorizontal,boolean near) {
        double back=Math.abs(incomingHorizontal?dx:dy), transverse=incomingHorizontal?dy:dx;
        boolean turnHorizontal=!incomingHorizontal;
        int n=game.puzzle.size,row=head/n,col=head%n;
        if(turnHorizontal)col+=transverse>0?1:-1;else row+=transverse>0?1:-1;
        boolean turnAllowed=Math.abs(transverse)>.001 && row>=0&&col>=0&&row<n&&col<n
                && game.dragPreviewAllowed(row*n+col) && game.gesture.turningToward(turnHorizontal);
        if(!turnAllowed)return along(game,color,path,head,cx,cy,dx,dy,incomingHorizontal,near,false);
        // Consume the remaining incoming setback smoothly as the deliberate
        // turn grows. At zero progress the tip is exactly at the corner center.
        double turn=Math.abs(transverse);
        double progress=turn-back*Math.max(0,1-turn/MAX_TAIL);
        if(progress<-.001){
            double incoming=Math.copySign(-progress,incomingHorizontal?dx:dy);
            return along(game,color,path,head,cx,cy,incomingHorizontal?incoming:0,
                    incomingHorizontal?0:incoming,incomingHorizontal,near,false);
        }
        if(progress<=.001)return null;
        double outgoing=Math.copySign(progress,transverse);
        return along(game,color,path,head,cx,cy,turnHorizontal?outgoing:0,
                turnHorizontal?0:outgoing,turnHorizontal,near,false);
    }

    private static DragVisual along(Game game,int color,List<Integer> path,int head,
                                    double cx,double cy,double dx,double dy,boolean horizontal,
                                    boolean near,boolean blockedBump) {
        double delta=horizontal?dx:dy;
        if(Math.abs(delta)<.001)return null;
        int n=game.puzzle.size,row=head/n,col=head%n,step=delta>0?1:-1;
        if(horizontal)col+=step;else row+=step;
        if(row<0||col<0||row>=n||col>=n)return null;
        int toward=row*n+col;
        boolean shorten=path.size()>1 && path.get(path.size()-2)==toward;
        if(shorten && !near)return null;
        boolean legal=shorten||game.dragPreviewAllowed(toward);
        if(!legal && (!blockedBump||game.connected(color)||path.contains(toward)))return null;
        double limit=legal&&near?MAX_TAIL:BLOCKED_TAIL;
        if(legal&&near&&!shorten&&game.puzzle.terminal[toward]==color)
            delta=game.gesture.endpointLead(delta,horizontal?dy:dx,horizontal);
        delta=Math.max(-limit,Math.min(limit,delta));
        return new DragVisual(color,cx+(horizontal?delta:0),cy+(horizontal?0:delta),shorten);
    }
}
