package vn.hogwarts.atlas;

import android.app.AlertDialog;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;

final class AtlasDialogs {
    private final AtlasActivity host;
    private final Ui ui;
    private final AtlasState state;
    private AlertDialog open;
    private String page="",roomId="",draft="";
    private int draftType,draftStatus, pendingSlot;
    AtlasDialogs(AtlasActivity host){this.host=host; ui=host.ui;state=host.state;}
    private void show(String name, AlertDialog.Builder builder) {
        if(open!=null)open.dismiss();
        AlertDialog dialog=builder.create();
        page=name;open=dialog;
        dialog.setOnDismissListener(d->{if(open==dialog){open=null;page="";}});
        dialog.show();
        android.view.Window window=dialog.getWindow();
        if(window!=null)window.setBackgroundDrawable(new android.graphics.drawable.InsetDrawable(
                ui.shape(AtlasActivity.BG,18,AtlasActivity.BORDER),ui.dp(12)));
    }
    private LinearLayout content(){
        LinearLayout col=ui.column();ui.pad(col,20,9,20,10);return col;
    }
    private ScrollView scroll(LinearLayout content){
        ScrollView v=new ScrollView(host);v.addView(content);return v;
    }
    private void note(LinearLayout col,String text){
        TextView v=ui.text(text,14,AtlasActivity.MUTED,false);ui.pad(v,0,4,0,5);col.addView(v);
    }
    void legend(){
        LinearLayout col=content();
        String[] glyphs={"","=","×","●","✓"};
        String[] meanings={"Trống · có thể đặt","Có lớp · đã có lịch học","Bảo trì · tạm đóng","Đã đặt · lịch của bạn","Đang chọn · có trong bảng phòng"};
        for(int i=0;i<meanings.length;i++){
            LinearLayout row=ui.row();
            TextView mark=ui.button(glyphs[i],"mark",i==4?0xffffffff:AtlasPainter.INK,
                    i==4?AtlasPainter.WINE:AtlasPainter.WASH[i],AtlasPainter.INK);
            mark.setMinHeight(0);ui.pad(mark,0,0,0,0);row.addView(mark,new LinearLayout.LayoutParams(ui.dp(30),ui.dp(21)));
            TextView label=ui.text(meanings[i],14,AtlasActivity.INK,false);ui.pad(label,10,3,0,3);
            row.addView(label);col.addView(row,new LinearLayout.LayoutParams(-1,ui.dp(35)));
        }
        note(col,"Chạm hoặc kéo mép có tên khu để mở từng nếp. Bậc thang ở Tiền sảnh mở tầng hầm. Chạm một ô để chọn phòng, chạm lại để bỏ chọn. Dùng hai ngón tay để phóng to và đọc số phòng. Dấu chân mực dẫn từ Đại Sảnh tới phòng đã chọn.");
        show("legend",new AlertDialog.Builder(host).setTitle("Chú thích bản đồ").setView(scroll(col)).setNeutralButton("Trải tất cả",(d,w)->host.map.spread()).setPositiveButton("Đóng",null));
    }
    void filters(){filterForm(state.type,state.status);}
    private RadioGroup choices(LinearLayout col,String heading,String[] options,int initial) {
        note(col,heading);RadioGroup group=new RadioGroup(host);col.addView(group);
        for(int i=-1;i<options.length;i++){
            RadioButton item=new RadioButton(host);item.setText(i<0?"Tất cả":options[i]);item.setId(View.generateViewId());
            group.addView(item);if(i==initial)group.check(item.getId());
        }
        return group;
    }
    private void filterForm(int type,int status){
        LinearLayout col=content();
        RadioGroup a=choices(col,"Loại phòng",Campus.TYPES,type), b=choices(col,"Trạng thái trong giờ đang xem",Campus.STATES,status);
        draftType=type;draftStatus=status;
        a.setOnCheckedChangeListener((g,id)->draftType=g.indexOfChild(g.findViewById(id))-1);
        b.setOnCheckedChangeListener((g,id)->draftStatus=g.indexOfChild(g.findViewById(id))-1);
        show("filters",new AlertDialog.Builder(host).setTitle("Lọc phòng").setView(scroll(col))
                .setNegativeButton("Hủy",null).setPositiveButton("Áp dụng",(d,w)->{state.type=draftType;state.status=draftStatus;host.refresh();}));
    }
    void search(){searchForm(state.query);}
    private void searchForm(String initial){
        LinearLayout col=content();
        EditText input=new EditText(host);input.setSingleLine();input.setHint("Tên phòng, mã phòng hoặc tòa nhà");input.setText(initial);input.setSelection(initial.length());
        input.setTextSize(15);input.setBackground(ui.shape(AtlasActivity.CHIP,10,AtlasActivity.BORDER));
        ui.pad(input,12,8,12,8);ui.icon(input,R.drawable.atlas_find,AtlasActivity.MUTED,18);
        col.addView(input);TextView empty=ui.text("Không tìm thấy phòng",14,AtlasActivity.MUTED,false);col.addView(empty);
        ListView list=new ListView(host); col.addView(list,new LinearLayout.LayoutParams(-1,ui.dp(220)));
        ArrayList<Campus.Room> results=new ArrayList<>();
        ArrayAdapter<Campus.Room> adapter=new ArrayAdapter<Campus.Room>(host,android.R.layout.simple_list_item_2,android.R.id.text1,results){
            @Override public View getView(int index,View recycled,android.view.ViewGroup parent){
                View row=super.getView(index,recycled,parent);
                Campus.Room room=getItem(index);
                TextView title=row.findViewById(android.R.id.text1),meta=row.findViewById(android.R.id.text2);
                title.setText(room.id+"   "+room.name);title.setTextSize(15);title.setTextColor(AtlasActivity.INK);
                meta.setText(room.wing.name+"  ·  "+Campus.STATES[state.status(room,state.slot)]);
                meta.setTextSize(12);meta.setTextColor(AtlasActivity.MUTED);
                return row;
            }
        };
        list.setAdapter(adapter);
        Runnable populate=()->{
            draft=input.getText().toString();String q=Campus.fold(draft.trim());
            results.clear();
            for(Campus.Room r:state.campus.rooms){
                if(!r.searchable.contains(q) || (state.type>=0&&r.type!=state.type) || (state.status>=0&&state.status(r,state.slot)!=state.status))continue;
                results.add(r);
            }
            empty.setVisibility(results.isEmpty()?View.VISIBLE:View.GONE);
            adapter.notifyDataSetChanged();
        };
        input.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){populate.run();}
            public void afterTextChanged(Editable e){}
        });
        populate.run();
        list.setOnItemClickListener((p,v,i,id)->{
            Campus.Room room=results.get(i);open.dismiss();host.expanded=true;state.search(draft);host.locate(room);
        });
        show("search",new AlertDialog.Builder(host).setTitle("Danh mục phòng").setView(col).setNegativeButton("Đóng",null)
                .setPositiveButton("Lọc bản đồ",(d,w)->{state.search(draft);host.refresh();}));
    }
    void detail(Campus.Room room){
        roomId=room.id;
        LinearLayout col=content();
        TextView title=ui.text(room.name,22,AtlasActivity.INK,false);title.setTypeface(Typeface.SERIF,Typeface.BOLD);col.addView(title);
        note(col,room.wing.name+" · "+Campus.TYPES[room.type]+" · "+room.capacity+" chỗ");
        note(col,"Thời khóa biểu mẫu · Thứ Hai");
        scheduleRows(col,room,false);
        show("detail",new AlertDialog.Builder(host).setTitle(room.id).setView(scroll(col)).setNegativeButton("Đóng",null)
                .setPositiveButton("Chỉ đường",(d,w)->host.locate(room)));
    }
    void roomCard(LinearLayout list,Campus.Room room){
        LinearLayout card=ui.column();
        ui.pad(card,8,4,8,8);
        card.setBackground(ui.shape(AtlasActivity.BG,10,AtlasActivity.BORDER));
        list.addView(card);
        note(card,room.wing.name+" · "+Campus.TYPES[room.type]+" · "+room.capacity+" chỗ");
        scheduleRows(card,room,true);
    }
    private void scheduleRows(LinearLayout col,Campus.Room room,boolean currentFirst){
        for(int i=0;i<Campus.SLOTS.length;i++) {
            int at=currentFirst ? (i==0 ? state.slot : i<=state.slot ? i-1 : i) : i;
            final int slot=at;
            int status=state.status(room,at);
            LinearLayout row=ui.row();LinearLayout lines=ui.column();
            ui.pad(row,8,0,4,0);
            if(at==state.slot)row.setBackground(ui.shape(AtlasActivity.CHIP,8,AtlasActivity.BORDER));
            lines.addView(ui.text(Campus.SLOTS[at],16,AtlasActivity.INK,true));
            lines.addView(ui.text(Campus.STATES[status],12,AtlasActivity.MUTED,false));
            row.addView(lines,ui.flex());
            if(status==0 || status==3){
                String text=status==0?"Đặt phòng":"Hủy đặt";
                boolean primary=at==state.slot && status==0;
                TextView book=ui.button(text,"book-"+at,primary?AtlasActivity.BG:AtlasActivity.WINE,
                        primary?AtlasActivity.WINE:0,0);
                book.setOnClickListener(v->confirm(room,slot));
                row.addView(book);
            }
            col.addView(row,new LinearLayout.LayoutParams(-1,ui.dp(52)));
        }
    }
    private void confirm(Campus.Room room,int at){
        int status=state.status(room,at);
        roomId=room.id;pendingSlot=at;
        boolean cancel=status==3;
        show("confirm",new AlertDialog.Builder(host).setTitle(cancel?"Hủy lịch đã đặt?":"Đặt phòng học mẫu?")
                .setMessage(room.id+" · "+room.name+"\n"+room.wing.name+"\nThứ Hai · "+Campus.SLOTS[at])
                .setNegativeButton("Quay lại",(d,w)->detail(room)).setPositiveButton("Xác nhận",(d,w)->{
                    if(cancel)state.cancel(room,at);
                    else if(!state.book(room,at)){detail(room);return;}
                    state.slot=at;host.locate(room);
                    Toast.makeText(host,cancel?"Đã hủy lịch "+room.id:"Đã đặt "+room.id,Toast.LENGTH_SHORT).show();
                }));
    }
    void bookings(){
        ArrayList<Campus.Room> rooms=new ArrayList<>();ArrayList<Integer> slots=new ArrayList<>();ArrayList<String> labels=new ArrayList<>();
        for(int at=0;at<Campus.SLOTS.length;at++)for(Campus.Room r:state.campus.rooms){
            if(state.status(r,at)!=3)continue;
            rooms.add(r);slots.add(at);labels.add(Campus.SLOTS[at]+"  ·  "+r.id+"\n"+r.name+" · "+r.wing.name);
        }
        AlertDialog.Builder b=new AlertDialog.Builder(host).setTitle("Lịch của tôi · Thứ Hai").setNegativeButton("Đóng",null);
        if(rooms.isEmpty())b.setMessage("Bạn chưa đặt phòng cho ngày học mẫu.");
        else b.setItems(labels.toArray(new String[0]),(d,i)->{
            state.slot=slots.get(i);host.locate(rooms.get(i));detail(rooms.get(i));
        });
        show("bookings",b);
    }
    void save(Bundle b){
        b.putString("page",page);b.putString("room",roomId);b.putString("draft",draft);
        b.putInt("draftType",draftType);b.putInt("draftStatus",draftStatus);b.putInt("pendingSlot",pendingSlot);
    }
    void restore(Bundle b){
        Campus.Room room=state.campus.byId.get(b.getString("room"));
        switch(b.getString("page","")){
            case "detail": if(room!=null)detail(room);break;
            case "confirm": if(room!=null)confirm(room,b.getInt("pendingSlot"));break;
            case "legend": legend();break;
            case "filters": filterForm(b.getInt("draftType"),b.getInt("draftStatus"));break;
            case "search": searchForm(b.getString("draft",""));break;
            case "bookings": bookings();break;
        }
    }
}
