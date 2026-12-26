package app.superflow;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.CornerPathEffect;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.List;

/** Local, non-playing puzzle editor. Model owns mutations and history. */
@android.annotation.SuppressLint("ViewConstructor") // Requires a live draft and host; programmatic only.
final class StudioEditor extends LinearLayout {
    interface Host {
        void editingStarted();
        void autosave(String title, StudioDraft draft);
        void validate(String title, StudioDraft draft);
        void testPlay(String title, StudioDraft draft);
        void save(String title, StudioDraft draft);
        void back();
    }

    static final int[] COLORS = {0xff0dc99a, 0xffff646e, 0xffffca45, 0xff636bff,
            0xffb280ff, 0xffb2ef43, 0xfff36cca, 0xff51d9ff, 0xffff903b, 0xffeaeef6};
    private static final String[] NAMES = {"Teal", "Coral", "Yellow", "Indigo", "Purple",
            "Lime", "Pink", "Cyan", "Orange", "White"};
    private static final int INK=0xff101319, SURFACE=0xff222831, WHITE=0xffeaeef6,
            MUTED=0xffa5adbb, ACCENT=COLORS[0];
    private final StudioDraft draft;
    private final Host host;
    private final EditText title;
    private final TextView status, validation;
    private final Button undo, redo, clearColor;
    private final Button[] palette;
    private final EditorBoard board;
    private int selected=0;

    StudioEditor(Context context, String name, StudioDraft draft, String validationText, Host host) {
        super(context);
        this.draft=draft;
        this.host=host;
        setOrientation(VERTICAL);
        setBackgroundColor(INK);
        setFocusableInTouchMode(true);
        LinearLayout header=row();
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(12),dp(4),dp(12),dp(4));
        addView(header,new LayoutParams(-1,dp(56)));
        Button back=button("‹ Back",false,host::back);
        header.addView(back,new LayoutParams(-2,-1));
        TextView heading=text("Level editor",22,WHITE);
        heading.setTypeface(Typeface.DEFAULT_BOLD);
        heading.setPadding(dp(12),0,0,0);
        header.addView(heading,new LayoutParams(0,-2,1));

        ScrollView scroll=new ScrollView(context);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        addView(scroll,new LayoutParams(-1,0,1));
        LinearLayout content=new LinearLayout(context);
        content.setOrientation(VERTICAL);
        content.setPadding(dp(16),dp(8),dp(16),dp(16));
        scroll.addView(content,new ScrollView.LayoutParams(-1,-2));

        title=new EditText(context);
        title.setSingleLine(true);
        title.setImeOptions(EditorInfo.IME_ACTION_DONE);
        title.setFilters(new InputFilter[]{new InputFilter.LengthFilter(80)});
        title.setTextColor(WHITE);
        title.setHintTextColor(MUTED);
        title.setTextSize(18);
        title.setHint("Level name");
        title.setContentDescription("Level name");
        title.setBackground(panel(SURFACE,12));
        title.setPadding(dp(12),0,dp(12),0);
        title.setText(name==null?"":name);
        content.addView(title,new LayoutParams(-1,dp(50)));

        TextView caption=text(draft.size+" × "+draft.size+" · "+draft.paths.size()+" pairs · "+
                (draft.drawMode?"Draw paths":"Place dots"),14,MUTED);
        caption.setPadding(0,dp(12),0,dp(4));
        content.addView(caption);
        TextView instructions=text(draft.drawMode?
                "Choose a color, then draw a route. Start on an existing route to retrace it. Fill every cell.":
                "Choose a color and tap two cells. Drag one of its dots to move it, or tap it to remove.",13,MUTED);
        content.addView(instructions);
        if (validationText != null && !validationText.startsWith("Draft")) {
            TextView notice = text("Board edits autosave as a draft; save again to make them playable. Changed endpoints start a new progress revision.",12,MUTED);
            notice.setPadding(0,dp(4),0,0);
            content.addView(notice);
        }
        palette=new Button[draft.paths.size()];
        for(int start=0;start<palette.length;start+=5){
            LinearLayout colors=row();
            colors.setPadding(0,dp(6),0,0);
            content.addView(colors,new LayoutParams(-1,dp(48)));
            int count=Math.min(5,palette.length-start);
            for(int j=0;j<count;j++){
                int color=start+j;
                Button swatch=button(Integer.toString(color+1),false,()->select(color));
                swatch.setTextColor(INK);
                palette[color]=swatch;
                LayoutParams item=new LayoutParams(0,-1,1);
                if(j>0)item.leftMargin=dp(6);
                colors.addView(swatch,item);
            }
            for(int j=count;j<5;j++) colors.addView(new View(context),new LayoutParams(0,-1,1));
        }
        board=new EditorBoard(context);
        LayoutParams boardParams=new LayoutParams(-1,-2);
        boardParams.topMargin=dp(12);
        boardParams.gravity=Gravity.CENTER_HORIZONTAL;
        content.addView(board,boardParams);
        status=text("",14,WHITE);
        status.setPadding(0,dp(8),0,dp(4));
        content.addView(status);

