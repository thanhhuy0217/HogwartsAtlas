package vn.hogwarts.atlas;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Matrix;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Picture;
import android.graphics.Typeface;
import java.util.Random;
import java.util.Arrays;

/** Engraved architecture is recorded once. Only the rooms, selection and trail change. */
final class AtlasPainter {
    static final int PAPER=0xfff7efdd, INK=0xff332e27, SEPIA=0xff796b56, FAINT=0xffccbea5,
            WINE=0xff712238, MUTED_WINE=0xff815f67, GREEN=0xff4d6750, TEAL=0xff385e65;
    static final int[] WASH={0xffc5d8bd,0xffe7bd79,0xffc4bed0,0xff92bbce};
    private final Paint pen = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Rect viewport = new Rect();
    private final Path path = new Path();
    private final Picture plate = new Picture();
    private final Bitmap overviewPlate;
    // One bounded bitmap for static room geometry, independent of the camera position.
    private static final int PLAN_SCALE=3;
    static final float FURNITURE_ZOOM=3.1f;
    private final Bitmap planBitmap;
    private final Canvas planCanvas;
    private int cachedMask=-1;
    private float cachedDetail;

    void invalidatePlan(){cachedMask=-1;}

    void drawPlan(Canvas c,AtlasState state,float zoom,float scale,float[] opened,int mask,
                  int oldSlot,float phase,boolean moving){
        boolean cacheable=(scale<=PLAN_SCALE || (moving && scale<=PLAN_SCALE*3)) && phase>=1;
        if(cacheable){
            for(int i=0;i<opened.length;i++){
                float target=(mask & (1<<i))==0?0:1;
                if(opened[i]!=target){cacheable=false;break;}
            }
        }
        if(!cacheable){
            drawLayers(c,state,zoom,opened,oldSlot,phase,moving);
            return;
        }
        // Room numbers and furniture appear at two distinct zoom thresholds.
        float detail=zoom>=FURNITURE_ZOOM?FURNITURE_ZOOM:zoom>=MapCamera.ROOM_DETAIL_ZOOM?MapCamera.ROOM_DETAIL_ZOOM:1;
        if(cachedMask!=mask || cachedDetail!=detail){
            drawLayers(planCanvas,state,detail,opened,state.slot,1,true);
            cachedMask=mask;
            cachedDetail=detail;
        }
        c.drawBitmap(planBitmap,null,plateBounds,paperPaint);
    }
    private final RectF plateBounds=new RectF(0,0,Campus.WIDTH,Campus.HEIGHT);
    private final Paint paperPaint=new Paint(Paint.FILTER_BITMAP_FLAG);
    private static final Typeface SERIF = Typeface.create("serif", Typeface.NORMAL);
    private static final Typeface ITALIC = Typeface.create("serif", Typeface.ITALIC);
    private static final Typeface BOLD = Typeface.create("serif", Typeface.BOLD);
    private static final Typeface SANS = Typeface.create("sans-serif-medium", Typeface.NORMAL);

    private final Matrix revealMatrix = new Matrix();
    private final RadialGradient revealWash = new RadialGradient(0,0,1,
            new int[]{PAPER & 0x00ffffff, PAPER & 0x00ffffff, PAPER},
            new float[]{0,.70f,1}, Shader.TileMode.CLAMP);
    private final Bitmap etching;
    private final Picture[] roofs=new Picture[6];
    private final Picture[] plans=new Picture[6];
    private final Picture cover = new Picture();

