package vn.hogwarts.atlas;

import android.content.Context;
import android.os.Bundle;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Collections;

/** The active room and its schedule share a header. Only visible list rows need views. */
public final class SelectedRoomsList extends ListView {
    private final ArrayList<String> ids = new ArrayList<>();
    private Campus.Room active;

    public SelectedRoomsList(Context context, AttributeSet attrs) {
        super(context, attrs);
        setTag("selected-list");
        setItemsCanFocus(true);
        setDivider(null);
    }

    SelectedRoomsList(AtlasActivity host,Campus.Room active){
        this((Context) host, null);
        this.active=active;
        ids.addAll(host.state.selected);
        Collections.reverse(ids);
        host.ui.pad(this,8,0,8,0);

        LinearLayout header=host.ui.column();
        if(active==null){
            host.action(header,"Mở danh mục phòng","directory",host.dialogs::search);
        }else{
            RoomRow first=new RoomRow(host);
            first.bind(active);
            header.addView(first);
            host.dialogs.roomCard(header,active);
        }
        addHeaderView(header,null,false);
        int from=active==null?0:1;
        setAdapter(new ArrayAdapter<String>(host,android.R.layout.simple_list_item_1,ids.subList(from,ids.size())){
            @Override public View getView(int position,View recycled,ViewGroup parent){
                RoomRow row=recycled==null?new RoomRow(host):(RoomRow)recycled;
                row.bind(host.state.campus.byId.get(getItem(position)));
                return row;
            }
        });
    }

    private int firstTop(){
        return getChildCount()==0?0:getChildAt(0).getTop()-getPaddingTop();
    }
    void savePosition(Bundle b){
        if(ids.isEmpty() || getChildCount()==0)return;
        int index=getFirstVisiblePosition();
        b.putString("sheetActive",active.id);
        b.putString("sheetAnchor",ids.get(index));
        b.putInt("sheetItem",index);
        b.putInt("sheetTop",firstTop());
    }
    void restorePosition(Bundle b){
        if(active==null || !active.id.equals(b.getString("sheetActive",active.id)))return;
        int index=ids.indexOf(b.getString("sheetAnchor"));
        if(index<0)index=Math.min(b.getInt("sheetItem"),ids.size()-1);
        setSelectionFromTop(index,b.getInt("sheetTop",-b.getInt("sheetScroll")));
    }

    private static final class RoomRow extends LinearLayout {
        private final TextView title,details,remove;
        private Campus.Room room;
        RoomRow(AtlasActivity host){
            super(host);
            setMinimumHeight(host.ui.dp(52));
            setGravity(android.view.Gravity.CENTER_VERTICAL);
            title=host.ui.text("",13,AtlasActivity.INK,true);
            title.setMaxLines(2);
            host.ui.pad(title,4,0,4,0);
            title.setFocusable(true);
            title.setOnClickListener(v->host.locate(room));
            addView(title,host.ui.flex());
            details=host.action(this,"Lịch phòng","",()->host.dialogs.detail(room));
            remove=host.action(this,"×","",()->{host.state.selected.remove(room.id);host.refresh();});
        }
        void bind(Campus.Room r){
            room=r;
            title.setText(getResources().getString(R.string.room_label,r.id,r.name));
            title.setTag("locate-"+r.id);
            title.setContentDescription("Định vị "+r.id+" "+r.name);
            details.setTag("detail-"+r.id);
            remove.setTag("remove-"+r.id);
            remove.setContentDescription("Bỏ chọn "+r.id);
        }
    }
}
