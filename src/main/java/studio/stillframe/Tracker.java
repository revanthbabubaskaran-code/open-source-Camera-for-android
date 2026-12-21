package studio.stillframe;
import android.graphics.*;
import android.media.FaceDetector;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

final class Tracker {
 final Main a;
 final ExecutorService worker=Executors.newSingleThreadExecutor();
 final AtomicBoolean running=new AtomicBoolean();
 int mode,epoch;
 long last;
 volatile float x=.5f,y=.5f;
 final int W=192,H=256;
 float[] model;
 FaceDetector detector;
 Tracker(Main owner){a=owner;}
 void set(int n){
  mode=n;epoch++;model=null;a.labels();
  if(n==0)a.guide.reset();
  else {x=a.guide.box.centerX()/a.stage.getWidth();y=a.guide.box.centerY()/a.stage.getHeight();
   a.note.setText(n==1?"Looking for a face…":"Tap the subject to learn its colors");}
 }
 void tap(float u,float v){
  x=u/a.stage.getWidth();y=v/a.stage.getHeight();model=null;epoch++;
 }
 void status(String text){if(!text.contentEquals(a.note.getText()))a.note.setText(text);} void update(){
  long now=android.os.SystemClock.uptimeMillis();
  if(worker.isShutdown()||mode==0||a.camera==null||!a.camera.ready||a.camera.shooting||now-last<140||!running.compareAndSet(false,true))return;
  last=now;int token=epoch,kind=mode;
  Bitmap b=a.live.getBitmap(W,H);
  if(b==null){running.set(false);return;}
  float cx=x,cy=y;float[] learned=model;
  float aspect=a.live.getWidth()/(float)a.live.getHeight();
  worker.execute(()->{
   try{
    float[] point=null;float[] weights=learned;
    if(kind==1){
     int height=Math.max(32,Math.round(W/aspect));
     Bitmap rgb=Bitmap.createBitmap(W,height,Bitmap.Config.RGB_565);
     new Canvas(rgb).drawBitmap(b,null,new Rect(0,0,W,height),new Paint(3));
     if(detector==null||height!=oldHeight){detector=new FaceDetector(W,height,5);oldHeight=height;}
     FaceDetector.Face[] faces=new FaceDetector.Face[5];int n=detector.findFaces(rgb,faces);
     double best=Double.MAX_VALUE;
     for(int i=0;i<n;i++){
      PointF p=new PointF();faces[i].getMidPoint(p);float u=p.x/W,v=p.y/height;
      double d=Math.hypot(cx-u,cy-v);
      if(d<best){best=d;point=new float[]{u,v};}
     }
     rgb.recycle();
    }else{
     int[] pixels=new int[W*H];b.getPixels(pixels,0,W,0,0,W,H);
     Subject subject=new Subject(W,H);subject.input(pixels);
     int ox=Math.min(W-1,Math.round(cx*W)),oy=Math.min(H-1,Math.round(cy*H));
     if(weights==null){weights=new float[101];subject.train(weights,ox,oy,30);}
     point=subject.locate(weights,ox,oy);    }
    float[] result=point,trained=weights;
    a.runOnUiThread(()->{
     if(token!=epoch||a.camera==null||!a.camera.ready||a.camera.shooting)return;
     model=trained;
     if(result==null){status(kind==1?"Looking for a face…":"Lost subject · Tap again");return;}
     x+=.72f*(result[0]-x);y+=.72f*(result[1]-y);
     float width=Math.min(a.guide.box.width(),.8f*Math.min(a.stage.getWidth(),a.stage.getHeight()*aspectForGuide()));
     a.guide.place(x*a.stage.getWidth(),y*a.stage.getHeight()+(kind==1?width/aspectForGuide()*.17f:0),width);
     status(kind==1?"Following face · Tap to switch":"Following subject · Tap to switch");
    });
   }catch(RuntimeException e){a.runOnUiThread(()->{if(epoch==token){set(0);a.toast("Tracking unavailable");}});}
   finally{b.recycle();running.set(false);}
  });
 }
 int oldHeight;
 float aspectForGuide(){return a.aspects[a.ratio];}
}