    AtlasPainter(Resources resources, Campus campus) {
        etching=BitmapFactory.decodeResource(resources,R.drawable.hogwarts_etching);
        Canvas leaf=cover.beginRecording(310,480);
        cover(leaf);
        cover.endRecording();
        Canvas c = plate.beginRecording((int)Campus.WIDTH, (int)Campus.HEIGHT);
        drawPlate(c, campus);
        plate.endRecording();
        overviewPlate=Bitmap.createBitmap((int)Campus.WIDTH*2,(int)Campus.HEIGHT*2,Bitmap.Config.ARGB_8888);
        planBitmap=Bitmap.createBitmap((int)Campus.WIDTH*PLAN_SCALE,(int)Campus.HEIGHT*PLAN_SCALE,Bitmap.Config.ARGB_8888);
        overviewPlate.setHasAlpha(false);
        planBitmap.setHasAlpha(false);
        planCanvas=new Canvas(planBitmap);
        planCanvas.scale(PLAN_SCALE,PLAN_SCALE);
        Canvas preview=new Canvas(overviewPlate);
        preview.scale(2,2);
        preview.drawPicture(plate);
        for(Campus.Wing w:campus.wings){
            roofs[w.index]=new Picture();plans[w.index]=new Picture();
            Canvas roof=roofs[w.index].beginRecording(520,650);drawRoof(roof,w);roofs[w.index].endRecording();
            Canvas plan=plans[w.index].beginRecording(520,650);floor(plan,w);plans[w.index].endRecording();
        }
    }
    private void color(int argb) {
        pen.setColor(argb); pen.setStyle(Paint.Style.FILL);
    }
    private void line(Canvas c,float x,float y,float xx,float yy,int ink,float weight) {
        color(ink); pen.setStrokeWidth(weight); c.drawLine(x,y,xx,yy,pen);
    }
    private void box(Canvas c,float x,float y,float w,float h,int fill,int edge,float weight) {
        color(fill); c.drawRect(x,y,x+w,y+h,pen);
        color(edge); pen.setStyle(Paint.Style.STROKE); pen.setStrokeWidth(weight);
        c.drawRect(x,y,x+w,y+h,pen); pen.setStyle(Paint.Style.FILL);
    }
    private void label(Canvas c,String text,float x,float y,float size,Typeface face,int ink) {
        color(ink); pen.setTextAlign(Paint.Align.CENTER); pen.setTypeface(face); pen.setTextSize(size);
        c.drawText(text,x,y,pen);
    }
    private void polygon(Canvas c,int fill,int edge,float... points) {
        path.rewind(); path.moveTo(points[0],points[1]);
        for(int i=2;i<points.length;i+=2) path.lineTo(points[i],points[i+1]);
        path.close(); color(fill); c.drawPath(path,pen);
        color(edge); pen.setStyle(Paint.Style.STROKE); pen.setStrokeWidth(.95f); c.drawPath(path,pen);
    }
    private void tower(Canvas c,float x,float base,float w,float h,float peak) {
        box(c,x,base-h,w,h,0xffeadabb,INK,1);
        for(int i=2;i<w*.34f;i+=2) line(c,x+i,base-h+1,x+i,base-1,FAINT,.65f);
        polygon(c,0xffa79876,INK,x-2,base-h,x+w*.5f,base-h-peak,x+w+2,base-h);
        for(int i=2;i<w;i+=3) line(c,x+w*.5f,base-h-peak+2,x+i,base-h-1,SEPIA,.65f);
        box(c,x-1,base-h+1,w+2,2,0xffe6d3ae,INK,.7f);
        for(float yy=base-h+7;yy<base-3;yy+=11) {
            for(float xx=x+w*.43f;xx<x+w-2;xx+=5) {
                color(INK); c.drawOval(xx,yy,xx+1.8f,yy+4.7f,pen);
            }
        }
        line(c,x+w*.5f,base-h-peak,x+w*.5f,base-h-peak-6,INK,.8f);
        polygon(c,WINE,WINE,x+w*.5f,base-h-peak-6,x+w*.5f+6,base-h-peak-5,x+w*.5f,base-h-peak-3);
    }
    private void compass(Canvas c,float x,float y) {
        color(SEPIA); pen.setStyle(Paint.Style.STROKE); pen.setStrokeWidth(.75f);
        c.drawCircle(x,y,14,pen); c.drawCircle(x,y,11.5f,pen);
        for(int i=0;i<4;i++){
            c.save(); c.rotate(i*90,x,y);
            polygon(c,INK,INK,x,y-18,x+3,y,x,y+1);
            polygon(c,PAPER,INK,x,y-18,x-3,y,x,y+1); c.restore();
        }
        label(c,"B",x,y-22,8,BOLD,INK);
    }
    // A pointed arch drawn with two continuous curves, as in a manuscript frontispiece.
    private void lancet(Canvas c,float left,float top,float right,float bottom,int ink,float weight){
        float mid=(left+right)/2, spring=top+(right-left)*.35f;
        path.rewind();
        path.moveTo(left,bottom);
        path.lineTo(left,spring);
        path.quadTo(left,top+20,mid,top);
        path.quadTo(right,top+20,right,spring);
        path.lineTo(right,bottom);
        color(ink);pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(weight);
        c.drawPath(path,pen);
    }
    private void foldLine(Canvas c,float x,float height){
        line(c,x-4,9,x-4,height-9,0x14784d35,6);
        line(c,x-1.5f,9,x-1.5f,height-9,0x35835d42,2);
        line(c,x+.5f,9,x+.5f,height-9,0x90ffefd2,1);
    }
    private void cover(Canvas c){
        box(c,1,1,308,478,PAPER,SEPIA,1.5f);
        Random grain=new Random(73);
        for(int i=0;i<3500;i++) {
            float x=3+grain.nextFloat()*303,y=4+grain.nextFloat()*470;
            line(c,x,y,x+1.3f,y+.2f,0x316c4934,.6f);
        }
        box(c,8,8,294,464,0,SEPIA,.8f);
        box(c,12,12,286,456,0,FAINT,.6f);
        foldLine(c,155,480); foldLine(c,70,480); foldLine(c,241,480);
        lancet(c,20,21,290,452,SEPIA,1.1f);
        lancet(c,24,27,286,452,FAINT,.65f);
        for(int side:new int[]{28,282}){
            line(c,side,119,side,440,FAINT,.65f);
            for(int level:new int[]{142,286,420})
                polygon(c,PAPER,SEPIA,side-3,level,side,level-5,side+3,level,side,level+5);
        }
        label(c,"H O G W A R T S",155,83,11,SERIF,SEPIA);
        label(c,"The Marauder’s",155,125,30,ITALIC,INK);
        label(c,"Map",155,176,57,SERIF,WINE);
        color(0xffffffff);pen.setFilterBitmap(true);
        c.drawBitmap(etching,null,new RectF(26,186,284,274),pen);
        line(c,47,285,263,285,SEPIA,.65f);
        label(c,"Moony & Wormtail",155,315,18,ITALIC,INK);
        label(c,"Padfoot & Prongs",155,337,18,ITALIC,INK);
        line(c,112,356,198,356,FAINT,.8f);
        label(c,"“I solemnly swear that",155,382,15,ITALIC,SEPIA);
        label(c,"I am up to no good.”",155,401,15,ITALIC,SEPIA);
        label(c,"Chạm để hiện bản đồ",155,444,13,SANS,WINE);    }
    void leaves(Canvas c,int width,int height,float closed) {
        if(closed<=0)return;
        c.save();
        float radius=(float)Math.hypot(width,height)*.74f*(1-closed);
        revealMatrix.setScale(Math.max(1,radius),Math.max(1,radius));
        revealMatrix.postTranslate(width*.5f,height*.5f);
        revealWash.setLocalMatrix(revealMatrix);
        color(PAPER);pen.setShader(revealWash);
        c.drawRect(0,0,width,height,pen);pen.setShader(null);
        closed=Math.max(0,(closed-.27f)/.73f);
        if(closed==0){c.restore();return;}
        color(0xffccba99);pen.setAlpha((int)(245*closed));c.drawRect(0,0,width,height,pen);
        float scale=Math.min(width/330f,height/500f);
        float dx=(1-closed)*width*.54f;
        c.translate(width/2f,height/2f-240*scale);
        for(int side=-1;side<=1;side+=2){
            c.save();c.translate(side*dx,0);
            c.scale(scale*(.1f+.9f*closed),scale);
            c.translate(-155,0);
            if(side<0)c.clipRect(0,0,155,480); else c.clipRect(155,0,310,480);
            c.drawPicture(cover);c.restore();
        }
        c.restore();
    }
    private void stroke(Canvas c,int ink,float weight,float... coordinates){
        path.rewind();path.moveTo(coordinates[0],coordinates[1]);
        for(int i=2;i<coordinates.length;i+=2)path.lineTo(coordinates[i],coordinates[i+1]);
        color(ink);pen.setStyle(Paint.Style.STROKE);pen.setStrokeJoin(Paint.Join.ROUND);
        pen.setStrokeWidth(weight);c.drawPath(path,pen);
    }
    private void avenue(Canvas c,float... points){
        stroke(c,SEPIA,7.4f,points);stroke(c,0xfff8edd6,5.8f,points);
    }
    private void tree(Canvas c,float x,float y,float size){
        c.save();c.translate(x,y);c.scale(size,size);
        line(c,-1,6,1,10,SEPIA,1);
        // Alternating lifted and drooping boughs give the tree an engraved silhouette.
        polygon(c,0xffbdbea0,GREEN,0,-14,2,-9,1,-9,4,-5,2,-5,5,-1,3,-1,
                7,4,4,4,6,7,1,5,-3,7,-2,5,-7,6,-4,2,-6,3,-2,-2,-4,-1,-1,-7,-2,-6);
        for(int tier=0;tier<4;tier++){
            float yy=-8+tier*3.6f;
            line(c,0,yy,-1.4f-tier*.8f,yy+3,GREEN,.65f);
            line(c,.5f,yy+1,1.4f+tier*.65f,yy+2,SEPIA,.48f);
        }        c.restore();
    }
    private void rotunda(Canvas c,float x,float y,float r){
        color(0xffd2c1a0);c.drawCircle(x,y,r,pen);
        color(INK);pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(1);c.drawCircle(x,y,r,pen);
        c.drawCircle(x,y,r-2,pen);
        for(int i=0;i<12;i++){
            c.save();c.rotate(i*30,x,y);line(c,x,y-r+2,x,y-2,SEPIA,.6f);c.restore();
        }
    }
    private void marginTitle(Canvas c){
        color(0xffffffff);pen.setFilterBitmap(true);
        c.drawBitmap(etching,null,new RectF(57,16,242,79),pen);
        label(c,"KHUÔN VIÊN",352,30,10,SANS,SEPIA);
        label(c,"Hogwarts",352,67,41,SERIF,WINE);
        line(c,270,77,433,77,SEPIA,.8f);
        line(c,299,80,404,80,FAINT,.55f);
    }
    private void contour(Canvas c,float x,float y,float width,float height,int bands){
        c.save();c.translate(x,y);c.scale(width,height);
        for(int k=0;k<bands;k++){
            float r=1-k*.085f;
            path.rewind();
            for(int i=0;i<=72;i++){
                double a=Math.PI*i/36;
                double bend=1+.14*Math.sin(3*a+.55)+.08*Math.cos(5*a-.4);
                float px=(float)(r*bend*Math.cos(a)),py=(float)(r*bend*Math.sin(a));
                if(i==0)path.moveTo(px,py);else path.lineTo(px,py);
            }
            color(0x47897854);pen.setStyle(Paint.Style.STROKE);
            pen.setStrokeWidth(.48f/Math.min(width,height));
            c.drawPath(path,pen);
        }
        c.restore();
    }

