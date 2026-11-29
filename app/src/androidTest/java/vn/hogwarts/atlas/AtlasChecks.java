package vn.hogwarts.atlas;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.Log;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

/** Uses a separate preference file and injects gestures through the Android input system. */
public final class AtlasChecks extends Instrumentation {
    private static final String TAG="AtlasChecks", ROOM="DD-103";
    private volatile AtlasActivity current;
    private boolean demo;
    private int assertions;

    @Override public void onCreate(Bundle args){
        super.onCreate(args);demo=args!=null&&"true".equals(args.getString("demo"));start();
    }
    @Override public void callActivityOnCreate(Activity a,Bundle s){
        if(a instanceof AtlasActivity)((AtlasActivity)a).storeName="atlas-instrumentation";
        super.callActivityOnCreate(a,s);
    }
    @Override public void callActivityOnResume(Activity a){
        super.callActivityOnResume(a);if(a instanceof AtlasActivity)current=(AtlasActivity)a;
    }
    @Override public void onStart(){
        Bundle result=new Bundle();
        try{
            getTargetContext().getSharedPreferences("atlas-instrumentation",0).edit().clear().commit();
            Intent launch=new Intent(getTargetContext(),AtlasActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivitySync(launch);waitForIdleSync();
            rotate(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,Configuration.ORIENTATION_PORTRAIT);
            geometry();walkthrough();
            runOnMainSync(()->current.finish());waitForIdleSync();startActivitySync(launch);waitForIdleSync();
            check(main(()->current.state.status(current.state.campus.byId.get(ROOM),0))==3,"booking survives relaunch");
            click("bookings");dialogContains(ROOM);dialog("Hủy đặt");dialog("Xác nhận");
            check(main(()->current.state.status(current.state.campus.byId.get(ROOM),0))==0,"cancel restores original slot");
            result.putString("stream","\nPASS · "+assertions+" checks\n");finish(Activity.RESULT_OK,result);
        }catch(Throwable e){Log.e(TAG,"Failed",e);result.putString("stream","\nFAIL\n"+Log.getStackTraceString(e));finish(Activity.RESULT_CANCELED,result);}
    }
    private void geometry(){
        Campus c=new Campus();check(c.rooms.size()==150 && c.byId.size()==150,"unique rooms");
        for(Campus.Wing wing:c.wings)check(wing.rooms.size()==wing.roomCount,"wing room count "+wing.name);
        for(Campus.Room r:c.rooms){
            check(r.wing.body(r.x,r.y) && r.wing.body(r.x+r.width,r.y+r.height),"room inside floor "+r.id);
            for(float x:new float[]{r.x,r.x+r.width})for(float y:new float[]{r.y,r.y+r.height}){
                check(c.leafAt(x,y,Campus.ALL_LEAVES)==null,"room corner clear of folding tabs "+r.id);
                check(c.hit(x,y)==r,"room owns its corner "+r.id);
            }
            check(c.hit(r.cx(),r.cy())==r,"room center "+r.id);
            check(c.hit(r.x+r.width-.1f,r.cy())==r,"room edge "+r.id);
            check(c.hit(r.x+r.width+.5f,r.cy())==null,"wall "+r.id);
        }
        for(int[] viewport:new int[][]{{720,960},{1000,600}}){
            MapCamera overview=new MapCamera();overview.resize(viewport[0],viewport[1]);
            for(Campus.Room r:c.rooms){
                check(overview.screenX(r.x)>=0 && overview.screenY(r.y)>=0
                        && overview.screenX(r.x+r.width)<=overview.width && overview.screenY(r.y+r.height)<=overview.height,
                        "whole room visible at overview "+r.id);
            }
        }
        Campus.Wing library=c.wings[Campus.LIBRARY];
        check(c.leafAt(library.x+3,library.y-12,Campus.ALL_LEAVES)==null,"empty space beside a label is free to pan");
        check(c.leafAt(library.mid()+library.tabHalfWidth+3,library.y-12,Campus.ALL_LEAVES)==library,"pointed tip of a label opens its wing");
        check(c.leafAt(Campus.STAIR_X+46,Campus.STAIR_Y,Campus.ALL_LEAVES)==c.wings[Campus.DUNGEON],"edge of the staircase label opens the basement");
        MapCamera camera=new MapCamera();camera.resize(520,650);camera.pinch(2,200,350,210,370);
        check(Math.abs(camera.screenX(200)-210)<.01 && Math.abs(camera.screenY(350)-370)<.01,"moving pinch focus");
        camera.pinch(60,210,370,210,370);camera.pan(100000,-100000);
        check(camera.zoom==MapCamera.MAX_ZOOM&&camera.tx==0&&camera.screenY(650)>=camera.height*.25f,"constrained zoom and pan");
        camera.pinch(.0001f,210,370,210,370);check(camera.zoom==1,"minimum zoom");
        for(float zoom:new float[]{2.25f,MapCamera.MAX_ZOOM}){
            for(Campus.Room room:c.rooms){
                camera.center(zoom,room.cx(),room.cy());
                camera.pan(19,-23);
                float edge=camera.worldX(camera.screenX(room.x+room.width-.1f));
                float wall=camera.worldX(camera.screenX(room.x+room.width+.5f));
                float cy=camera.worldY(camera.screenY(room.cy()));
                check(c.hit(edge,cy)==room && c.hit(wall,cy)==null,"transformed edge and wall "+room.id);
            }
        }
        check(Campus.fold("Độc dược").equals("doc duoc"),"accent-insensitive search");
    }
    private void verifySheetInput() {
        boolean handled = main(() -> tagged("sheet").performAccessibilityAction(
                AccessibilityNodeInfo.ACTION_CLICK, null));
        check(handled && main(() -> current.expanded), "accessibility click expands sheet");

        Rect handle = main(() -> {
            Rect bounds = new Rect();
            tagged("sheet").getGlobalVisibleRect(bounds);
            return bounds;
        });
        drag(handle.centerX(), handle.centerY(), handle.centerX(), handle.bottom);
        check(main(() -> !current.expanded), "downward swipe collapses sheet");
    }

    private void walkthrough(){
        if (!demo) verifySheetInput();
        stage("overview");check(main(()->!current.map.folded && current.map.openMask==Campus.ALL_LEAVES),"starts with all room plans visible");
        int mapHeight=main(()->current.map.getHeight());
        click("legend");pause();
        check(main(()->tagged("legend-panel").isShown() && current.map.getHeight()==mapHeight
                && tagged("legend-panel").getHeight()<mapHeight/3),"compact legend overlays the map");
        tapRoom("TV-103",0);
        check(selected("TV-103"),"map remains interactive beside legend");
        tapRoom("TV-103",0);
        click("legend");
        check(!main(()->tagged("legend-panel").isShown()),"legend toggles closed");
        tapRoom("TL-126",-1);
        check(selected("TL-126") && main(()->current.map.camera.zoom)==1,"select southeast library room from overview");
        tapRoom("TL-126",0);
        check(!selected("TL-126"),"deselect southeast library room");
        click("status-0");
        check(main(()->current.state.status)==0 && main(()->current.state.count())<150,"quick vacancy filter");
        click("status-0");
        check(main(()->current.state.count())==150,"clear quick vacancy filter");
        click("search");setSearchText("TV-103");dialogContains("TV-103");
        SystemClock.sleep(2250);
        check(selected("TV-103") && main(()->current.map.camera.zoom)>=3.39f,"observatory stairs and arrival");
        click("slot");dialog(Campus.SLOTS[2]);waitTurn();
        click("book-2");dialog("Xác nhận");pause();
        check(main(()->current.state.status(current.state.campus.byId.get("TV-103"),2))==3,"observatory booking");
        rotate(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE,Configuration.ORIENTATION_LANDSCAPE);
        check(selected("TV-103") && main(()->current.state.slot)==2,"observatory selection and slot survive rotation");
        rotate(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,Configuration.ORIENTATION_PORTRAIT);
        click("book-2");dialog("Xác nhận");waitTurn();
        click("remove-TV-103");click("clear");click("sheet");click("reset");waitTurn();
        click("slot");dialog(Campus.SLOTS[0]);waitTurn();
        click("fold");waitTurn();stage("cover");check(main(()->current.map.folded),"cover can be folded");
        runOnMainSync(()->current.map.restoreLeaves(0));
        click("fold");waitTurn();stage("overview");
        check(main(()->current.map.openMask)==0,"closed roofs persist across cover opening");
        tapRoom(ROOM,0);check(!selected(ROOM),"subterranean room cannot be selected before reveal");
        Campus.Wing library=current.state.campus.wings[Campus.LIBRARY];
        float[] tab=world(library.mid(),library.y-8);
        drag(tab[0],tab[1],tab[0]+115,tab[1]);waitTurn();
        check(main(()->current.map.isOpen(library)),"drag opens library");
        stage("library");
        tapRoom("TL-102",0);waitTurn();
        check(selected("TL-102") && main(()->current.map.camera.zoom)==1,"overview tap selects at the current scale");
        tapRoom("TL-102",0);check(!selected("TL-102"),"second overview tap deselects");
        float[] stairs=world(Campus.STAIR_X,Campus.STAIR_Y);
        tap(stairs[0],stairs[1]);waitTurn();stage("dungeon");
        check(main(()->current.map.isOpen(current.state.campus.wings[Campus.DUNGEON]) && current.map.isOpen(library)),"dungeon flap independent of library");
        tap(stairs[0],stairs[1]);waitTurn();
        click("search");setSearchText(ROOM);dialogContains(ROOM);SystemClock.sleep(1250);
        check(selected(ROOM) && main(()->current.map.isOpen(current.state.campus.wings[Campus.DUNGEON])),"direct search unfolds correct basement");
        click("remove-"+ROOM);click("clear");click("sheet");click("reset");waitTurn();
        click("legend");pause();click("legend");
        stage("pinch");float[] center=position(ROOM,0);pinch(center,2.6f);pause();
        float[] after=position(ROOM,0);
        check(main(()->current.map.camera.zoom)>2.55f && Math.abs(center[0]-after[0])<6 && Math.abs(center[1]-after[1])<6,"real focal pinch");
        drag(after[0],after[1],after[0]+65,after[1]-60);pause();
        check(Math.abs(position(ROOM,0)[0]-after[0])>45,"pan moves room");
        stage("selection");tapRoom(ROOM,-1);check(selected(ROOM),"tap inside edge after transform");pause();
        tapRoom(ROOM,1);check(selected(ROOM)&&main(()->current.state.selected.size())==1,"tap in wall");
        tapRoom(ROOM,0);check(!selected(ROOM),"toggle off");pause();
        tapRoom(ROOM,0);tapRoom("DD-104",0);click("sheet");pause();
        check(main(()->current.expanded),"expand sheet");click("remove-DD-104");check(!selected("DD-104"),"remove via sheet");
        click("locate-"+ROOM);SystemClock.sleep(420);pause();check(main(()->current.map.camera.zoom)>=3.39f,"locate from sheet");
        stage("footprints");click("slot");dialog(Campus.SLOTS[1]);waitTurn();
        check(main(()->current.state.slot)==1,"slot picker updates selected room schedule");
        click("slot");dialog(Campus.SLOTS[0]);waitTurn();
        stage("schedule");click("book-0");pause();dialog("Xác nhận");pause();
        check(main(()->current.state.status(current.state.campus.byId.get(ROOM),0))==3,"confirmed booking");
        check(main(()->!current.state.book(current.state.campus.byId.get(ROOM),0)),"duplicate rejected");
        check(main(()->current.state.status(current.state.campus.byId.get(ROOM),1))!=3,"independent time slots");
        stage("filters");click("filters");dialog("Thư viện");dialog("Áp dụng");pause();
        check(main(()->current.state.count())==26&&selected(ROOM),"filter keeps selected lab: "+main(()->current.state.count()+"/"+current.state.type+"/"+current.state.query+"/"+current.state.selected));
        click("reset");SystemClock.sleep(450);pause();
        check(main(()->current.map.camera.zoom)==1&&main(()->current.state.type)==2,"reset preserves filter");
        click("filters");dialog("Đã đặt");dialog("Áp dụng");pause();
        check(main(()->current.state.count())==0,"empty filter");
        click("clear");pause();
        click("legend");stage("rotation");rotate(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE,Configuration.ORIENTATION_LANDSCAPE);stage("landscape");
        check(selected(ROOM)&&main(()->current.expanded && current.map.isOpen(current.state.campus.wings[Campus.LIBRARY]) && current.map.isOpen(current.state.campus.wings[Campus.DUNGEON])),"selection, sheet and leaves restored");
        check(main(()->tagged("legend-panel").isShown()),"legend restored after rotation");
        click("legend");
        click("detail-"+ROOM);pause();
        rotate(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,Configuration.ORIENTATION_PORTRAIT);dialog("Đóng");
        click("search");pause();setSearchText("doc duoc");dialog("Lọc bản đồ");pause();
        check(main(()->current.state.count())==24,"search via directory");
        click("clear");click("bookings");pause();dialogContains(ROOM);pause();dialog("Đóng");
        if(!demo){
            click("reset");SystemClock.sleep(400);
            click("legend");click("spread");waitTurn();
            check(!main(()->tagged("legend-panel").isShown()),"spread dismisses legend");
            check(main(()->current.map.openMask)==Campus.ALL_LEAVES,"all rooms accessible on one surface");
            Campus.Wing tower=current.state.campus.wings[Campus.ASTRONOMY];
            float[] court=world(tower.mid(),tower.y+tower.h/2f);
            int count=main(()->current.state.selected.size());
            tap(court[0],court[1]);waitTurn();
            check(main(()->current.state.selected.size())==count && main(()->current.map.camera.zoom)==1,
                    "courtyard tap preserves zoom and selection");
            for(int i=101;i<110;i++)tapRoom("TV-"+i,0);
            check(main(()->tagged("selected-list").canScrollVertically(1)),"long sheet scrolls");
            verifyMapState();
            verifyBookingFilters();
            verifyLongSelection();
        }
    }
    private void verifyMapState(){
        Campus.Room room=current.state.campus.byId.get("TV-104");
        check(roomFill(room)==AtlasPainter.WINE,"cached map shows the selected fill");
        click("filters");dialog("Thư viện");dialog("Áp dụng");waitTurn();
        check(roomFill(room)==AtlasPainter.MUTED_WINE,"selection outside the filter keeps a distinct muted fill");
        tapRoom(room.id,0);
        check(!selected(room.id) && roomFill(room)==0xffe6dac0,"filtered selection can be removed on the map");
        tapRoom(room.id,0);
        check(!selected(room.id),"a filtered room cannot be added");
        click("clear");waitTurn();
        int status=main(()->current.state.status(room,current.state.slot));
        check(roomFill(room)==AtlasPainter.WASH[status],"clearing filters restores the original fill");

        int offset=main(()->current.ui.dp(48));
        runOnMainSync(()->roomList().setSelectionFromTop(0,-offset));
        waitForIdleSync();
        click("slot");
        rotate(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE,Configuration.ORIENTATION_LANDSCAPE);
        dialog(Campus.SLOTS[2]);waitTurn();
        check(main(()->current.state.slot)==2,"open time picker survives rotation");
        check(main(()->roomList().getFirstVisiblePosition()==0 && roomList().getChildAt(0).getTop()==-offset),"changing slot preserves the list position");
        rotate(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,Configuration.ORIENTATION_PORTRAIT);
        rotate(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE,Configuration.ORIENTATION_LANDSCAPE);
        check(main(()->roomList().getFirstVisiblePosition()==0 && roomList().getChildAt(0).getTop()==-offset),"room list restores its scroll position");
        rotate(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,Configuration.ORIENTATION_PORTRAIT);

        runOnMainSync(()->current.locate(room));
        click("remove-"+room.id);
        SystemClock.sleep(2250);
        check(!selected(room.id) && main(()->current.map.camera.zoom)==1,
                "removing a room cancels its delayed camera move");
    }
    private android.widget.ListView roomList(){
        return (android.widget.ListView)tagged("selected-list");
    }
    private void verifyViewport(){
        check(main(()->{
            Rect visible=new Rect();
            for(String tag:new String[]{"fold","legend","out","in","reset"}){
                View button=tagged(tag);
                if(button==null || !button.getGlobalVisibleRect(visible)
                        || visible.width()!=button.getWidth() || visible.height()!=button.getHeight())return false;
            }
            return current.map.getWidth()>0 && current.map.getHeight()>0;
        }),"map and all five toolbar actions fit the viewport");
        if(main(()->current.getResources().getConfiguration().orientation)==Configuration.ORIENTATION_PORTRAIT)
            check(main(()->current.map.getHeight()>=roomList().getHeight()),"expanded sheet reserves space for the map");
    }
    private void verifyBookingFilters(){
        Campus.Room room=main(()->{
            for(Campus.Room r:current.state.campus.rooms)
                if(current.state.status(r,0)==0)return r;
            throw new AssertionError("expected an available room");
        });
        click("slot");dialog(Campus.SLOTS[0]);waitTurn();
        runOnMainSync(()->current.locate(room));
        rotate(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE,Configuration.ORIENTATION_LANDSCAPE);
        check(main(()->{
            MapCamera c=current.map.camera;
            return c.zoom>=3.4f && c.screenX(room.cx())>=0 && c.screenX(room.cx())<c.width
                    && c.screenY(room.cy())>=0 && c.screenY(room.cy())<c.height;
        }),"rotation completes navigation to the requested room");
        verifyViewport();
        rotate(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,Configuration.ORIENTATION_PORTRAIT);
        verifyViewport();
        click("status-0");int available=main(()->current.state.count());
        click("book-0");dialog("Xác nhận");waitTurn();
        check(main(()->current.state.status==0 && current.state.count()==available-1
                && current.state.status(current.state.campus.byId.get(room.id),0)==3 && current.state.selected.contains(room.id)),
                "booking updates availability without clearing filters or selection");
        click("status-3");int booked=main(()->current.state.count());
        click("book-0");dialog("Xác nhận");waitTurn();
        check(main(()->current.state.status==3 && current.state.count()==booked-1
                && current.state.status(current.state.campus.byId.get(room.id),0)==0),"cancel updates the active booked filter");
        click("clear");
    }
    private void verifyLongSelection(){
        runOnMainSync(()->{
            current.state.selected.clear();
            for(Campus.Room r:current.state.campus.rooms)current.state.selected.add(r.id);
            current.refresh();
        });
        waitForIdleSync();
        check(main(()->roomList().getCount()==150 && roomList().getChildCount()<10),"150 selected rooms only create visible rows");
        runOnMainSync(()->roomList().setSelection(149));
        waitForIdleSync();
        String oldest=main(()->current.state.campus.rooms.get(0).id);
        click("remove-"+oldest);
        check(!selected(oldest) && main(()->roomList().getCount()==149 && roomList().getFirstVisiblePosition()>135),
                "removing a recycled row keeps the correct room and scroll position");
    }
    private int roomFill(Campus.Room room){
        return main(()->{
            CampusMap map=current.map;
            android.graphics.Bitmap pixels=android.graphics.Bitmap.createBitmap(map.getWidth(),map.getHeight(),android.graphics.Bitmap.Config.ARGB_8888);
            map.draw(new android.graphics.Canvas(pixels));
            int x=Math.round(map.camera.screenX(room.x+room.width*.25f));
            int y=Math.round(map.camera.screenY(room.y+room.height*.25f));
            int color=pixels.getPixel(x,y);
            pixels.recycle();
            return color;
        });
    }
    private void setSearchText(String text){
        long deadline=SystemClock.uptimeMillis()+5500;
        AccessibilityNodeInfo field=null;
        while(field==null && SystemClock.uptimeMillis()<deadline) {
            field=editField(getUiAutomation().getRootInActiveWindow());
            if(field==null)SystemClock.sleep(120);
        }
        if(field==null)throw new AssertionError("search input");
        Bundle args=new Bundle();args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,text);
        check(field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT,args),"editable input");waitForIdleSync();
    }
    private AccessibilityNodeInfo editField(AccessibilityNodeInfo node){
        if(node==null || node.isEditable())return node;
        for(int i=0;i<node.getChildCount();i++){
            AccessibilityNodeInfo found=editField(node.getChild(i));if(found!=null)return found;
        }
        return null;
    }
    private void waitTurn(){SystemClock.sleep(550);waitForIdleSync();}
    private float[] world(float x,float y){
        return main(()->{
            CampusMap map=current.map;int[] origin=new int[2];map.getLocationOnScreen(origin);
            return new float[]{origin[0]+map.camera.screenX(x),origin[1]+map.camera.screenY(y)};
        });
    }
    private float[] position(String id,int edge){
        return main(()->{
            CampusMap view=current.map;int[] at=new int[2];view.getLocationOnScreen(at);
            Campus.Room r=current.state.campus.byId.get(id);
            float wx=edge==0?r.cx():r.x+r.width+edge*.55f;
            return new float[]{at[0]+view.camera.screenX(wx),at[1]+view.camera.screenY(r.cy())};
        });
    }
    private void tapRoom(String id,int edge){float[] p=position(id,edge);tap(p[0],p[1]);}

    private void check(boolean valid, String description) {
        if (!valid) throw new AssertionError(description);
        assertions++;
    }
    private <T> T main(Supplier<T> call) {
        AtomicReference<T> result = new AtomicReference<>();
        runOnMainSync(() -> result.set(call.get()));
        return result.get();
    }
    private boolean selected(String id) { return main(() -> current.state.selected.contains(id)); }
    private View tagged(String tag) { return current.getWindow().getDecorView().findViewWithTag(tag); }
    private void rotate(int requested, int expected) {
        runOnMainSync(() -> current.setRequestedOrientation(requested));
        long end = SystemClock.uptimeMillis() + 10000;
        do {
            SystemClock.sleep(160);
            waitForIdleSync();
            if (main(() -> current.getResources().getConfiguration().orientation == expected && current.map.getWidth() > 0)) {
                SystemClock.sleep(500);
                return;
            }
        } while (SystemClock.uptimeMillis() < end);
        throw new AssertionError("Orientation did not change");
    }
    private void stage(String name) {
        Log.i(TAG, "STAGE " + name);
        pause();
    }
    private void pause() { SystemClock.sleep(demo ? 1100 : 140); }
    private void click(String tag) {
        int[] point = main(() -> {
            View v = tagged(tag);
            if (v == null || !v.isShown()) return null;
            Rect r = new Rect();
            v.getGlobalVisibleRect(r);
            return new int[]{r.centerX(), r.centerY()};
        });
        if (point == null) throw new AssertionError("Missing control " + tag);
        tap(point[0], point[1]);
    }
    private void dialog(String label) { findDialog(label, true); }
    private void dialogContains(String label) { findDialog(label, false); }
    private void findDialog(String label, boolean exact) {
        long end = SystemClock.uptimeMillis() + 5000;
        do {
            AccessibilityNodeInfo root = getUiAutomation().getRootInActiveWindow();
            if (root != null) {
                List<AccessibilityNodeInfo> nodes = root.findAccessibilityNodeInfosByText(label);
                for (AccessibilityNodeInfo node : nodes) {
                    if (node.isEditable() || !node.isVisibleToUser()) continue;
                    if (exact && !label.equalsIgnoreCase(String.valueOf(node.getText()))
                            && !label.equalsIgnoreCase(String.valueOf(node.getContentDescription()))) continue;
                    Rect rect = new Rect();
                    node.getBoundsInScreen(rect);
                    if (demo) SystemClock.sleep(500);
                    if (!node.isClickable() || !node.performAction(AccessibilityNodeInfo.ACTION_CLICK))
                        tap(rect.centerX(), rect.centerY());
                    SystemClock.sleep(260);
                    return;
                }
            }
            SystemClock.sleep(100);
        } while (SystemClock.uptimeMillis() < end);
        throw new AssertionError("Missing option " + label);
    }

    private void tap(float x, float y) {
        long down = SystemClock.uptimeMillis();
        single(down, MotionEvent.ACTION_DOWN, x, y);
        single(down, MotionEvent.ACTION_UP, x, y);
        waitForIdleSync();
    }
    private void drag(float x, float y, float endX, float endY) {
        long down = SystemClock.uptimeMillis();
        single(down, MotionEvent.ACTION_DOWN, x, y);
        for (int i = 1; i <= 16; i++) {
            SystemClock.sleep(16);
            single(down, MotionEvent.ACTION_MOVE, x + (endX - x) * i / 16, y + (endY - y) * i / 16);
        }
        single(down, MotionEvent.ACTION_UP, endX, endY);
        waitForIdleSync();
    }
    private void single(long down, int action, float x, float y) {
        MotionEvent e = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, x, y, 0);
        e.setSource(InputDevice.SOURCE_TOUCHSCREEN);
        sendPointerSync(e);
        e.recycle();
    }
    private void pinch(float[] center, float multiplier) {
        float x = center[0], y = center[1], start = 60;
        long down = SystemClock.uptimeMillis();
        single(down, MotionEvent.ACTION_DOWN, x - start, y);
        pair(down, MotionEvent.ACTION_POINTER_DOWN | (1 << MotionEvent.ACTION_POINTER_INDEX_SHIFT), x, y, start);
        float span = start;
        for (int i = 1; i <= 20; i++) {
            span = start * (1 + (multiplier - 1) * i / 20);
            SystemClock.sleep(16);
            pair(down, MotionEvent.ACTION_MOVE, x, y, span);
        }
        pair(down, MotionEvent.ACTION_POINTER_UP | (1 << MotionEvent.ACTION_POINTER_INDEX_SHIFT), x, y, span);
        single(down, MotionEvent.ACTION_UP, x - span, y);
        waitForIdleSync();
    }
    private void pair(long down, int action, float x, float y, float halfSpan) {
        MotionEvent.PointerProperties[] props = new MotionEvent.PointerProperties[2];
        MotionEvent.PointerCoords[] coords = new MotionEvent.PointerCoords[2];
        for (int i = 0; i < 2; i++) {
            props[i] = new MotionEvent.PointerProperties();
            props[i].id = i;
            props[i].toolType = MotionEvent.TOOL_TYPE_FINGER;
            coords[i] = new MotionEvent.PointerCoords();
            coords[i].x = x + (i == 0 ? -halfSpan : halfSpan);
            coords[i].y = y;
            coords[i].pressure = coords[i].size = 1;
        }
        MotionEvent e = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, 2, props, coords,
                0, 0, 1, 1, 0, 0, InputDevice.SOURCE_TOUCHSCREEN, 0);
        sendPointerSync(e);
        e.recycle();
    }
}
