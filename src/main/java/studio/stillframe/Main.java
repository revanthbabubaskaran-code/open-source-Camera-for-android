package studio.stillframe;
import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;

import android.view.*;
import android.widget.*;
import android.net.Uri;
import android.provider.MediaStore;

import java.io.*;

public class Main extends Activity {
 final int lime=0xffd6fb79, ink=0xff101212;
 LinearLayout root,bar;
 FrameLayout stage;
 TextureView live;
 Guide guide;
 Lens camera;
 boolean resumed,canRaw,wantRaw,standardOnly;
 TextView oneplus;
 TextView light,rawBtn,trackBtn,poseBtn,documentButton;
 Tracker tracker=new Tracker(this);
 Poses poses=new Poses(this);
 void labels(){
  if(light==null)return;
  light.setText(camera!=null&&camera.torch?"Light on":"Light off");
  rawBtn.setText(wantRaw?"RAW + JPG":"JPEG");
  trackBtn.setText(new String[]{"Track off","Face","Subject"}[tracker.mode]);
  poseBtn.setText(poses.selected<0?"Poses":"Pose "+(poses.selected+1));
 }
 TextView note,ratioButton;
 ImageView image;
 Bitmap original;
 int ratio,look,edge,adjust;
 boolean date,busy,documentMode;
 int[] edits=new int[4];
 String[] ratios={"3:4","4:5","1:1","9:16"};
 float[] aspects={.75f,.8f,1,.5625f};
 int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
 public void onCreate(Bundle b){
  super.onCreate(b);
  root=new LinearLayout(this);
  root.setOrientation(1);root.setBackgroundColor(ink);
  setContentView(root);
  root.setOnApplyWindowInsetsListener((v,i)->{
   v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;
  });
  screen();
  if(checkSelfPermission("android.permission.CAMERA")!=0)requestPermissions(new String[]{"android.permission.CAMERA"},1);
 }
 void row(int h){
  bar=new LinearLayout(this);bar.setGravity(17);
  root.addView(bar,-1,dp(h));
 }
 TextView button(String s,boolean active,Runnable action){
  TextView t=new TextView(this);t.setText(s);t.setGravity(17);
  t.setTextSize(13);t.setTypeface(Typeface.DEFAULT_BOLD);t.setTextColor(active?lime:0xffeeeeee);
  t.setOnClickListener(v->action.run());
  bar.addView(t,new LinearLayout.LayoutParams(0,-1,1));return t;
 }
 TextView railButton(LinearLayout rail,String text,boolean active,Runnable action){
  TextView t=new TextView(this);t.setText(text);t.setGravity(Gravity.CENTER);
  t.setTextSize(12);t.setTypeface(Typeface.DEFAULT_BOLD);t.setTextColor(active?lime:0xffeeeeee);
  t.setPadding(dp(3),dp(5),dp(3),dp(5));t.setOnClickListener(v->action.run());
  rail.addView(t,new LinearLayout.LayoutParams(-1,0,1));return t;
 }
 void screen(){
  root.removeAllViews();
  boolean landscape=getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE;
  root.setOrientation(landscape?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
  root.setBackgroundColor(ink);
  if(landscape){landscapeScreen();return;}
  row(46);
  button("STILLFRAME",true,()->toast("Drag to frame • Tap Scan for a suggested crop")).setLetterSpacing(.13f);
  ratioButton=button(ratios[ratio],false,()->{ratio=(ratio+1)%4;ratioButton.setText(ratios[ratio]);guide.reset();});
  light=button("Light off",false,()->{if(camera!=null)camera.light();});
  row(42);
  rawBtn=button("JPEG",false,()->{
   if(camera==null||!camera.ready||camera.shooting)return;
   if(!canRaw){toast("This rear camera does not offer RAW");return;}
   wantRaw=!wantRaw;stop();labels();start();
  });
  trackBtn=button("Track off",true,()->tracker.set((tracker.mode+1)%3));
  poseBtn=button("Poses",false,poses::show);labels();
    row(40);oneplus=button("Camera",false,()->{if(camera==null)start();else toast("Stillframe camera is active");});
  row(40);documentButton=button("Document scanner",false,()->toggleDocumentMode());
  stage=new FrameLayout(this);stage.setBackgroundColor(Color.BLACK);
  root.addView(stage,new LinearLayout.LayoutParams(-1,0,1));
  live=new TextureView(this);stage.addView(live);
  guide=new Guide();stage.addView(guide);
  live.setSurfaceTextureListener(new TextureView.SurfaceTextureListener(){
   public void onSurfaceTextureAvailable(SurfaceTexture s,int w,int h){start();}
   public void onSurfaceTextureSizeChanged(SurfaceTexture s,int w,int h){if(camera!=null&&camera.preview!=null)camera.transform();}
   public boolean onSurfaceTextureDestroyed(SurfaceTexture s){stop();return true;}
   public void onSurfaceTextureUpdated(SurfaceTexture s){tracker.update();}
  });
  row(34);note=button("Drag to frame  /  Scan for a suggestion",true,()->{
   if(checkSelfPermission("android.permission.CAMERA")!=0){
    if(shouldShowRequestPermissionRationale("android.permission.CAMERA"))requestPermissions(new String[]{"android.permission.CAMERA"},1);
    else startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));
   }else{guide.reset();start();}
  });
  row(46);button("− EV",false,()->ev(-1));button("Scan",true,()->scan());button("+ EV",false,()->ev(1));
  row(88);button("Import",false,()->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*"),2));
  View shutter=new View(this);GradientDrawable d=new GradientDrawable();d.setShape(1);d.setColor(lime);d.setStroke(dp(4),Color.WHITE);shutter.setBackground(d);
  shutter.setContentDescription("Take photo");bar.addView(shutter,dp(68),dp(68));shutter.setOnClickListener(v->capture());
  button("Reset",false,()->tracker.set(0));
 }
 void landscapeScreen(){
  stage=new FrameLayout(this);stage.setBackgroundColor(Color.BLACK);
  root.addView(stage,new LinearLayout.LayoutParams(0,-1,1));
  live=new TextureView(this);stage.addView(live,new FrameLayout.LayoutParams(-1,-1));
  guide=new Guide();stage.addView(guide,new FrameLayout.LayoutParams(-1,-1));
  live.setSurfaceTextureListener(new TextureView.SurfaceTextureListener(){
   public void onSurfaceTextureAvailable(SurfaceTexture s,int w,int h){start();}
   public void onSurfaceTextureSizeChanged(SurfaceTexture s,int w,int h){if(camera!=null)camera.transform();}
   public boolean onSurfaceTextureDestroyed(SurfaceTexture s){stop();return true;}
   public void onSurfaceTextureUpdated(SurfaceTexture s){tracker.update();}
  });
  LinearLayout rail=new LinearLayout(this);rail.setOrientation(LinearLayout.VERTICAL);rail.setGravity(Gravity.CENTER);rail.setBackgroundColor(ink);
  root.addView(rail,new LinearLayout.LayoutParams(dp(82),-1));
  buttonRail(rail,"FRAME",true,()->{});ratioButton=buttonRail(rail,ratios[ratio],false,()->{ratio=(ratio+1)%4;ratioButton.setText(ratios[ratio]);guide.reset();});
  light=buttonRail(rail,"Light off",false,()->{if(camera!=null)camera.light();});
  rawBtn=buttonRail(rail,wantRaw?"RAW+JPG":"JPEG",false,()->{
   if(camera==null||!camera.ready||camera.shooting)return;
   if(!canRaw){toast("RAW unavailable on this camera");return;}
   wantRaw=!wantRaw;stop();start();
  });
  trackBtn=buttonRail(rail,"Track off",false,()->{tracker.set((tracker.mode+1)%3);labels();});
  poseBtn=buttonRail(rail,"Poses",false,poses::show);
  documentButton=buttonRail(rail,documentMode?"Doc on":"Document",documentMode,()->toggleDocumentMode());
  buttonRail(rail,"− EV",false,()->ev(-1));
  buttonRail(rail,"−Scan+",true,()->scan());
  buttonRail(rail,"+ EV",false,()->ev(1));
  buttonRail(rail,"Import",false,()->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*"),2));
  TextView shutter=buttonRail(rail,"●",true,()->capture());shutter.setTextSize(28);shutter.setContentDescription("Take photo");
  buttonRail(rail,"Reset",false,()->tracker.set(0));
  note=new TextView(this);note.setText("Drag to frame / Scan for a suggestion");note.setGravity(Gravity.CENTER);note.setTextColor(lime);note.setTextSize(11);
  FrameLayout.LayoutParams status=new FrameLayout.LayoutParams(-1,dp(36),Gravity.BOTTOM);stage.addView(note,status);
 }
 TextView buttonRail(LinearLayout rail,String label,boolean active,Runnable action){
  TextView t=new TextView(this);t.setText(label);t.setGravity(Gravity.CENTER);t.setTextSize(12);
  t.setTypeface(Typeface.DEFAULT_BOLD);t.setTextColor(active?lime:0xffeeeeee);t.setPadding(dp(2),dp(4),dp(2),dp(4));
  t.setOnClickListener(v->action.run());rail.addView(t,new LinearLayout.LayoutParams(-1,0,1));return t;
 }
 protected void onResume(){super.onResume();resumed=true;start();}
 protected void onPause(){resumed=false;stop();super.onPause();}
 protected void onDestroy(){tracker.worker.shutdown();super.onDestroy();}
 public void onRequestPermissionsResult(int r,String[] p,int[] g){start();}
 void stop(){tracker.epoch++;tracker.model=null;if(camera!=null){camera.close();camera=null;}labels();}
 void start(){
  if(!resumed||original!=null||camera!=null||!live.isAvailable())return;
  if(checkSelfPermission("android.permission.CAMERA")!=0){note.setText("Tap to allow camera access or use Import");return;}
  camera=new Lens(this);camera.open();
 }
 void toggleDocumentMode(){
  documentMode=!documentMode;
  if(documentMode){tracker.set(0);ratio=0;ratioButton.setText(ratios[ratio]);guide.reset();note.setText("Document mode · align page and capture");toast("Document mode on. Tap again to exit.");}
  else note.setText("Drag to frame  /  Scan for a suggestion");
  if(documentButton!=null){documentButton.setText(documentMode?"Doc on":"Document scanner");documentButton.setTextColor(documentMode?lime:0xffeeeeee);}
 } void ev(int sign){if(camera!=null)camera.exposure(sign);} class Guide extends View{
  RectF box=new RectF();Paint pen=new Paint(1);
  float x,y;
  Guide(){super(Main.this);}
  void reset(){place(getWidth()/2f,getHeight()/2f,getWidth());if(note!=null)note.setText("Drag to frame  /  Scan for a suggestion");}
  protected void onSizeChanged(int a,int b,int c,int d){reset();}
  void place(float cx,float cy,float width){
   float a=aspects[ratio],w=Math.min(Math.min(getWidth(),getHeight()*a),Math.max(getWidth()*.28f,width)),h=w/a;
   float l=Math.max(0,Math.min(getWidth()-w,cx-w/2)),t=Math.max(0,Math.min(getHeight()-h,cy-h/2));
   box.set(l,t,l+w,t+h);invalidate();
  }
  public boolean onTouchEvent(MotionEvent e){
   float u=e.getX(),v=e.getY();
   if(e.getAction()==0){x=u;y=v;if(tracker.mode!=0)tracker.tap(u,v);}
   if(e.getAction()==2){
    if(e.getPointerCount()>1)place(box.centerX(),box.centerY(),Math.abs(u-e.getX(1)));
    else if(Math.hypot(x-u,y-v)>dp(8))place((x+u)/2,(y+v)/2,Math.max(Math.abs(x-u),Math.abs(y-v)*aspects[ratio]));
   }
   if(e.getAction()==1&&Math.hypot(x-u,y-v)<dp(8))place(u,v,box.width());
   return true;
  }
  protected void onDraw(Canvas c){
   c.save();c.clipOutRect(box);c.drawColor(0x99000000);c.restore();
   pen.setStyle(Paint.Style.STROKE);pen.setColor(0x70ffffff);
   for(int i=1;i<3;i++){
    float a=box.left+box.width()*i/3,b=box.top+box.height()*i/3;
    c.drawLine(a,box.top,a,box.bottom,pen);c.drawLine(box.left,b,box.right,b,pen);
   }
   pen.setColor(lime);pen.setStrokeWidth(dp(2));c.drawRect(box,pen);pen.setStrokeWidth(1);poses.drawPose(c,box,poses.selected);
  }
 }
 Bitmap frame(){
  Bitmap b=live.getBitmap();
  if(b==null)return null;
  return Bitmap.createBitmap(b,-live.getLeft(),-live.getTop(),stage.getWidth(),stage.getHeight());
 }
 void scan(){
  if(camera==null||!camera.ready)return;
  tracker.set(0);Bitmap b=frame();if(b==null)return;
  Bitmap small=Bitmap.createScaledBitmap(b,64,80,true);
  double sx=0,sy=0,sum=0,light=0;
  for(int y=1;y<80;y++)for(int x=1;x<64;x++){
   int l=Color.green(small.getPixel(x,y));light+=l;
   double w=Math.abs(l-Color.green(small.getPixel(x-1,y)))+Math.abs(l-Color.green(small.getPixel(x,y-1)));
   w=w*w+1;sx+=x*w;sy+=y*w;sum+=w;
  }
  guide.place((float)(sx/sum/64*b.getWidth()),(float)(sy/sum/80*b.getHeight()),b.getWidth()*.78f);
  note.setText(light/4977<70?"Low light  /  Try + EV":light/4977>195?"Bright scene  /  Try − EV":"Detail centered  /  Tap to reposition");
 }
 void capture(){if(camera!=null)camera.shoot();} protected void onActivityResult(int r,int result,Intent data){

  if(result!=RESULT_OK||data==null)return;
  try{
   edit(ImageDecoder.decodeBitmap(ImageDecoder.createSource(getContentResolver(),data.getData()),(decoder,info,source)->{
    decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
    int w=info.getSize().getWidth(),h=info.getSize().getHeight();
    double scale=Math.min(1,2400.0/Math.max(w,h));
    decoder.setTargetSize(Math.max(1,(int)(scale*w)),Math.max(1,(int)(scale*h)));
   }));
  }catch(Exception e){toast("Could not open this image");}
 }
 void edit(Bitmap photo){
  stop();root.setOrientation(LinearLayout.VERTICAL);original=photo;look=edge=adjust=0;date=false;edits=new int[4];
  root.removeAllViews();row(52);
  button("‹  Camera",false,()->leave());button("DARKROOM",true,()->{});button("Save",true,()->save());
  image=new ImageView(this);image.setScaleType(ImageView.ScaleType.FIT_CENTER);
  root.addView(image,new LinearLayout.LayoutParams(-1,0,1));
  row(52);
  for(String name:new String[]{"Clean","Superia","Dune","Frost","Noir","Faded"}){
   int j=bar.getChildCount();LinearLayout choices=bar;
   button(name,j==0,()->{look=j;select(choices,j);render();});
  }
  SeekBar slider=new SeekBar(this);slider.setMax(200);slider.setProgress(100);
  row(42);
  for(String name:new String[]{"Light","Contrast","Warmth","Color"}){
   int j=bar.getChildCount();LinearLayout choices=bar;
   button(name,j==0,()->{adjust=j;select(choices,j);slider.setProgress(100+edits[j]);});
  }
  root.addView(slider,-1,dp(42));
  slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar s,int n,boolean user){if(user){edits[adjust]=n-100;render();}}
   public void onStartTrackingTouch(SeekBar s){}
   public void onStopTrackingTouch(SeekBar s){}
  });
  row(54);
  button("Border · Off",false,()->{}).setOnClickListener(v->{
   edge=(edge+1)%4;((TextView)v).setText(new String[]{"Border · Off","White","Black","Ivory"}[edge]);render();
  });
  button("Date",false,()->{}).setOnClickListener(v->{date=!date;((TextView)v).setTextColor(date?lime:Color.WHITE);render();});
  button("Reset",false,()->edit(original));render();
 }
 void select(LinearLayout group,int index){
  for(int i=0;i<group.getChildCount();i++)((TextView)group.getChildAt(i)).setTextColor(i==index?lime:Color.WHITE);
 }
 ColorMatrixColorFilter filter(){
  float c=1+edits[1]*.007f+(look==4?.2f:look==5?-.25f:look==1?.04f:0);
  float t=edits[2]*.5f+(look==2?22:look==3?-18:look==1?7:0);
  float o=128*(1-c)+edits[0]+(look==5?14:look==1?3:0);
  ColorMatrix m=new ColorMatrix();m.setSaturation(Math.max(0,(look==4?0:look==5?.55f:look==2?.82f:look==1?1.08f:1)+edits[3]*.01f));
  m.postConcat(new ColorMatrix(new float[]{c*1.035f,0,0,0,o+t+2,0,c*.99f,0,0,o+t*.2f,0,0,c*.94f,0,o-t-2,0,0,0,1,0}));
  return new ColorMatrixColorFilter(m);
 }
 Bitmap preview;
 void render(){
  int w=original.getWidth(),h=original.getHeight();
  float scale=Math.min(1,960f/Math.max(w,h));
  int a=Math.max(1,Math.round(w*scale)),b=Math.max(1,Math.round(h*scale));
  if(preview==null||preview.getWidth()!=a||preview.getHeight()!=b)preview=Bitmap.createBitmap(a,b,Bitmap.Config.ARGB_8888);
  drawPhoto(preview);image.setImageBitmap(preview);image.invalidate();
 }
 void drawPhoto(Bitmap out){
  Canvas canvas=new Canvas(out);int w=out.getWidth(),h=out.getHeight();
  int pad=edge==0?0:Math.min(w,h)/23;
  canvas.drawColor(new int[]{Color.BLACK,Color.WHITE,Color.BLACK,0xfff3e8d1}[edge]);
  Paint p=new Paint(3);p.setColorFilter(filter());
  float scale=Math.min((w-2f*pad)/original.getWidth(),(h-2f*pad)/original.getHeight());
  float x=(w-original.getWidth()*scale)/2,y=(h-original.getHeight()*scale)/2;
  canvas.drawBitmap(original,null,new RectF(x,y,w-x,h-y),p);
  if(date){
   p.setColorFilter(null);p.setColor(0xffff9944);p.setTypeface(Typeface.MONOSPACE);p.setTextAlign(Paint.Align.RIGHT);
   p.setTextSize(Math.min(w,h)*.04f);p.setShadowLayer(3,1,1,Color.BLACK);
   canvas.drawText(new java.text.SimpleDateFormat("yy  MM  dd",java.util.Locale.US).format(new java.util.Date()),w-x-w*.04f,h-y-h*.04f,p);
  }
 }
 void save(){
  if(busy)return;
  Bitmap result;try{result=Bitmap.createBitmap(original.getWidth(),original.getHeight(),Bitmap.Config.ARGB_8888);drawPhoto(result);}catch(OutOfMemoryError e){toast("Insufficient memory for export");return;}busy=true;
  new Thread(()->{
   ContentResolver resolver=getContentResolver();Uri uri=null;
   try{
    ContentValues values=new ContentValues();values.put("_display_name","Stillframe_"+System.currentTimeMillis()+".jpg");
    values.put("mime_type","image/jpeg");values.put("relative_path","Pictures/Stillframe");values.put("is_pending",1);
    uri=resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values);
    try(OutputStream stream=resolver.openOutputStream(uri)){
     if(!result.compress(Bitmap.CompressFormat.JPEG,95,stream))throw new IOException();
    }
    values.clear();values.put("is_pending",0);if(resolver.update(uri,values,null,null)==0)throw new IOException();
    runOnUiThread(()->toast("Saved to Pictures/Stillframe"));
   }catch(Exception e){
    if(uri!=null)try{resolver.delete(uri,null,null);}catch(Exception ignored){}
    runOnUiThread(()->toast("Save failed. Check available storage."));
   }finally{runOnUiThread(()->busy=false);}
  }).start();
 }
 void leave(){original=null;image=null;preview=null;screen();}
 public void onBackPressed(){if(original!=null)leave();else super.onBackPressed();}
}




