    private void drawPlate(Canvas c,Campus campus){
        c.drawColor(PAPER);
        Random rng=new Random(394);
        float[] grain=new float[5800*4];
        for(int i=0;i<grain.length;i+=4){
            float x=rng.nextFloat()*520,y=rng.nextFloat()*650;
            grain[i]=x;grain[i+1]=y;grain[i+2]=x+1.5f;grain[i+3]=y+.2f;
        }
        color(0x18794c32);pen.setStrokeWidth(.6f);
        c.drawLines(grain,pen);
        box(c,7,7,506,636,0,SEPIA,1);box(c,10,10,500,630,0,FAINT,.65f);
        for(int i=15;i<504;i+=6){
            line(c,i,7,i,9,SEPIA,.5f);line(c,i,643,i,641,SEPIA,.5f);
        }
        c.save();c.clipRect(12,86,508,637);
        contour(c,101,242,95,54,8);
        contour(c,450,390,97,36,7);
        contour(c,329,573,69,43,6);
        c.restore();
        // The ground plate looks toward the castle from the lake. Water, forest and
        // glasshouses retain the relationships on the Almanac's grounds illustration.
        float[] shore={11,201,29,206,52,222,59,245,49,265,66,282,76,300,58,322,51,352,
                43,372,49,392,43,411,58,431,53,449,42,467,66,496,82,506,101,512,
                93,526,71,535,60,554,52,588,28,608,11,609};
        polygon(c,0xffc4d1c0,SEPIA,shore);
        c.save();path.rewind();path.moveTo(shore[0],shore[1]);
        for(int i=2;i<shore.length;i+=2)path.lineTo(shore[i],shore[i+1]);path.close();c.clipPath(path);
        for(int i=0;i<290;i++){
            float x=11+rng.nextFloat()*95,y=199+rng.nextFloat()*414;
            line(c,x,y,x+3+rng.nextFloat()*12,y-.55f,0xff8b9e92,.55f);
        }
        c.restore();
        for(int i=1;i<=4;i++){
            c.save();c.translate(i*2.2f,0);stroke(c,0x527c7459,.6f,Arrays.copyOfRange(shore,0,shore.length-2));c.restore();
        }
        c.save();c.rotate(-82,33,386);label(c,"Hồ Đen",33,386,20,ITALIC,TEAL);c.restore();

        // Irregular belt of woodland with the groundskeeper's hut at the clearing.
        for(int row=0;row<10;row++) for(int col=0;col<11;col++){
            float x=372+col*12+rng.nextFloat()*11,y=80+row*12+rng.nextFloat()*8;
            float edge=410+14*(float)Math.cos(row*.63)+13*(float)Math.sin(col*.76);
            if(x>499 || x<edge || y<83+Math.abs(x-465)*.47f)continue;
            tree(c,x,y,.63f+rng.nextFloat()*.68f);
        }
        box(c,409,146,77,19,0xffefdfbe,0,0);
        label(c,"Rừng Cấm",448,160,15,ITALIC,GREEN);
        box(c,388,207,15,10,0xffdcc7a1,INK,.9f);
        polygon(c,0xffa28f76,INK,385,207,396,198,406,206);
        label(c,"Lều Hagrid",441,218,11,ITALIC,INK);
        // Oval pitch with stands and the six goals, opposite the forest.
        c.save();c.rotate(-16,74,125);
        color(0xffc7c7a5);c.drawOval(25,106,123,144,pen);
        color(SEPIA);pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(1);
        c.drawOval(25,106,123,144,pen);c.drawOval(29,110,119,140,pen);
        c.drawOval(66,119,82,132,pen);line(c,74,110,74,140,SEPIA,.65f);
        for(int i=0;i<3;i++){for(int side:new int[]{36,110}){
            color(INK);pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(.7f);
            c.drawCircle(side,120+i*4,1.5f,pen);
        }}
        c.restore(); label(c,"Sân Quidditch",94,165,12,ITALIC,INK);
        // Escarpment and the connected exterior of the castle, above the water.
        polygon(c,0xffeadcc0,SEPIA,82,332,132,306,136,200,181,177,211,184,241,159,
                250,112,298,92,347,118,367,159,358,209,327,223,327,302,337,324,309,352,
                308,389,389,397,410,419,398,499,278,511,250,494,206,506,67,501,62,474,75,430,56,399);
        // Crenellated walls, etched along the raised terraces.
        for(int i=0;i<3;i++){
            stroke(c,FAINT,.9f,83+i*3,332,137+i*3,306,141+i*3,203,182+i*3,184,212+i*3,191,248+i*3,168);
            stroke(c,SEPIA,.7f,70,502+i*2,208,508+i*2,249,496+i*2,278,513+i*2,399,501+i*2);
        }
        avenue(c,45,185,88,201,124,209,140,233);
        avenue(c,335,318,353,336,412,351,452,343,469,319);
        avenue(c,117,375,146,375,169,358,203,358,221,345,239,345);
        for(Campus.Wing w:campus.wings)avenue(c,w.passage);
        // The viaduct crosses the ravine on the way to the east-side glasshouses.
        for(int i=0;i<12;i++){
            float x=290+i*3.6f;line(c,x,321,x+1,326,SEPIA,.8f);
        }
        // West tower, cloister, galleries, and the flights of the main staircase.
        rotunda(c,157,196,13);rotunda(c,187,181,9);rotunda(c,235,180,11);
        label(c,"Tháp Tây",178,209,10,ITALIC,INK);
        court(c);
        greatHall(c);
        // Landings remain visible even before a route is selected.
        box(c,Campus.BRIDGE_X-5,Campus.LANDING_Y-3,10,6,PAPER,INK,1);
        box(c,Campus.BRIDGE_X-5,Campus.BRIDGE_Y-3,10,6,PAPER,INK,1);
        box(c,Campus.STAIR_X-6,Campus.STAIR_Y+10,12,9,PAPER,INK,1);
        for(int step=0;step<4;step++)
            line(c,Campus.STAIR_X-5,Campus.STAIR_Y+12+step*2,Campus.STAIR_X+5,Campus.STAIR_Y+12+step*2,SEPIA,.7f);
        label(c,"Cổng trường",117,402,14,ITALIC,INK);
        tower(c,102,381,7,11,7);tower(c,126,381,7,11,7);
        line(c,109,375,126,375,INK,1);line(c,109,378,126,378,INK,.7f);
        compass(c,185,382);
        foldLine(c,130,650);foldLine(c,390,650);
        marginTitle(c);
    }
    private void court(Canvas c){
        float x=Campus.COURT_X,y=Campus.COURT_Y;
        // The gallery along the west and north edges is also the walking route.
        box(c,x+8,y+9,71,68,0xffc3ae8d,0,0);
        box(c,x+5,y+5,71,68,0xffe1cba7,INK,1.8f);
        box(c,x+12,y+12,57,54,0xffe8e3c8,SEPIA,.8f);
        for(int i=0;i<6;i++){
            float xx=x+7+i*11, yy=y+8+i*10;
            color(SEPIA);pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(.8f);
            c.drawArc(xx,y+6,xx+9,y+16,180,180,false,pen);
            line(c,x+6,yy,x+11,yy+5,SEPIA,.75f);
            box(c,x+5,yy+5,3,2,INK,INK,.4f);
        }
        stroke(c,0xffc2b59a,2,x+40,y+14,x+40,y+63);
        stroke(c,0xffc2b59a,2,x+14,y+39,x+66,y+39);
        color(PAPER);c.drawCircle(x+40,y+39,7,pen);
        rotunda(c,x+40,y+39,4);
        label(c,"Sân trong",x+40,y+58,9,ITALIC,INK);
        line(c,x+5,y+53,x+5,y+61,PAPER,2.5f);
    }

