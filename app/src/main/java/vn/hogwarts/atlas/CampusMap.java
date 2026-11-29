package vn.hogwarts.atlas;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.animation.DecelerateInterpolator;

public final class CampusMap extends View {
    interface Listener { void onRoom(Campus.Room room); }

    final MapCamera camera = new MapCamera();
    private AtlasState state;
    private Listener listener;
    private AtlasPainter painter;
    private final int slop;
    private ValueAnimator animation;
    private int pointerA = -1, pointerB = -1;
    private float lastX, lastY, span, downX, downY;
    private boolean dragged, usedMultiple;
    private Campus.Room focused;
    private boolean showStaircase;
    private long locateStart, patrolElapsed, lastPatrolFrame;
    private boolean patrolFramePending;
    private final Runnable patrolTick=()->{
        patrolFramePending=false;
        invalidate();
    };
    private void pausePatrol(){
        if(patrolFramePending)removeCallbacks(patrolTick);
        patrolFramePending=false;
        lastPatrolFrame=0;
    }
    private float[] pendingPose,animationTarget;
    private ValueAnimator foldAnimation;
    private float coverAmount;
    private int displayedSlot, oldSlot;
    private long slotChanged;
    private Campus.Room labeledRoom;
    private String labelText;
    void showSelection(Campus.Room room){
        painter.invalidatePlan();
        if(focused!=null && !state.selected.contains(focused.id)){
            stopLocate();
            cancelAnimation();
            clearFocusRing();
        }
        labeledRoom=room;
        labelText=room==null ? "" : room.id+" · "+Campus.STATES[state.status(room,state.slot)];
        if(displayedSlot!=state.slot){
            oldSlot=displayedSlot;displayedSlot=state.slot;
            slotChanged=android.os.SystemClock.uptimeMillis();
        }
        invalidate();
    }
    boolean folded;
    int openMask;
    private final float[] leafAmount=new float[6];
    private final ValueAnimator[] leafMotion=new ValueAnimator[6];
    private Campus.Wing grip;
    private boolean turning;
    private float initialLeaf;
    private Runnable pendingLocate;

    void restoreLeaves(int mask){
        openMask=mask & Campus.ALL_LEAVES;
        for(Campus.Wing wing:state.campus.wings){
            if(leafMotion[wing.index]!=null)leafMotion[wing.index].cancel();
            leafAmount[wing.index]=isOpen(wing)?1:0;
        }
        invalidate();
    }
    boolean isOpen(Campus.Wing w){return (openMask&w.bit())!=0;}
    void setLeaf(Campus.Wing w,boolean open){
        if(open)openMask|=w.bit();else openMask&=~w.bit();
        if(!open && focused!=null && focused.wing==w){
            stopLocate();
            cancelAnimation();
            clearFocusRing();
        }
        int i=w.index;
        if(leafMotion[i]!=null)leafMotion[i].cancel();
        float target=open?1:0;
        if(leafAmount[i]==target)return;
        ValueAnimator motion=ValueAnimator.ofFloat(leafAmount[i],target);leafMotion[i]=motion;
        motion.setDuration((long)(140+270*Math.abs(target-leafAmount[i])));
        motion.setInterpolator(new DecelerateInterpolator());
        motion.addUpdateListener(v->{leafAmount[i]=(float)v.getAnimatedValue();invalidate();});
        motion.start();
    }
    void spread(){
        if(folded)fold(false,true);
        for(Campus.Wing w:state.campus.wings)setLeaf(w,true);
        resetView();
    }
    private void stopLocate(){
        if(pendingLocate!=null)removeCallbacks(pendingLocate);
        pendingLocate=null;
    }
    void fold(boolean closed, boolean animate){
        if(closed){stopLocate();cancelAnimation();}
        folded=closed;
        if(foldAnimation!=null)foldAnimation.cancel();
        float target=closed?1:0;
        if(!animate){coverAmount=target;invalidate();return;}
        foldAnimation=ValueAnimator.ofFloat(coverAmount,target);
        foldAnimation.setDuration(closed ? 480 : 960);
        foldAnimation.addUpdateListener(a->{coverAmount=(float)a.getAnimatedValue();invalidate();});
        foldAnimation.start();
    }
    void trail(Campus.Room room){
        showStaircase=false;
        focused=room;locateStart=android.os.SystemClock.uptimeMillis();invalidate();
    }

