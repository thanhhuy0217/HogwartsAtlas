package vn.hogwarts.atlas;

import android.content.SharedPreferences;
import android.os.Bundle;
import java.util.ArrayList;
import java.util.LinkedHashSet;

final class AtlasState {
    final Campus campus = new Campus();
    final LinkedHashSet<String> selected = new LinkedHashSet<>();
    private final SharedPreferences bookings;
    private final boolean[][] reserved = new boolean[Campus.PREFIX.length*Campus.ID_STRIDE][Campus.SLOTS.length];
    int slot, type = -1, status = -1;
    String query = "", folded = "";
    AtlasState(SharedPreferences bookings) { this.bookings = bookings;
        for (Campus.Room r : campus.rooms) for (int at=0; at<Campus.SLOTS.length; at++)
            reserved[r.ordinal][at] = bookings.contains(key(r, at));
    }
    void search(String text) { query = text.trim(); folded = Campus.fold(query); }
    int status(Campus.Room room, int at) {
        return reserved[room.ordinal][at] ? 3 : room.scheduled(at);
    }
    boolean matches(Campus.Room room) {
        return (type < 0 || type == room.type) && (status < 0 || status == status(room, slot)) && room.searchable.contains(folded);
    }
    int count() {
        int n = 0;
        for (Campus.Room r : campus.rooms) if (matches(r)) n++;
        return n;
    }
    private static String key(Campus.Room room, int at) { return room.id + "@" + at; }
    boolean book(Campus.Room room, int at) {
        if (status(room, at) != 0) return false;
        reserved[room.ordinal][at] = true;
        bookings.edit().putBoolean(key(room, at), true).apply();
        return true;
    }
    void cancel(Campus.Room room, int at) { reserved[room.ordinal][at] = false; bookings.edit().remove(key(room, at)).apply(); }
    void clearFilters() { type = status = -1; search(""); }
    Campus.Room lastSelected(){
        String last=null;
        for(String id:selected)last=id;
        return campus.byId.get(last);
    }
    void toggle(Campus.Room room) { if (!selected.remove(room.id)) selected.add(room.id); }
    void save(Bundle b) {
        b.putInt("slot", slot); b.putInt("type", type); b.putInt("status", status); b.putString("query", query);
        b.putStringArrayList("selected", new ArrayList<>(selected));
    }
    void restore(Bundle b) {
        slot = b.getInt("slot"); type = b.getInt("type",-1); status = b.getInt("status",-1); search(b.getString("query",""));
        ArrayList<String> ids = b.getStringArrayList("selected");
        if (ids != null) for (String id : ids) if (campus.byId.containsKey(id)) selected.add(id);
    }
}