    private void greatHall(Canvas c){
        float x=Campus.HALL_X,y=Campus.HALL_Y;
        c.save();c.translate(x,y);
        polygon(c,0xffc2ac8c,FAINT,3,-27,138,-27,158,-15,158,23,138,35,3,35);
        polygon(c,0xffcfb998,INK,0,-31,135,-31,155,-19,155,19,135,31,0,31);
        polygon(c,PAPER,SEPIA,3,-28,134,-28,151,-17,151,17,134,28,3,28);
        for(int i=0;i<4;i++){
            float yy=-20+i*13;
            box(c,13,yy,104,3.3f,0xffb4936b,INK,.8f);
            line(c,16,yy-2,115,yy-2,SEPIA,.85f);
            line(c,16,yy+5.4f,115,yy+5.4f,SEPIA,.85f);
        }
        box(c,130,-20,4,40,0xffa77f5c,INK,1);
        for(int i=0;i<7;i++)box(c,136,-18+i*5.5f,2.5f,2.5f,PAPER,SEPIA,.65f);
        for(int i=0;i<7;i++){
            float xx=8+i*19;
            box(c,xx,-34,3,5,0xffaa9276,INK,.7f);
            box(c,xx,29,3,5,0xffaa9276,INK,.7f);
        }
        line(c,0,-5,0,5,PAPER,3);
        label(c,"Đại Sảnh",78,-40,20,BOLD,INK);
        c.restore();
    }