    public CampusMap(Context context, AttributeSet attrs) {
        super(context, attrs);
        slop = ViewConfiguration.get(context).getScaledTouchSlop();
        setBackgroundColor(AtlasPainter.PAPER);
        setContentDescription("Bản đồ Hogwarts. Chạm một ô để chọn phòng. Dùng hai ngón tay để thu phóng. Có thể tìm phòng trong danh mục.");
    }

    void bind(AtlasState state, AtlasPainter painter, Listener listener) {
        this.state = state;
        this.painter = painter;
        this.listener = listener;
        displayedSlot = oldSlot = state.slot;
        setClickable(true);
        invalidate();
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        if(pendingPose==null && animation!=null && animation.isRunning())pendingPose=animationTarget;
        cancelAnimation();
        camera.resize(w, h);
        if (pendingPose != null && w > 0 && h > 0) {
            camera.center(pendingPose[0], pendingPose[1], pendingPose[2]);
            pendingPose = null;
        }
    }

    float[] savePose(){
        if(pendingPose!=null)return pendingPose;
        if(pendingLocate!=null && focused!=null)return new float[]{arrivalZoom(focused),focused.cx(),focused.cy()};
        if(animation!=null && animation.isRunning())return animationTarget;
        return currentPose();
    }
    private float[] currentPose() {
        return new float[]{camera.zoom, camera.worldX(getWidth() / 2f), camera.worldY(getHeight() / 2f)};
    }

    void restorePose(float[] pose) {
        if (pose == null || pose.length != 3) return;
        if (getWidth() == 0) pendingPose = pose;
        else camera.center(pose[0], pose[1], pose[2]);
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (state == null) return;
        if(coverAmount==1){
            pausePatrol();
            painter.leaves(canvas,getWidth(),getHeight(),coverAmount);
            return;
        }
        canvas.save();
        canvas.translate(camera.tx, camera.ty);
        canvas.scale(camera.scale(), camera.scale());
        long now = android.os.SystemClock.uptimeMillis();
        boolean dungeon=focused!=null && focused.wing.index==Campus.DUNGEON;
        float trail = Math.min(1, (now - locateStart) / (showStaircase?2100f:dungeon?1450f:700f));
        float phase=Math.max(0,Math.min(1,(now-slotChanged-260)/540f));
        boolean moving=(pointerA!=-1 && (dragged || usedMultiple)) || (animation!=null && animation.isRunning());
        painter.drawPlan(canvas,state,camera.zoom,camera.scale(),leafAmount,openMask,oldSlot,phase,moving);
        if(focused!=null && leafAmount[focused.wing.index]>.95f)
            painter.footprints(canvas,focused,trail,showStaircase);
        if(coverAmount==0 && state.selected.isEmpty() && hasWindowFocus() && isShown()
                && camera.screenX(311)>0 && camera.screenX(220)<getWidth()
                && camera.screenY(448)>0 && camera.screenY(370)<getHeight()){
            if(lastPatrolFrame!=0)patrolElapsed+=Math.min(120,now-lastPatrolFrame);
            lastPatrolFrame=now;
            painter.patrol(canvas,patrolElapsed);
            // Gesture and camera frames already repaint the moving map.
            if(!moving && !patrolFramePending){
                patrolFramePending=true;
                postDelayed(patrolTick,80);
            }
        }else pausePatrol();
        if(phase<1)postInvalidateOnAnimation();
        if (focused != null && trail < 1) postInvalidateOnAnimation();
        canvas.restore();
        if(labeledRoom!=null && leafAmount[labeledRoom.wing.index]>.98f && coverAmount==0)
            painter.selectionLabel(canvas,labelText,camera.screenX(labeledRoom.cx()),camera.screenY(labeledRoom.cy()),getResources().getDisplayMetrics().density);
        painter.leaves(canvas,getWidth(),getHeight(),coverAmount);
    }