        LinearLayout edit=row();
        content.addView(edit,new LayoutParams(-1,dp(50)));
        undo=button("Undo",false,()->mutate(()->draft.undo()));
        redo=button("Redo",false,()->mutate(()->draft.redo()));
        addAction(edit,undo,false);
        addAction(edit,redo,true);
        LinearLayout erase=row();
        content.addView(erase,new LayoutParams(-1,dp(50)));
        clearColor=button("Clear color",false,()->mutate(()->draft.clearColor(selected)));
        addAction(erase,clearColor,false);
        Button clear=button("Clear all",false,()->new AlertDialog.Builder(getContext(),android.R.style.Theme_Material_Dialog_Alert)
                .setTitle("Clear the board?").setMessage("You can undo this clear even after reopening the editor, until you make another board edit.")
                .setNegativeButton("Cancel",null)
                .setPositiveButton("Clear",(dialog,which)->mutate(draft::clear)).show());
        addAction(erase,clear,true);
        validation=text(validationText==null||validationText.isEmpty()?"Not validated yet":validationText,14,MUTED);
        validation.setPadding(0,dp(12),0,dp(6));
        validation.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        content.addView(validation);
        LinearLayout actions=row();
        content.addView(actions,new LayoutParams(-1,dp(50)));
        addAction(actions,button("Validate",false,()->host.validate(name(),draft.copy())),false);
        addAction(actions,button("Test play",false,()->host.testPlay(name(),draft.copy())),true);
        Button save=button("Save level",true,()->host.save(name(),draft.copy()));
        LayoutParams saveParams=new LayoutParams(-1,dp(50));
        saveParams.topMargin=dp(6);
        content.addView(save,saveParams);