    private void gable(Canvas c,float x,float y,float w,float h,boolean glass){
        polygon(c,glass?0xffc4c7a9:0xffc7b293,INK,x,y+7,x+w*.5f,y,x+w,y+7,x+w,y+h-6,x+w*.5f,y+h,x,y+h-6);
        float ridge=x+w*.49f;
        line(c,ridge,y+1,ridge,y+h-1,INK,1);
        for(float yy=y+8;yy<y+h-6;yy+=glass?8:3.3f){
            line(c,x+1,yy+2,ridge,yy-4,glass?SEPIA:0xffa18a6e,.7f);
            line(c,ridge,yy-4,x+w-1,yy+2,SEPIA,.65f);
        }
        if(glass)for(int i=1;i<4;i++)line(c,x+w*i/4,y+6,x+w*i/4,y+h-5,GREEN,.55f);
    }
    private void cloister(Canvas c,float x,float y,float width,float height,int bays){
        // Outer masonry, a covered walk and a vaulted arcade around the courtyard.
        box(c,x,y,width,height,0xffd8c4a3,INK,1.5f);
        box(c,x+3,y+3,width-6,height-6,PAPER,SEPIA,.7f);
        float inset=height*.23f;
        box(c,x+inset,y+inset,width-2*inset,height-2*inset,0xffe7dabe,INK,1);
        float bay=(width-2*inset)/bays;
        for(int i=0;i<bays;i++){
            float l=x+inset+i*bay,r=l+bay;
            for(int side=0;side<2;side++){
                float outer=side==0?y+3:y+height-3, inner=side==0?y+inset:y+height-inset;
                line(c,l,outer,r,inner,FAINT,.65f);
                line(c,r,outer,l,inner,FAINT,.65f);
                line(c,l,outer,l,inner,SEPIA,.8f);
                box(c,l-1.2f,inner-1.2f,2.4f,2.4f,INK,INK,.5f);
            }
        }
        for(float cornerX:new float[]{x,x+width})
            for(float cornerY:new float[]{y,y+height}) rotunda(c,cornerX,cornerY,4.6f);
    }
    private void drawRoof(Canvas c,Campus.Wing w){
        float x=w.x,y=w.y,b=w.w,h=w.h;
        if(w.index==Campus.DUNGEON)return;
        if(w.index==Campus.ASTRONOMY){
            float base=y+h-5;
            // Stepped plinth and cross-hatched cliff beneath the observatory.
            polygon(c,0xffd7c3a3,SEPIA,x+5,base-12,x+24,base-20,x+79,base-18,
                    x+96,base-9,x+83,base+2,x+42,base+7,x+14,base+2);
            for(int k=0;k<29;k++){
                float xx=x+15+k*2.45f;
                float depth=3+(k*7%9);
                line(c,xx,base-7,xx-depth*.4f,base-7+depth,SEPIA,.55f);
            }
            tower(c,x+60,base-14,18,31,24);
            tower(c,x+17,base-9,17,23,18);
            box(c,x+31,base-27,46,22,0xffddc9a7,INK,1);
            polygon(c,0xffb5a085,INK,x+28,base-27,x+45,base-40,x+71,base-40,x+80,base-27);
            for(int j=0;j<5;j++)lancet(c,x+36+j*7,base-22,x+40+j*7,base-9,INK,.8f);
            tower(c,x+34,base-8,21,38,27);
            tower(c,x+77,base-5,11,18,13);
        }else if(w.index==Campus.GLASS){
            for(int i=0;i<3;i++)gable(c,w.glasshouseLeft(i),y+3,w.glasshouseWidth(),h-5,true);
        }else if(w.index==Campus.LIBRARY){
            gable(c,x,y+5,b,18,false);gable(c,x+1,y+24,20,h-26,false);
            gable(c,x+b-23,y+22,21,h-23,false);gable(c,x+19,y+h-18,b-39,18,false);
            box(c,x+27,y+28,b-52,h-48,0xffe5dabc,FAINT,.7f);
            for(int i=0;i<7;i++)line(c,x+32+12*i,y+30,x+31+12*i,y+h-23,FAINT,.65f);
        }else{
            cloister(c,x+4,y+5,b-8,h-10,w.index==Campus.CHARMS?7:5);
        }
    }
    private void floor(Canvas c,Campus.Wing w){
        float x=w.x,y=w.y,b=w.w,h=w.h;
        box(c,x+2.5f,y+3,b,h,0xffc2af90,0,0);
        if(w.index==Campus.DUNGEON){
            polygon(c,0xffc6b198,SEPIA,x-5,y-3,x+b+3,y-3,x+b+6,y+h+6,x-3,y+h+4);
            box(c,x-5,y-4,b+7,h+7,0xffead5b0,SEPIA,.9f);
            for(int i=0;i<b;i+=4){
                line(c,x+i,y-4,x+i+3,y-1,SEPIA,.7f);
                line(c,x+i,y+h+1,x+i+3,y+h+4,SEPIA,.7f);
            }
        }
        if(w.index==Campus.GLASS){
            for(int i=0;i<3;i++)box(c,w.glasshouseLeft(i),y+1,w.glasshouseWidth(),h-2,0xffd9d8bb,INK,.85f);
            avenue(c,x,y+h/2,x+b-8,y+h/2);
        }else{
            box(c,x,y,b,h,0xfff5ebd5,INK,1.85f);
            box(c,x+1.8f,y+1.8f,b-3.6f,h-3.6f,0,SEPIA,.55f);
        }
        if(w.index==Campus.ASTRONOMY){
            float cx=x-27,cy=y+h/2;
            avenue(c,cx,cy,x,cy);
            rotunda(c,cx,cy,24);
            color(PAPER);c.drawCircle(cx,cy,21,pen);
            for(int i=0;i<30;i++){
                double angle=i*Math.PI/14,next=angle+Math.PI/14;
                float radius=20-i*.45f,dx=(float)Math.cos(angle),dy=(float)Math.sin(angle);
                line(c,cx+(radius-4)*dx,cy+(radius-4)*dy,cx+radius*dx,cy+radius*dy,SEPIA,1);
                line(c,cx+radius*dx,cy+radius*dy,cx+(radius-.45f)*(float)Math.cos(next),
                        cy+(radius-.45f)*(float)Math.sin(next),INK,.9f);
            }
            label(c,"Thiên cầu",w.mid(),cy+3,9,ITALIC,INK);
        }else if(w.index==Campus.LIBRARY){
            float cy=y+h/2;
            for(int side:new int[]{-1,1}){
                for(int i=0;i<3;i++){
                    float shelf=w.mid()+side*(52+i*11);
                    box(c,shelf-3,cy-4,6,8,0xffb6a281,SEPIA,.7f);
                }
            }
            label(c,"Phòng đọc trung tâm",w.mid(),cy+2.5f,8,ITALIC,INK);
        }
    }
    private void tab(Canvas c,Campus.Wing w,boolean matched){
        int ink=matched?WINE:SEPIA;
        if(w.index==Campus.DUNGEON){
            float x=Campus.STAIR_X,y=Campus.STAIR_Y;
            box(c,x-w.tabHalfWidth,y-Campus.STAIR_HALF_HEIGHT,2*w.tabHalfWidth,2*Campus.STAIR_HALF_HEIGHT,PAPER,ink,.85f);
            for(int i=0;i<4;i++)line(c,x-43+i*2,y-4+i*2,x-33,y-4+i*2,ink,.85f);
            label(c,w.name,x+6,y+4,12,BOLD,ink);
            return;
        }
        float tx=w.mid(),ty=w.y-7;
        float half=w.tabHalfWidth;
        polygon(c,PAPER,SEPIA,tx-half-4,ty-5,tx-half,ty-15,tx+half,ty-15,
                tx+half+4,ty-5,tx+half,ty+4,tx-half,ty+4);
        label(c,w.name,tx,ty,13.5f,BOLD,ink);
    }
    private void drawLayers(Canvas c,AtlasState state,float zoom,float[] opened,int oldSlot,float phase,boolean moving){
        if(moving || zoom<FURNITURE_ZOOM)c.drawBitmap(overviewPlate,null,plateBounds,paperPaint);
        else c.drawPicture(plate);
        c.getClipBounds(viewport);
        boolean filtered=state.type>=0||state.status>=0||!state.query.isEmpty();
        for(Campus.Wing wing:state.campus.wings){
            // Include the observatory rotunda, roof ornaments and dungeon stair tab.
            if(!viewport.intersects((int)wing.x-60,(int)wing.y-40,
                    (int)(wing.x+wing.w)+32,(int)(wing.y+wing.h)+16))continue;
            float t=opened[wing.index];
            boolean matched=!filtered;
            if(t>0){
                c.save();
                if(wing.index==Campus.DUNGEON && t<1){
                    c.clipRect(wing.x-7,wing.y-8,wing.x+wing.w+8,wing.y-4+(wing.h+13)*t);
                }
                c.drawPicture(plans[wing.index]);
                for(int i=0;i<wing.rooms.size();i++){
                    Campus.Room r=wing.rooms.get(i);
                    boolean visible=!filtered || state.matches(r);matched|=visible;
                    if(r.x+r.width+2<viewport.left || r.x-2>viewport.right
                            || r.y+r.height+2<viewport.top || r.y-2>viewport.bottom)continue;
                    int status=state.status(r,state.slot);
                    int old=phase<1 ? state.status(r,oldSlot) : status;
                    int wash=old==status ? WASH[status] : android.graphics.Color.argb(255,
                            channel(old,status,16,phase),channel(old,status,8,phase),channel(old,status,0,phase));
                    room(c,r,status,state.selected.contains(r.id),visible,zoom,wash);
                }
                c.restore();
            }else if(filtered){
                for(int i=0;i<wing.rooms.size() && !matched;i++)matched=state.matches(wing.rooms.get(i));
            }
            if(t<1 && wing.index!=Campus.DUNGEON){
                c.save();
                if(t>0){
                    float hinge=wing.index==Campus.GLASS?wing.x:wing.x+wing.w;
                    c.scale(1-t,1,hinge,wing.y);
                }
                c.drawPicture(roofs[wing.index]);c.restore();
            }
            if(!matched && t<1 && wing.index!=Campus.DUNGEON){
                color(0x8aefe0c4);c.drawRect(wing.x-1,wing.y-1,wing.x+wing.w+1,wing.y+wing.h+1,pen);
            }
            tab(c,wing,matched);
        }
    }
    private int channel(int from,int to,int shift,float phase){
        int a=(WASH[from]>>shift)&255, b=(WASH[to]>>shift)&255;
        return Math.round(a+(b-a)*phase);
    }
    private void room(Canvas c, Campus.Room r,int status,boolean selected,boolean visible,float zoom,int wash) {
        boolean detailed=zoom>=MapCamera.ROOM_DETAIL_ZOOM;
        float x=r.x,y=r.y,w=r.width,h=r.height;
        int ink=visible?INK:FAINT;
        int fill=visible?wash:0xffe6dac0;
        if(selected)fill=visible?WINE:MUTED_WINE;
        box(c,x,y,w,h,fill,selected?WINE:ink,selected?1.5f:.8f);
        // Door openings face the corridor. At reading scale show the hinged leaf.
        if(r.doorSide==0 || r.doorSide==2){
            float doorY=r.doorSide==2?y+h:y;
            line(c,r.cx()-2.5f,doorY,r.cx()+2.5f,doorY,PAPER,1.7f);
            if(detailed && visible)line(c,r.cx()-2.5f,doorY,r.cx(),doorY+(r.doorSide==2?-2.5f:2.5f),ink,.55f);
        }else{
            float doorX=r.doorSide==1?x+w:x;
            line(c,doorX,r.cy()-2,doorX,r.cy()+2,PAPER,1.6f);
        }
        if(!visible && !selected) return;
        int mark=selected?0xfffff5df:ink;
        float cx=detailed?x+(w<18?2.5f:4):r.cx(),cy=r.cy();
        if(selected){
            line(c,cx-3,cy,cx-1,cy+2,mark,1.4f);line(c,cx-1,cy+2,cx+3,cy-3,mark,1.4f);
        } else if(status==1){
            line(c,cx-2.7f,cy-2,cx+2.7f,cy-2,mark,1.2f);
            line(c,cx-2.7f,cy+1,cx+2.7f,cy+1,mark,1.2f);
        } else if(status==2){
            line(c,cx-2.5f,cy-2.5f,cx+2.5f,cy+2.5f,mark,1.2f);
            line(c,cx-2.5f,cy+2.5f,cx+2.5f,cy-2.5f,mark,1.2f);
        } else if(status==3){
            color(TEAL);c.drawCircle(cx,cy,2.5f,pen);
        }
        if(detailed){
            float size=Math.min(7.8f, Math.min(w*.30f,h*.62f));
            label(c,r.number,x+w*.60f,cy+size*.32f,size,SANS,mark);
            if(zoom<FURNITURE_ZOOM)return;
            // Rows of shelves at the library, benches in the labs, a lectern in a classroom.
            if(r.type==2) {
                line(c,x+w-3,y+2,x+w-3,y+h-2,ink,.55f);
                for(int k=3;k<h-2;k+=2)line(c,x+w-3,y+k,x+w-1,y+k,ink,.45f);
            }else if(r.type==1) {
                line(c,x+w-6,y+1.6f,x+w-1.5f,y+1.6f,mark,.65f);
                color(mark);c.drawCircle(x+w-3,y+2.8f,.9f,pen);
            }else{
                box(c,x+w-5,y+1,3,1.4f,mark,mark,.4f);
            }
        }
    }
    void selectionLabel(Canvas c,String text,float x,float y,float density){
        if(x<0 || y<0 || x>c.getWidth() || y>c.getHeight())return;
        c.save(); c.scale(density,density);
        x/=density; y/=density;
        float width=c.getWidth()/density, height=c.getHeight()/density;
        pen.setTypeface(SANS);pen.setTextSize(12);
        float w=pen.measureText(text)+16;
        float left=Math.max(2,Math.min(width-w-2,x+w+10<width ? x+8 : x-w-8));
        float top=Math.max(2,Math.min(height-26,y>38 ? y-34 : y+10));
        line(c,x,y,Math.max(left,Math.min(left+w,x)),top+12,WINE,1);
        box(c,left,top,w,24,0xfffff6df,WINE,.8f);
        label(c,text,left+w/2,top+16,12,SANS,INK);
        c.restore();
    }