    @Override public void onWindowFocusChanged(boolean hasFocus){
        super.onWindowFocusChanged(hasFocus);
        if(!hasFocus)pausePatrol();
        invalidate();
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (state == null) return super.onTouchEvent(e);
        if(folded){
            if(e.getActionMasked()==MotionEvent.ACTION_UP){performClick();fold(false,true);}
            return true;
        }
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                stopLocate();
                cancelAnimation();
                float wx=camera.worldX(e.getX()),wy=camera.worldY(e.getY());
                grip=null;turning=false;
                for(Campus.Wing w:state.campus.wings)if(w.tab(wx,wy)){grip=w;break;}
                if(grip!=null)initialLeaf=isOpen(grip)?1:0;
                getParent().requestDisallowInterceptTouchEvent(true);
                pointerA = e.getPointerId(0);
                pointerB = -1;
                downX = lastX = e.getX();
                downY = lastY = e.getY();
                usedMultiple = dragged = false;
                return true;
            case MotionEvent.ACTION_POINTER_DOWN:
                if(turning && grip!=null)setLeaf(grip,isOpen(grip));
                grip=null;turning=false;usedMultiple = true;
                if (pointerB == -1) {
                    pointerB = e.getPointerId(e.getActionIndex());
                    trackPair(e, false);
                }
                return true;
            case MotionEvent.ACTION_MOVE:
                if (pointerB != -1) trackPair(e, true);
                else {
                    int index = e.findPointerIndex(pointerA);
                    if (index < 0) return true;
                    float x = e.getX(index), y = e.getY(index);
                    if (!dragged) dragged = Math.hypot(x - downX, y - downY) > slop;
                    if(dragged && grip!=null && !usedMultiple){
                        if(!turning && leafMotion[grip.index]!=null)leafMotion[grip.index].cancel();
                        turning=true;
                        float travel=Math.max(Math.abs(x-downX),Math.abs(y-downY));
                        float fraction=Math.min(1,travel/(90*getResources().getDisplayMetrics().density));
                        leafAmount[grip.index]=initialLeaf==0?fraction:1-fraction;
                        invalidate();return true;
                    }
                    if (dragged || usedMultiple) {
                        camera.pan(x - lastX, y - lastY);
                        lastX = x;
                        lastY = y;
                        invalidate();
                    }
                }
                return true;
            case MotionEvent.ACTION_POINTER_UP:
                int leaving = e.getActionIndex();
                pointerA = pointerB = -1;
                for (int i = 0; i < e.getPointerCount(); i++) {
                    if (i == leaving) continue;
                    if (pointerA == -1) {
                        pointerA = e.getPointerId(i);
                        lastX = e.getX(i);
                        lastY = e.getY(i);
                    } else if (pointerB == -1) pointerB = e.getPointerId(i);
                }
                if (pointerB != -1) trackPair(e, false);
                return true;
            case MotionEvent.ACTION_UP:
                if(turning && grip!=null){
                    boolean crossed=Math.abs(leafAmount[grip.index]-initialLeaf)>.23f;
                    setLeaf(grip,crossed?!isOpen(grip):isOpen(grip));
                }else if (!dragged && !usedMultiple && Math.hypot(e.getX()-downX,e.getY()-downY)<=slop){
                    performClick();
                    float hitX=camera.worldX(e.getX()),hitY=camera.worldY(e.getY());
                    Campus.Wing leaf=state.campus.leafAt(hitX,hitY,openMask);
                    if(leaf!=null)setLeaf(leaf,!isOpen(leaf));
                    else {
                        Campus.Room room = state.campus.hit(hitX, hitY);
                        if (room != null && isOpen(room.wing) && leafAmount[room.wing.index] > .98f
                                && (state.matches(room) || state.selected.contains(room.id))) {
                            listener.onRoom(room);
                        }
                    }
                }
                turning=false;
                // Fall through to release both pointers.
            case MotionEvent.ACTION_CANCEL:
                if(turning && grip!=null)setLeaf(grip,isOpen(grip));
                turning=false;grip=null;
                pointerA = pointerB = -1;
                invalidate();
                getParent().requestDisallowInterceptTouchEvent(false);
                return true;
            default:
                return super.onTouchEvent(e);
        }
    }

    private float roomZoom(float shortestSide) {
        float targetPx = 48 * getResources().getDisplayMetrics().density;
        float zoom = targetPx / (shortestSide * camera.fit);
        return Math.max(MapCamera.ROOM_DETAIL_ZOOM, Math.min(MapCamera.MAX_ZOOM, zoom));
    }

    private void trackPair(MotionEvent e, boolean move) {
        int a = e.findPointerIndex(pointerA), b = e.findPointerIndex(pointerB);
        if (a < 0 || b < 0) return;
        float x = (e.getX(a) + e.getX(b)) / 2f, y = (e.getY(a) + e.getY(b)) / 2f;
        float distance = (float) Math.hypot(e.getX(a) - e.getX(b), e.getY(a) - e.getY(b));
        if (move && span > 0 && distance > 0) {
            camera.pinch(distance / span, lastX, lastY, x, y);
            invalidate();
        }
        lastX = x;
        lastY = y;
        span = distance;
    }

    @Override public boolean performClick() { super.performClick(); return true; }

    void stepZoom(float factor) {
        if(folded)fold(false,true);
        stopLocate();
        float target = Math.max(1, Math.min(MapCamera.MAX_ZOOM, camera.zoom * factor));
        if (target == 1) resetView();
        else animateTo(target, camera.worldX(getWidth() / 2f), camera.worldY(getHeight() / 2f));
    }

    void resetView() {
        if(folded)fold(false,true);
        stopLocate();clearFocusRing();
        animateTo(1, camera.overviewX(), Campus.HEIGHT / 2);
    }

    private float arrivalZoom(Campus.Room room){
        return Math.max(camera.zoom,Math.max(3.4f,roomZoom(Math.min(room.width,room.height))));
    }
    void locate(Campus.Room room) {
        stopLocate();cancelAnimation();
        boolean reveal=folded || !isOpen(room.wing);
        showStaircase=room.wing.index==Campus.ASTRONOMY;
        if(folded)fold(false,true);
        setLeaf(room.wing,true);
        focused=room;
        locateStart=android.os.SystemClock.uptimeMillis();
        if((reveal || showStaircase) && camera.zoom>1.6f)animateTo(1,camera.overviewX(),Campus.HEIGHT/2);
        pendingLocate=()->{
            pendingLocate=null;
            animateTo(arrivalZoom(room),room.cx(),room.cy());
        };
        long delay=reveal?670:35;
        if(room.wing.index==Campus.DUNGEON && camera.zoom<1.6f)delay=1050;
        postDelayed(pendingLocate,showStaircase?1800:delay);
    }

    void clearFocusRing() {
        if (focused != null) {
            focused = null;
            invalidate();
        }
    }

    private void animateTo(float zoom, float wx, float wy) {
        cancelAnimation();
        float[] start = currentPose();
        animationTarget=new float[]{zoom,wx,wy};
        animation = ValueAnimator.ofFloat(0, 1);
        animation.setDuration(300);
        animation.setInterpolator(new DecelerateInterpolator());
        animation.addUpdateListener(a -> {
            float t = (float) a.getAnimatedValue();
            camera.center(start[0] + (zoom - start[0]) * t, start[1] + (wx - start[1]) * t,
                    start[2] + (wy - start[2]) * t);
            invalidate();
        });
        animation.start();
    }

    private void cancelAnimation() {
        if (animation != null) animation.cancel();
        animation = null;
    }

    @Override protected void onDetachedFromWindow() {
        pausePatrol();
        cancelAnimation();
        if(foldAnimation!=null)foldAnimation.cancel();
        stopLocate();
        for(ValueAnimator motion:leafMotion)if(motion!=null)motion.cancel();
        super.onDetachedFromWindow();
    }
}
