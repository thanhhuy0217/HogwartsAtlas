package vn.hogwarts.atlas;

import android.app.Activity;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;

public final class AtlasActivity extends Activity {
    static final int BG=0xfffffcf5, INK=0xff302825, MUTED=0xff67594e, WINE=AtlasPainter.WINE,
            BORDER=0xffcebfa6, CHIP=0xfff6f1e7;
    Ui ui;
    AtlasState state;
    CampusMap map;
    private AtlasPainter painter;
    AtlasDialogs dialogs;
    private TextView filters, slotButton, count, clear, search;
    private TimeTurner timeTurner;
    private android.animation.ValueAnimator clockMotion;
    private int shownSlot=-1;
    private LinearLayout sheet, header;
    private GridLayout legend;
    private TextView legendFilterNote;
    private boolean landscape;
    boolean expanded;
    String storeName="hogwarts-schedule";

    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        ui=new Ui(this);
        state=new AtlasState(getSharedPreferences(storeName,MODE_PRIVATE));
        if(saved!=null){state.restore(saved); expanded=saved.getBoolean("expanded");}
        landscape=getResources().getConfiguration().orientation==Configuration.ORIENTATION_LANDSCAPE;
        dialogs=new AtlasDialogs(this);
        FrameLayout shell=new FrameLayout(this);
        shell.setBackgroundColor(BG);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR |
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        shell.setOnApplyWindowInsetsListener((v,insets)->{
            v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom()); return insets;
        });
        setContentView(shell);
        LinearLayout layout=new LinearLayout(this);
        layout.setOrientation(landscape?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
        shell.addView(layout);
        header=ui.column();
        header.setBackgroundColor(BG);
        layout.addView(header,new LinearLayout.LayoutParams(landscape?ui.dp(288):-1,landscape?-1:-2));
        buildHeader();
        LinearLayout canvasArea=ui.column();
        canvasArea.setBackgroundColor(AtlasPainter.PAPER);
        layout.addView(canvasArea,landscape?new LinearLayout.LayoutParams(0,-1,1):new LinearLayout.LayoutParams(-1,0,1));
        painter=(AtlasPainter)getLastNonConfigurationInstance();
        if(painter==null)painter=new AtlasPainter(getResources(),state.campus);
        map=new CampusMap(this,state,painter,room->{state.toggle(room); if(state.selected.contains(room.id))map.trail(room); refresh();});
        FrameLayout mapFrame=new FrameLayout(this);
        canvasArea.addView(mapFrame,new LinearLayout.LayoutParams(-1,0,1));
        mapFrame.addView(map);
        legend=buildLegend();
        FrameLayout.LayoutParams keyPosition=new FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.START);
        keyPosition.setMargins(ui.dp(8),0,ui.dp(8),ui.dp(6));
        mapFrame.addView(legend,keyPosition);
        LinearLayout tools=ui.row();
        ui.pad(tools,8,0,8,0);
        tools.setBackgroundColor(0xff482e34);
        canvasArea.addView(tools,new LinearLayout.LayoutParams(-1,ui.dp(48)));
        mapTool(tools,R.drawable.atlas_fold,"Gấp/mở","fold",()->map.fold(!map.folded,true),true);
        mapTool(tools,R.drawable.atlas_key,"Chú thích","legend",()->setLegendOpen(!legend.isShown()),true);
        setLegendOpen(saved!=null && (saved.getBoolean("legendOpen") || "legend".equals(saved.getString("page"))));
        tools.addView(new View(this),new LinearLayout.LayoutParams(0,1,1));
        mapTool(tools,R.drawable.atlas_minus,"Thu nhỏ","out",()->map.stepZoom(.67f),false);
        mapTool(tools,R.drawable.atlas_plus,"Phóng to","in",()->map.stepZoom(1.5f),false);
        mapTool(tools,R.drawable.atlas_center,"Toàn cảnh","reset",()->map.resetView(),false);
        if(landscape) header.addView(new View(this),new LinearLayout.LayoutParams(1,0,1));
        sheet=ui.column(); sheet.setBackgroundColor(BG);
        (landscape?header:layout).addView(sheet,new LinearLayout.LayoutParams(-1,-2));
        if(saved!=null){map.restorePose(saved.getFloatArray("pose"));map.restoreLeaves(saved.getInt("leaves"));}
        if(saved==null) map.restoreLeaves(Campus.ALL_LEAVES);
        map.fold(saved!=null && saved.getBoolean("folded"),false);
        refresh();
        if(saved!=null){
            ScrollView list=sheet.findViewWithTag("selected-list");
            if(list!=null)list.post(()->list.scrollTo(0,saved.getInt("sheetScroll")));
            dialogs.restore(saved);
        }
    }
    private void setLegendOpen(boolean open){
        legend.setVisibility(open?View.VISIBLE:View.GONE);
        View button=findViewById(android.R.id.content).findViewWithTag("legend");
        button.setSelected(open);
        button.setContentDescription(open?"Đóng chú thích":"Mở chú thích");
    }
    private GridLayout buildLegend(){
        GridLayout panel=new GridLayout(this);
        panel.setColumnCount(3);
        panel.setAlignmentMode(GridLayout.ALIGN_BOUNDS);
        panel.setTag("legend-panel");
        panel.setClickable(true);
        panel.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        panel.setBackground(ui.shape(BG,10,BORDER));
        panel.setElevation(ui.dp(3));
        ui.pad(panel,8,3,8,3);
        String[] marks={"","=","×","●","✓"};
        for(int i=0;i<marks.length;i++){
            LinearLayout item=ui.row();
            ui.pad(item,4,4,8,4);
            TextView mark=ui.text(marks[i],12,i==4?BG:AtlasPainter.INK,true);
            mark.setGravity(Gravity.CENTER);
            mark.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            mark.setBackground(ui.shape(i==4?WINE:AtlasPainter.WASH[i],2,AtlasPainter.SEPIA));
            item.addView(mark,new LinearLayout.LayoutParams(ui.dp(18),ui.dp(16)));
            TextView label=ui.text(i==4?"Đang chọn":Campus.STATES[i],13,INK,false);
            ui.pad(label,4,0,0,0);
            item.addView(label);
            panel.addView(item,new GridLayout.LayoutParams(GridLayout.spec(i/3,GridLayout.CENTER),
                    GridLayout.spec(i%3,GridLayout.START)));
        }
        TextView spread=ui.button("Trải tất cả","spread",WINE,0,0);
        ui.pad(spread,4,0,4,0);
        spread.setOnClickListener(v->{setLegendOpen(false);map.spread();});
        panel.addView(spread,new GridLayout.LayoutParams(GridLayout.spec(1),GridLayout.spec(2)));
        legendFilterNote=ui.text("Phòng mờ nằm ngoài bộ lọc",12,MUTED,false);
        ui.pad(legendFilterNote,4,0,4,4);
        panel.addView(legendFilterNote,new GridLayout.LayoutParams(GridLayout.spec(2),GridLayout.spec(0,3)));
        return panel;
    }
    private void mapTool(LinearLayout row,int icon,String label,String tag,Runnable handler,boolean caption){
        int ivory=0xfffff3d9;
        if(caption){
            TextView button=ui.button(label,tag,ivory,0,0);
            ui.icon(button,icon,ivory,18);
            ui.pad(button,8,0,8,0);
            button.setOnClickListener(v->handler.run());
            row.addView(button,new LinearLayout.LayoutParams(-2,ui.dp(48)));
        }else{
            android.widget.ImageButton button=ui.iconButton(icon,tag,label,ivory);
            button.setOnClickListener(v->handler.run());
            row.addView(button,new LinearLayout.LayoutParams(ui.dp(44),ui.dp(48)));
        }
    }

    private void buildHeader(){
        LinearLayout mast=ui.row();
        mast.setBaselineAligned(false);
        ui.pad(mast,16,6,8,4);
        TextView title=ui.text("Sơ đồ phòng học",landscape?22:27,INK,false);
        title.setTypeface(Typeface.SERIF,Typeface.NORMAL);
        mast.addView(title,ui.flex());
        TextView bookings=action(mast,"Lịch của tôi","bookings",()->dialogs.bookings());
        ui.icon(bookings,R.drawable.atlas_calendar,WINE,16);
        header.addView(mast);
        LinearLayout bar=ui.row();
        bar.setBaselineAligned(false);
        ui.pad(bar,16,2,16,2);
        search=chip(bar,"Tìm phòng","search",()->dialogs.search());
        LinearLayout.LayoutParams searchParams=new LinearLayout.LayoutParams(0,ui.dp(44),1);
        searchParams.rightMargin=ui.dp(8);
        search.setLayoutParams(searchParams);
        search.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        ui.icon(search,R.drawable.atlas_find,INK,18);
        filters=chip(bar,"Bộ lọc","filters",()->dialogs.filters());
        ui.icon(filters,R.drawable.atlas_filter,WINE,18);
        clear=action(bar,"Xóa lọc","clear",()->{state.clearFilters(); refresh();});
        header.addView(bar);
        LinearLayout meta=ui.row();
        ui.pad(meta,16,0,8,0);
        count=ui.text("",12,MUTED,true); meta.addView(count,ui.flex());
        slotButton=action(meta,"","slot",dialogs::slots);
        timeTurner=new TimeTurner(ui.dp(24));
        slotButton.setCompoundDrawables(timeTurner,null,null,null);
        slotButton.setCompoundDrawablePadding(ui.dp(6));
        header.addView(meta);
        View divider=new View(this);
        divider.setBackgroundColor(BORDER);
        header.addView(divider,new LinearLayout.LayoutParams(-1,ui.dp(1)));
    }
    TextView action(LinearLayout parent,String text,String tag,Runnable work) {
        TextView b=ui.button(text,tag,WINE,0,0);
        ui.pad(b,9,0,9,0);
        b.setOnClickListener(v->work.run()); parent.addView(b); return b;
    }
    private TextView chip(LinearLayout parent,String text,String tag,Runnable work) {
        TextView b=ui.button(text,tag,INK,CHIP,BORDER);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,ui.dp(44));
        parent.addView(b,p);
        b.setOnClickListener(v->work.run());return b;
    }
    private void updateClock(){
        final int slot=state.slot;
        if(slot==shownSlot)return;
        if(clockMotion!=null)clockMotion.cancel();
        String label=Campus.SLOTS[slot]+"  ▾";
        if(shownSlot<0)slotButton.setText(label);
        else {
            clockMotion=android.animation.ValueAnimator.ofFloat(0,1);
            clockMotion.setDuration(620);
            clockMotion.addUpdateListener(a->{
                timeTurner.progress=(float)a.getAnimatedValue();
                if(timeTurner.progress>=.4f && !label.contentEquals(slotButton.getText()))slotButton.setText(label);
                timeTurner.invalidateSelf();
            });
            clockMotion.start();
        }
        shownSlot=slot;
    }
    void refresh() {
        int n=state.count();
        count.setText(n==0?"Không tìm thấy phòng":n==state.campus.rooms.size()?"6 khu  ·  "+n+" phòng":n+" phòng phù hợp");
        updateClock();
        boolean filtered=state.type>=0 || state.status>=0 || !state.query.isEmpty();
        clear.setVisibility(filtered?View.VISIBLE:View.GONE);
        legendFilterNote.setVisibility(filtered?View.VISIBLE:View.GONE);
        String label=state.type>=0?Campus.TYPES[state.type]:"";
        if(state.status>=0)label+=(label.isEmpty()?"":" · ")+Campus.STATES[state.status];
        filters.setText(label.isEmpty()?"Bộ lọc":label);
        filters.setMaxWidth(ui.dp(landscape?105:155)); filters.setSingleLine();
        filters.setEllipsize(android.text.TextUtils.TruncateAt.END);
        search.setText(state.query.isEmpty()?"Tìm phòng":state.query);
        search.setSingleLine();search.setEllipsize(android.text.TextUtils.TruncateAt.END);
        map.showSelection(state.lastSelected());
        buildSheet();
    }
    void locate(Campus.Room r) {
        if(!state.matches(r)) state.clearFilters();
        state.selected.remove(r.id); state.selected.add(r.id); refresh(); map.locate(r);
    }
    private void buildSheet() {
        sheet.removeAllViews();
        View rule=new View(this); rule.setBackgroundColor(BORDER);sheet.addView(rule,new LinearLayout.LayoutParams(-1,ui.dp(1)));
        LinearLayout tab=ui.row(); ui.pad(tab,16,0,16,0);
        tab.setTag("sheet");tab.setFocusable(true);
        Campus.Room current=state.lastSelected();
        android.widget.ImageView pin=new android.widget.ImageView(this);
        pin.setImageResource(R.drawable.atlas_pin);pin.setColorFilter(WINE);
        pin.setBackground(ui.shape(CHIP,12,0));ui.pad(pin,9,9,9,9);
        LinearLayout.LayoutParams pinParams=new LinearLayout.LayoutParams(ui.dp(38),ui.dp(38));
        pinParams.rightMargin=ui.dp(10);tab.addView(pin,pinParams);
        LinearLayout lines=ui.column();
        String heading=current==null?"Chọn phòng trên bản đồ":current.id+"  ·  "+current.name;
        TextView top=ui.text(heading,16,INK,true);
        top.setMaxLines(1);top.setEllipsize(android.text.TextUtils.TruncateAt.END);
        lines.addView(top);
        String summary=current==null?"Chạm một ô phòng để xem lịch.":Campus.STATES[state.status(current,state.slot)]+"  ·  "+state.selected.size()+" phòng đã chọn";
        lines.addView(ui.text(summary,12,MUTED,false));
        tab.addView(lines,ui.flex());
        tab.addView(ui.text(expanded?"▾":"▴",17,WINE,true));
        sheet.addView(tab,new LinearLayout.LayoutParams(-1,ui.dp(56)));
        tab.setOnClickListener(v->{expanded=!expanded;buildSheet();});
        tab.setOnTouchListener(new View.OnTouchListener(){
            float down;
            public boolean onTouch(View v,MotionEvent e){
                if(e.getAction()==MotionEvent.ACTION_DOWN){down=e.getRawY();return true;}
                if(e.getAction()==MotionEvent.ACTION_UP){
                    float dy=e.getRawY()-down;
                    if(Math.abs(dy)<ui.dp(14))v.performClick();
                    else {expanded=dy<0;buildSheet();}
                }return true;
            }
        });
        if(!landscape) addStatusFilters();
        if(!expanded)return;
        ScrollView scroll=new ScrollView(this); scroll.setTag("selected-list");
        int max=landscape?Math.min(115, Math.max(60,getResources().getConfiguration().screenHeightDp-285)):185;
        int height=state.selected.isEmpty()?48:max;
        sheet.addView(scroll,new LinearLayout.LayoutParams(-1,ui.dp(height)));
        LinearLayout list=ui.column();ui.pad(list,8,0,8,0);scroll.addView(list);
        if(current==null){action(list,"Mở danh mục phòng","directory",()->dialogs.search());return;}
        ArrayList<String> ids=new ArrayList<>(state.selected);
        for(int i=ids.size()-1;i>=0;i--){
            Campus.Room r=state.campus.byId.get(ids.get(i));
            LinearLayout row=ui.row();
            TextView room=ui.text(r.id+"  ·  "+r.name,13,INK,true);room.setTag("locate-"+r.id);
            room.setMaxLines(2);ui.pad(room,4,0,4,0); room.setFocusable(true);
            room.setContentDescription("Định vị "+r.id+" "+r.name);room.setOnClickListener(v->locate(r)); row.addView(room,ui.flex());
            action(row,"Lịch phòng","detail-"+r.id,()->dialogs.detail(r));
            action(row,"×","remove-"+r.id,()->{state.selected.remove(r.id);refresh();}).setContentDescription("Bỏ chọn "+r.id);
            list.addView(row,new LinearLayout.LayoutParams(-1,ui.dp(52)));
            if(r==current) dialogs.roomCard(list,r);
        }
    }
    private void addStatusFilters(){
        LinearLayout row=ui.row();ui.pad(row,12,0,12,4);sheet.addView(row);
        for(int i=0;i<Campus.STATES.length;i++){
            final int status=i;
            boolean active=state.status==i;
            TextView item=ui.button(Campus.STATES[i],"status-"+i,active?BG:INK,active?WINE:0,0);
            android.graphics.drawable.GradientDrawable swatch=ui.shape(AtlasPainter.WASH[i],2,AtlasPainter.SEPIA);
            swatch.setBounds(0,0,ui.dp(10),ui.dp(10));
            item.setCompoundDrawables(swatch,null,null,null);
            item.setCompoundDrawablePadding(ui.dp(4));ui.pad(item,5,0,5,0);
            item.setTextSize(12);item.setSingleLine();item.setSelected(active);
            item.setContentDescription((active?"Bỏ lọc: ":"Lọc phòng: ")+Campus.STATES[i]);
            item.setOnClickListener(v->{state.status=state.status==status?-1:status;refresh();});
            row.addView(item,new LinearLayout.LayoutParams(0,ui.dp(40),1));
        }
    }
    @Override public Object onRetainNonConfigurationInstance(){
        // The drawings contain no Activity or View references. Room state is restored separately.
        return painter;
    }
    @Override public void onSaveInstanceState(Bundle b) {
        super.onSaveInstanceState(b);state.save(b); b.putBoolean("expanded",expanded);
        ScrollView list=sheet.findViewWithTag("selected-list");
        if(list!=null)b.putInt("sheetScroll",list.getScrollY());
        b.putBoolean("legendOpen",legend.getVisibility()==View.VISIBLE);
        b.putInt("leaves",map.openMask);b.putBoolean("folded",map.folded);b.putFloatArray("pose",map.savePose());dialogs.save(b);
    }
}