    // Walk the hall entrance and the northbound corridor, then retrace the route.
    void patrol(Canvas c,long elapsed){
        elapsed=(elapsed/18000L)*15600L+Math.min(elapsed%18000L,7800L)+Math.max(0,elapsed%18000L-10200L);
        long step=elapsed/375;
        for(int i=4;i>=0;i--){
            long planted=(step-i)*375;
            if(planted<0)continue;
            float d=((i==0?elapsed:planted)%15600L)*.012f;
            boolean returning=d>93.6f;
            if(returning)d=187.2f-d;
            float x=Campus.HALL_X-Math.min(42,d), y=Campus.HALL_Y-Math.max(0,d-42);
            if(i==0){
                line(c,x,y-2,x+4,y-10,SEPIA,.8f);
                box(c,x-19,y-23,49,13,0xfffaf0d8,SEPIA,.8f);
                label(c,"Mrs Norris",x+5.5f,y-13.5f,10,ITALIC,INK);
            }
            c.save(); c.translate(x,y);
            c.rotate((d<42?-90:0)+(returning?180:0));
            c.translate((step-i)%2==0?-1:1,0);
            color(INK);pen.setAlpha(245-i*44);
            c.drawOval(-1.5f,-.6f,1.5f,1.6f,pen);
            for(int toe=-1;toe<=1;toe++)c.drawCircle(toe*1.2f,-1.5f+Math.abs(toe)*.5f,.6f,pen);
            c.restore();
        }
    }

