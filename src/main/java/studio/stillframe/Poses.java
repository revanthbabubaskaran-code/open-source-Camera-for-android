package studio.stillframe;
import android.app.*;
import android.graphics.*;
import android.view.*;
import android.widget.*;
class Poses {
 final Main a;
 int selected=-1,group;
 Poses(Main owner){a=owner;}
 static final String[] stance={"Neutral","Wide stance","Cross ankles","Step forward","Lean left","Lean right","Side kick","On tiptoe","Lunge","Seated","Kneeling","Walking"};
 static final String[] arms={"Relax","Hand on hip","Both hips","Brush hair","Reach up","Open wide","Fold arms","Wave","Frame face","Hands together","High V","Stretch left","Touch shoulder","Point right","Salute","Hold lapels","Behind head","One arm out"};
 // Each row gives elbow and wrist coordinates on the right side.
 static final int[][] hand={{18,44,19,60},{26,42,12,51},{26,26,11,12},{19,15,21,0},{30,31,46,31},{19,45,-7,39},{29,29,30,13},{22,29,9,20},{14,44,0,50},{26,17,37,5},{18,39,-9,29},{16,42,6,33},{28,22,6,13},{25,24,6,19},{32,33,47,40}};
 static final int[][] pairs={{0,0},{0,1},{1,1},{2,0},{0,3},{4,4},{5,5},{1,6},{7,7},{8,8},{9,9},{3,1},{10,0},{1,4},{0,12},{11,11},{13,13},{14,0}};
 // Waist offset, waist level, knees and ankles.
 static final int[][] legs={{0,54,-8,74,-9,94,8,74,9,94},{0,54,-15,73,-23,92,15,73,23,92},{0,54,-3,74,6,94,3,74,-6,94},{0,54,-14,71,-9,91,8,74,14,94},{7,54,-7,74,-15,94,14,74,14,94},{-7,54,-14,74,-14,94,7,74,15,94},{0,54,-8,74,-9,94,23,66,39,56},{0,51,-9,71,-9,91,9,71,9,91},{0,60,-23,73,-23,94,16,76,32,92},{0,68,-23,72,-20,93,23,72,20,93},{0,68,-18,84,-2,94,18,84,2,94},{0,54,-14,73,-23,92,17,71,9,90}};
 void show(){
  String[] items=new String[13];items[0]="Clear overlay";
  System.arraycopy(stance,0,items,1,12);
  new AlertDialog.Builder(a).setTitle("Choose a stance").setItems(items,(d,i)->{
   if(i==0){selected=-1;a.guide.invalidate();a.labels();return;}
   group=i-1;gallery();
  }).show();
 }
 void gallery(){
  GridLayout grid=new GridLayout(a);grid.setColumnCount(3);
  ScrollView scroll=new ScrollView(a);scroll.addView(grid);
  AlertDialog dialog=new AlertDialog.Builder(a).setTitle(stance[group]).setView(scroll).setNegativeButton("Back",(d,k)->show()).create();
  for(int i=0;i<18;i++){
   final int id=group*18+i;
   LinearLayout cell=new LinearLayout(a);cell.setOrientation(1);
   View art=new View(a){protected void onDraw(Canvas c){drawPose(c,new RectF(0,0,getWidth(),getHeight()),id);}};
   cell.addView(art,-1,a.dp(108));
   TextView label=new TextView(a);label.setText(arms[i]);label.setGravity(17);label.setTextSize(12);cell.addView(label,-1,a.dp(38));
   GridLayout.LayoutParams params=new GridLayout.LayoutParams(GridLayout.spec(i/3),GridLayout.spec(i%3,1f));params.width=0;
   grid.addView(cell,params);cell.setOnClickListener(v->{selected=id;a.labels();a.guide.invalidate();dialog.dismiss();a.note.setText(stance[id/18]+" · "+arms[id%18]);});
  }
  dialog.show();
 }
 void drawPose(Canvas c,RectF box,int id){
  if(id<0)return;
  int[] l=legs[id/18],p=pairs[id%18];float dy=l[1]-54;
  float s=Math.min(box.width(),box.height())/104;
  c.save();c.translate(box.centerX(),box.centerY()-50*s);c.scale(s,s);
  Paint pen=new Paint(1);pen.setStrokeCap(Paint.Cap.ROUND);pen.setStrokeJoin(Paint.Join.ROUND);pen.setStyle(Paint.Style.STROKE);
  Path path=new Path();path.moveTo(0,23+dy);path.lineTo(0,29+dy);path.lineTo(l[0],l[1]);
  path.moveTo(-14,29+dy);path.lineTo(14,29+dy);path.moveTo(l[0]-8,l[1]);path.lineTo(l[0]+8,l[1]);
  for(int i=0;i<2;i++){
   int sign=2*i-1,k=2+i*4;int[] h=hand[p[i]];
   path.moveTo(sign*14,29+dy);path.lineTo(sign*h[0],h[1]+dy);path.lineTo(sign*h[2],h[3]+dy);
   path.moveTo(l[0]+sign*8,l[1]);path.lineTo(l[k],l[k+1]);path.lineTo(l[k+2],l[k+3]);path.lineTo(l[k+2]+sign*5,l[k+3]+2);
  }
  for(int j=0;j<2;j++){
   pen.setColor(j==0?0x88000000:0xd0d6fb79);pen.setStrokeWidth(j==0?4:2);
   c.drawOval(-8,5+dy,8,23+dy,pen);c.drawPath(path,pen);
  }
  c.restore();
 }
}
