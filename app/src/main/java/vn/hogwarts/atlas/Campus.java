package vn.hogwarts.atlas;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Arrays;

final class Campus {
    static final float WIDTH=520, HEIGHT=650;
    static final int ASTRONOMY=0, CHARMS=1, DUNGEON=2, LIBRARY=3, GLASS=4, SCHOOL=5;
    static final String[] SLOTS={"08:00 – 09:30","10:00 – 11:30","13:30 – 15:00","15:30 – 17:00"};
    static final String[] TYPES={"Phòng học","Phòng Lab","Thư viện"};
    static final String[] STATES={"Trống","Có lớp","Bảo trì","Đã đặt"};
    static final String[] PREFIX={"TV","BC","DD","TL","NK","BH"};
    // Stable schedule and booking indices for room numbers 101 through 128.
    static final int ID_STRIDE=28;
    static final int ALL_LEAVES=(1<<6)-1;
    static final float STAIR_X=263, STAIR_Y=514, STAIR_HALF_HEIGHT=9;
    static final int HALL_X=281, HALL_Y=446, COURT_X=239, COURT_Y=316;
    static final int BRIDGE_X=320, BRIDGE_Y=245, LANDING_Y=216;
    // Each public passage starts at the Great Hall and ends at a wing entrance.
    static final class Wing {
        final String name;
        final int index, roomCount, tabHalfWidth, x,y,w,h;
        final float[] passage;
        final ArrayList<Room> rooms=new ArrayList<>();
        Wing(int index,String name,int roomCount,int tabHalfWidth,int x,int y,int w,int h,float... passage){
            this.index=index;this.name=name;this.roomCount=roomCount;this.tabHalfWidth=tabHalfWidth;this.x=x;this.y=y;this.w=w;this.h=h;this.passage=passage;
        }
        boolean body(float px,float py){return px>=x && px<=x+w && py>=y && py<=y+h;}
        boolean tab(float px,float py){
            if(index==DUNGEON)return Math.abs(px-STAIR_X)<=tabHalfWidth && Math.abs(py-STAIR_Y)<=STAIR_HALF_HEIGHT;
            float dy=py-(y-22);
            if(dy<0 || dy>19)return false;
            // Sloped ends meet at the widest point, ten units below the top.
            float extra=4*(dy<=10?dy/10:(19-dy)/9);
            return Math.abs(px-mid())<=tabHalfWidth+extra;
        }
        float glasshouseLeft(int house){return x+2+house*(w-4)/3f;}
        float glasshouseWidth(){return (w-4)/3f-3;}
        float mid(){return x+w*.5f;}
        int bit(){return 1<<index;}
    }
    final Wing[] wings={
        new Wing(ASTRONOMY,"Tháp Thiên văn",20,58,275,110,120,97,HALL_X,HALL_Y,COURT_X,HALL_Y,COURT_X,COURT_Y,BRIDGE_X,COURT_Y,BRIDGE_X,BRIDGE_Y,BRIDGE_X,LANDING_Y,335,LANDING_Y,335,207),
        new Wing(CHARMS,"Cánh Bùa chú",28,53,112,226,194,80,HALL_X,HALL_Y,COURT_X,HALL_Y,COURT_X,COURT_Y,209,316,209,306),
        new Wing(DUNGEON,"Hầm Độc dược",24,48,70,540,218,99,HALL_X,HALL_Y,COURT_X,HALL_Y,239,484,STAIR_X,484,STAIR_X,STAIR_Y,STAIR_X,528,179,528,179,540),
        new Wing(LIBRARY,"Thư viện",26,36,309,509,178,130,HALL_X,HALL_Y,COURT_X,HALL_Y,239,486,398,486,398,509),
        new Wing(GLASS,"Nhà kính",24,38,333,245,151,114,HALL_X,HALL_Y,COURT_X,HALL_Y,COURT_X,COURT_Y,321,316,321,302,333,302),
        new Wing(SCHOOL,"Cánh Biến hình",28,58,55,436,158,76,HALL_X,HALL_Y,COURT_X,HALL_Y,239,474,213,474)
    };
    static final class Room {
        final Wing wing;
        final int ordinal, department,type,capacity;
        final String id,number,name,searchable;
        final float x,y,width,height;
        final int doorSide;
        final float[] route;
        Room(Wing wing,int department,int n,String subject,int type,float x,float y,float w,float h,int door,float... inside){
            this.wing=wing;this.department=department;this.type=type;
            ordinal=department*ID_STRIDE+n;
            number=Integer.toString(101+n);id=PREFIX[department]+"-"+number;
            name=subject;capacity=(type==2?32:type==1?12:20)+4*((n%7)%3);
            this.x=x;this.y=y;width=w;height=h;doorSide=door;
            route=Arrays.copyOf(wing.passage,wing.passage.length+inside.length+2);
            System.arraycopy(inside,0,route,wing.passage.length,inside.length);
            route[route.length-2]=cx();route[route.length-1]=cy();
            searchable=fold(id+" "+name+" "+wing.name+" "+TYPES[type]);
        }
        float cx(){return x+width/2;}
        float cy(){return y+height/2;}
        boolean contains(float wx,float wy){return wx>=x && wx<=x+width && wy>=y && wy<=y+height;}
        int scheduled(int slot){
            if((ordinal+department)%23==11)return 2;
            return (ordinal*3+slot*5)%11<3?1:0;
        }
    }
    final ArrayList<Room> rooms=new ArrayList<>();
    final LinkedHashMap<String,Room> byId=new LinkedHashMap<>();
    Campus(){
        String[][] subjects = {
            {"Bản đồ sao","Thiên cầu","Quỹ đạo","Kính thiên văn","Đài quan sát","Lịch mặt trăng","Định vị sao"},
            {"Bùa chiếu sáng","Bùa triệu tập","Bùa bảo vệ","Bùa bay","Bùa mở khóa","Điều khiển đũa","Bùa im lặng"},
            {"Nhập môn Độc dược","Pha chế","Thảo dược liệu","Chiết xuất","Dược tính","Bảo quản","Giải độc"},
            {"Phòng đọc","Kho sách cổ","Bản thảo","Địa chí","Tra cứu","Cổ tự","Lịch sử pháp thuật"},
            {"Ươm giống","Rễ Nhân sâm","Cây thủy sinh","Dương xỉ","Bào tử","Phân loại lá","Độc thực vật"},
            {"Biến hình vật thể","Thuật hoàn nguyên","Hóa hình","Thực hành đũa","Biến đổi vật liệu","Phép thu nhỏ","Lý thuyết biến hình"}
        };
        for(int dep=0;dep<PREFIX.length;dep++){
            Wing wing=wings[dep];
            for(int n=0;n<wing.roomCount;n++){
                int type=dep==LIBRARY?2:dep==DUNGEON||dep==GLASS||n%7==4?1:0;
                Room r=place(wing,n,subjects[dep][n%7],type);
                wing.rooms.add(r);rooms.add(r);byId.put(r.id,r);
            }
        }
    }
    // A perimeter around an observatory or reading court, three glasshouses,
    // or two galleries flanking a shared cross-passage.
    private Room place(Wing a,int index,String subject,int type){
        float x=a.x,y=a.y,w=a.w,h=a.h;
        if(a.index==LIBRARY){
            // Two pairs of facing rows, with a continuous aisle from the north door.
            int half=index/13, inHalf=index%13;
            boolean outer=half==0 ? inHalf<7 : inHalf>=6;
            int bay=half==0 ? (outer?inHalf:inHalf-7) : (outer?inHalf-6:inHalf);
            boolean west=bay<3;
            int bays=west || !outer ? 3 : 4;
            float lane=a.mid(), step=(w/2-8)/bays;
            float rx=(west?x+4:lane+4)+(west?bay:bay-3)*step;
            float rh=(h-38)/4, aisle=y+(half==0 ? 4+rh+3 : h-4-rh-3);
            boolean north=(half==0)==outer;
            float ry=north?aisle-3-rh:aisle+3;
            return new Room(a,a.index,index,subject,type,rx,ry,step-1.5f,rh,north?2:0,
                    lane,aisle,rx+(step-1.5f)/2,aisle);
        }
        if(a.index==ASTRONOMY){
            int sides=4, across=a.roomCount/2-sides;
            float depth=18, cy=y+h/2, gate=a.mid();
            if(index<across*2){
                int bay=index%across;
                float step=(w-16)/across;
                float left=x+5+bay*step+(bay>=across/2?6:0);
                boolean top=index<across;float ry=top?y+4:y+h-depth-4;
                float aisle=top?ry+depth+4:ry-4;
                return new Room(a,a.index,index,subject,type,left,ry,step-1.4f,depth,top?2:0,
                        gate,cy,gate,aisle,left+(step-1.4f)/2,aisle);
            }
            int side=(index-2*across)/sides,bay=(index-2*across)%sides;
            float step=(h-depth*2-13)/sides,ry=y+depth+6+bay*step+(bay>=sides/2?3:0);
            float rx=side==0?x+3:x+w-depth-3,aisle=side==0?rx+depth+3:rx-3;
            return new Room(a,a.index,index,subject,type,rx,ry,depth,step-1.4f,side==0?1:3,
                    gate,cy,aisle,cy,aisle,ry+(step-1.4f)/2);
        }
        if(a.index==GLASS){
            int house=index/8, bay=index%4, side=(index%8)/4;
            float left=a.glasshouseLeft(house), center=left+a.glasshouseWidth()/2;
            float roomWidth=a.glasshouseWidth()/2-3.5f, step=(h-16)/4;
            float ry=y+3+bay*step+(bay>=2?10:0);
            float rx=side==0?left+1.5f:center+2;
            return new Room(a,a.index,index,subject,type,rx,ry,roomWidth,step-1.5f,side==0?1:3,
                    center,y+h/2,center,ry+(step-1.5f)/2);
        }
        int total=a.roomCount;
        int upper=(total+3)/4*2, band=index<upper?0:1, inBand=band==0?index:index-upper;
        int bays=(band==0?upper:total-upper)/2;
        int bay=inBand%bays, side=inBand/bays;
        float step=(w-13)/bays;
        float rx=x+3+bay*step+(bay>=bays/2?7:0);
        float aisle=y+h*(band==0?.25f:.75f), rh=h*.25f-4.25f;
        float ry=side==0?aisle-2-rh:aisle+2;
        float cross=x+3+(bays/2)*step+2.8f;
        float entryY=a.index==CHARMS?y+h:a.index==DUNGEON?y:y+h/2;
        float accessY=band==0?y+2:y+h-2;
        float entryX=a.index==SCHOOL?x+w:a.mid();
        return new Room(a,a.index,index,subject,type,rx,ry,step-1.4f,rh,side==0?2:0,
                entryX,entryY,x+w-1,entryY,x+w-1,accessY,cross,accessY,cross,aisle,rx+(step-1.4f)/2,aisle);
    }
    Room hit(float x,float y){
        for(int i=0;i<rooms.size();i++){Room r=rooms.get(i);if(r.contains(x,y))return r;}
        return null;
    }
    Wing leafAt(float x,float y,int open){
        for(Wing w:wings)if(w.tab(x,y) || (w.index!=DUNGEON && (open&w.bit())==0 && w.body(x,y)))return w;
        return null;
    }
    static String fold(String value){
        return Normalizer.normalize(value.toLowerCase(Locale.ROOT).replace('đ','d'),Normalizer.Form.NFD).replaceAll("\\p{M}+","");
    }
}