        title.addTextChangedListener(new TextWatcher(){
            @Override public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            @Override public void onTextChanged(CharSequence s,int start,int before,int count){}
            @Override public void afterTextChanged(Editable e){host.autosave(name(),draft.copy());}
        });
        title.setOnEditorActionListener((v,action,event)->{
            if(action!=EditorInfo.IME_ACTION_DONE)return false;
            title.clearFocus();
            android.view.inputmethod.InputMethodManager ime=(android.view.inputmethod.InputMethodManager)
                    getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
            if(ime!=null)ime.hideSoftInputFromWindow(title.getWindowToken(),0);
            return true;
        });
        refresh();
        requestFocus();
    }

    private String name(){return title.getText().toString();}
    void setValidationText(String value){validation.setText(value==null||value.isEmpty()?"Not validated yet":value);}
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private LinearLayout row(){LinearLayout r=new LinearLayout(getContext());r.setOrientation(HORIZONTAL);return r;}
    private TextView text(String value,int size,int color){
        TextView t=new TextView(getContext());t.setText(value);t.setTextSize(size);t.setTextColor(color);return t;
    }
    private GradientDrawable panel(int color,float radius){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;
    }
    private Button button(String label,boolean primary,Runnable action){
        Button b=new Button(getContext());b.setText(label);b.setTextSize(14);b.setAllCaps(false);
        b.setMinHeight(0);b.setMinimumHeight(0);b.setMinWidth(0);b.setMinimumWidth(0);
        b.setPadding(dp(7),0,dp(7),0);b.setTextColor(primary?INK:WHITE);
        b.setBackground(panel(primary?ACCENT:SURFACE,12));b.setOnClickListener(v->action.run());
        return b;
    }
    private void addAction(LinearLayout row,Button button,boolean gap){
        LayoutParams p=new LayoutParams(0,dp(44),1);
        if(gap)p.leftMargin=dp(6);
        row.addView(button,p);
    }
    private void select(int color){selected=color;refresh();}
    private void mutate(Runnable mutation){
        StudioDraft before=draft.copy();
        mutation.run();
        edited(before);
    }
    private void edited(StudioDraft before){
        if(!before.paths.equals(draft.paths)){
            setValidationText("Board changed · validate again");
            host.autosave(name(),draft.copy());
        }
        refresh();
    }
    private void refresh(){
        int counts=0;
        for(int color=0;color<palette.length;color++){
            List<Integer> path=draft.paths.get(color);
            if(path.size()>=2)counts++;
            GradientDrawable bg=panel(COLORS[color],10);
            if(color==selected)bg.setStroke(dp(3),WHITE);
            palette[color].setBackground(bg);
            palette[color].setAlpha(color==selected?1f:.77f);
            palette[color].setSelected(color==selected);
            palette[color].setContentDescription(NAMES[color]+", "+(color==selected?"selected, ":"")+
                    (draft.drawMode?path.size()+" cells":path.size()+" dots"));
        }
        status.setText(draft.drawMode?draft.filled()+" / "+(draft.size*draft.size)+" cells · "+
                counts+" / "+palette.length+" routes":counts+" / "+palette.length+" pairs placed");
        undo.setEnabled(draft.canUndo());undo.setAlpha(undo.isEnabled()?1f:.4f);
        redo.setEnabled(draft.canRedo());redo.setAlpha(redo.isEnabled()?1f:.4f);
        clearColor.setEnabled(!draft.paths.get(selected).isEmpty());
        clearColor.setAlpha(clearColor.isEnabled()?1f:.4f);
        board.invalidate();
    }

    private final class EditorBoard extends View {
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path=new Path();
        private CornerPathEffect corners;
        private float unit,left,top,lastX,lastY;
        private int pointer=-1,down=-1;
        private boolean moved;
        private StudioDraft before;
        EditorBoard(Context context){
            super(context);
            setContentDescription(draft.drawMode?"Draw puzzle routes on grid":"Place puzzle dots on grid");
            setClickable(true);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
        }
        @Override protected void onMeasure(int widthSpec,int heightSpec){
            int width=MeasureSpec.getSize(widthSpec);
            int side=Math.min(width,dp(500));
            setMeasuredDimension(resolveSize(side,widthSpec),resolveSize(side,heightSpec));
        }
        @Override protected void onSizeChanged(int w,int h,int oldw,int oldh){
            unit=Math.min(w,h)/(float)draft.size;
            left=(w-unit*draft.size)/2;
            top=(h-unit*draft.size)/2;
            corners=unit>0?new CornerPathEffect(unit*.12f):null;
        }
        float x(int cell){return left+unit*(cell%draft.size+.5f);}
        float y(int cell){return top+unit*(cell/draft.size+.5f);}
        @Override protected void onDraw(Canvas canvas){
            if(unit<=0)return;
            int size=draft.size;
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(SURFACE);
            for(int cell=0;cell<size*size;cell++){
                float r=unit*.483f,cx=x(cell),cy=y(cell);
                canvas.drawRoundRect(cx-r,cy-r,cx+r,cy+r,unit*.08f,unit*.08f,paint);
            }
            if(pointer>=0 && draft.drawMode){
                paint.setColor(COLORS[selected]);paint.setAlpha(48);
                float radius=unit*.36f;
                float px=Math.max(left+radius,Math.min(left+unit*size-radius,lastX));
                float py=Math.max(top+radius,Math.min(top+unit*size-radius,lastY));
                canvas.drawCircle(px,py,radius,paint);paint.setAlpha(255);
            }
            for(int color=0;color<draft.paths.size();color++){
                List<Integer> cells=draft.paths.get(color);
                if(cells.isEmpty())continue;
                paint.setColor(COLORS[color]);
                if(draft.drawMode&&cells.size()>1){
                    path.rewind();path.moveTo(x(cells.get(0)),y(cells.get(0)));
                    for(int i=1;i<cells.size();i++)path.lineTo(x(cells.get(i)),y(cells.get(i)));
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setPathEffect(corners);
                    paint.setStrokeWidth(unit*.24f);
                    canvas.drawPath(path,paint);
                    paint.setPathEffect(null);
                    paint.setStyle(Paint.Style.FILL);
                }
                dot(canvas,cells.get(0),color);
                if(cells.size()>1)dot(canvas,cells.get(cells.size()-1),color);
            }
        }
        void dot(Canvas canvas,int cell,int color){
            paint.setColor(COLORS[color]);paint.setStyle(Paint.Style.FILL);
            canvas.drawCircle(x(cell),y(cell),unit*.31f,paint);
            paint.setColor(INK);paint.setTypeface(Typeface.DEFAULT_BOLD);
            paint.setTextSize(unit*.28f);paint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(Integer.toString(color+1),x(cell),y(cell)-(paint.ascent()+paint.descent())/2,paint);
        }
        int cellAt(float px,float py){
            if(unit<=0)return -1;
            int col=(int)Math.floor((px-left)/unit),row=(int)Math.floor((py-top)/unit);
            return col<0||row<0||col>=draft.size||row>=draft.size?-1:row*draft.size+col;
        }
        double clamp(double v){return Math.max(0,Math.min(Math.nextDown((double)draft.size),v));}
        /** Traverse every orthogonal boundary; choose horizontal first at exact corners. */
        void trace(float px,float py){
            if(unit<=0)return;
            double x=clamp((lastX-left)/unit),y=clamp((lastY-top)/unit);
            double xx=clamp((px-left)/unit),yy=clamp((py-top)/unit);
            int col=(int)x,row=(int)y,targetCol=(int)xx,targetRow=(int)yy,n=draft.size;
            double dx=xx-x,dy=yy-y;
            int sx=Double.compare(dx,0),sy=Double.compare(dy,0);
            for(int step=0;step<2*n && (col!=targetCol||row!=targetRow);step++){
                double tx=col==targetCol?Double.POSITIVE_INFINITY:((sx>0?col+1:col)-x)/dx;
                double ty=row==targetRow?Double.POSITIVE_INFINITY:((sy>0?row+1:row)-y)/dy;
                if(tx<=ty)col+=sx;else row+=sy;
                draft.dragStroke(row*n+col);
            }
            lastX=px;lastY=py;
        }
        void finish(boolean cancel,int cell){
            if(pointer<0)return;
            if(draft.drawMode)draft.endStroke(cancel);
            else if(!cancel){
                if(!moved&&cell==down)draft.placeDot(selected,cell);
                else if(moved&&cell>=0&&cell!=down)draft.moveDot(selected,down,cell);
            }
            pointer=-1;
            if(getParent()!=null)getParent().requestDisallowInterceptTouchEvent(false);
            StudioDraft snapshot=before;before=null;
            if(snapshot!=null)edited(snapshot);else refresh();
        }
        @Override public boolean performClick(){super.performClick();return true;}
        @Override public boolean onTouchEvent(MotionEvent event){
            int action=event.getActionMasked();
            if(action==MotionEvent.ACTION_DOWN){
                int cell=cellAt(event.getX(),event.getY());
                if(cell<0)return false;
                getParent().requestDisallowInterceptTouchEvent(true);
                pointer=event.getPointerId(0);down=cell;moved=false;
                lastX=event.getX();lastY=event.getY();
                before=draft.copy();
                host.editingStarted();
                if(draft.drawMode)draft.beginStroke(selected,cell);
                invalidate();
                return true;
            }
            if(pointer<0)return true;
            if(action==MotionEvent.ACTION_CANCEL||action==MotionEvent.ACTION_POINTER_DOWN){
                finish(true,-1);return true;
            }
            if(action==MotionEvent.ACTION_MOVE||action==MotionEvent.ACTION_UP){
                int index=event.findPointerIndex(pointer);
                if(index<0){finish(true,-1);return true;}
                float px=event.getX(index),py=event.getY(index);
                if(draft.drawMode){
                    for(int i=0;i<event.getHistorySize();i++)
                        trace(event.getHistoricalX(index,i),event.getHistoricalY(index,i));
                    trace(px,py);
                }else if(cellAt(px,py)!=down)moved=true;
                if(action==MotionEvent.ACTION_UP){
                    finish(false,cellAt(px,py));
                    performClick();
                } else invalidate();
            }
            return true;
        }
        @Override protected void onDetachedFromWindow(){
            if(pointer>=0)finish(true,-1);
            super.onDetachedFromWindow();
        }
    }
}