    void footprints(Canvas c, Campus.Room room,float fraction,boolean showStaircase) {
        float[] route=room.route;
        float total=0;
        for(int i=2;i<route.length;i+=2)total+=(float)Math.hypot(route[i]-route[i-2],route[i+1]-route[i-1]);
        float walked=0,next=4,limit=total*fraction;
        if(showStaircase){
            // Stop at the pivot before crossing to the observatory landing.
            float x=Campus.BRIDGE_X,y=Campus.BRIDGE_Y;
            float approach=0;
            for(int i=2;i<route.length;i+=2){
                approach+=Math.abs(route[i]-route[i-2])+Math.abs(route[i+1]-route[i-1]);
                if(route[i]==x && route[i+1]==y)break;
            }
            float turn=Math.max(0,Math.min(1,(fraction-.30f)/.35f));
            c.save();c.rotate(-90*turn*turn*(3-2*turn),x,y);
            box(c,x,y-4,Campus.BRIDGE_Y-Campus.LANDING_Y,8,0xffdec59b,INK,1);
            for(int k=3;k<29;k+=4)line(c,x+k,y-3,x+k,y+3,SEPIA,.9f);
            color(WINE);c.drawCircle(x,y,2,pen);c.restore();
            if(fraction<.30f)limit=approach*fraction/.30f;
            else limit=approach+(total-approach)*Math.max(0,(fraction-.65f)/.35f);
        }
        int step=0;
        for(int i=2;i<route.length && walked<limit;i+=2){
            float dx=route[i]-route[i-2],dy=route[i+1]-route[i-1];
            float len=(float)Math.hypot(dx,dy);
            if(len==0)continue;
            float angle=(float)Math.toDegrees(Math.atan2(-dx,dy));
            while(next<walked+len && next<limit){
                float part=(next-walked)/len;
                float x=route[i-2]+part*dx,y=route[i-1]+part*dy;
                // The staircase label is a folded flap. The ink disappears beneath
                // it, then emerges on the lower landing toward the dungeon entrance.
                if(room.wing.index==Campus.DUNGEON && Math.abs(x-Campus.STAIR_X)<48
                        && Math.abs(y-Campus.STAIR_Y)<11){
                    next+=6.5f;step++;continue;
                }
                c.save();c.rotate(angle,x,y);x+=step%2==0?-1.65f:1.65f;
                color(WINE);c.drawOval(x-1.3f,y-1.8f,x+1.3f,y+1.5f,pen);
                c.drawCircle(x,y-3,.85f,pen);c.restore();
                next+=6.5f;step++;
            }
            walked+=len;
        }
    }
}
