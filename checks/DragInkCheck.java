package app.superflow;

/** Tests the render-only catch-up without Android frame timing. */
public class DragInkCheck {
    public static void main(String[] args) {
        DragInk ink=new DragInk();
        assert ink.update(.619,true,true,false,.2,0)==.619;
        // Exact diagonal crossing commits two tiles when the finger moves .003.
        // The rendered prefix starts at the previous valid tip rather than
        // visibly jumping one cell along the orthogonal route.
        double initial=ink.update(1.621,true,true,true,.003,10);
        assert Math.abs(initial-.619)<.001 && ink.animating();
        double mid=ink.update(1.621,true,true,false,0,31);
        assert mid>initial && mid<1.621 && ink.animating();
        assert ink.update(1.621,true,true,false,0,52)==1.621 && !ink.animating();
        // Ordinary fast motion stays immediate, with no artificial trailing.
        assert ink.update(4,true,true,true,2,60)==4 && !ink.animating();
        // No delayed or stale pipe after a backtrack, route divergence or release.
        assert ink.update(2,true,true,false,.01,65)==2 && !ink.animating();
        assert ink.update(5,true,true,true,.01,70)==2 && ink.animating();
        assert ink.update(1,false,false,false,.01,75)==1 && !ink.animating();
        ink.reset();
        assert ink.update(0,true,false,false,0,80)==0 && !ink.animating();
        // A new meaningful finger movement cancels catch-up immediately.
        ink.update(1,true,true,false,.1,90);
        ink.update(3,true,true,true,.02,95);
        assert ink.animating();
        assert ink.update(3.8,true,true,true,.8,99)==3.8 && !ink.animating();
        System.out.println("Drag render catch-up checks passed");
    }
}
