package studio.stillframe;
import android.graphics.*;
import android.hardware.camera2.*;
import android.hardware.camera2.params.*;
import android.media.*;
import android.os.*;
import android.util.*;
import android.view.*;
import android.widget.FrameLayout;
import android.content.*;
import android.net.Uri;
import android.provider.MediaStore;
import java.io.*;
import java.nio.*;
import java.util.*;

class Lens {
 final Main a;
 final Handler ui=new Handler(Looper.getMainLooper());
 CameraDevice device;
 CameraCaptureSession session;
 CameraCharacteristics cc;
 ImageReader jpeg,raw;
 Surface surface;
 Size preview,full;
 int angle,ev;
 boolean closed,shooting,torch,ready,highMode;
 TotalCaptureResult metadata;
 Image negative;
 byte[] bytes;
 RectF crop; int ratio;
 String name;
 Lens(Main owner){a=owner;}
 long area(Size s){return (long)s.getWidth()*s.getHeight();}
 Size largest(Size[] sizes){
  return Collections.max(Arrays.asList(sizes),(x,y)->Long.compare(area(x),area(y)));
 }
 void open(){
  try{
   CameraManager manager=a.getSystemService(CameraManager.class);
   String id=null;
   for(String key:manager.getCameraIdList()){
    CameraCharacteristics info=manager.getCameraCharacteristics(key);
    if(info.get(CameraCharacteristics.LENS_FACING)!=CameraCharacteristics.LENS_FACING_BACK)continue;
    if(id==null){id=key;cc=info;}
    boolean supported=false;
    for(int cap:info.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES))
     if(cap==CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_RAW)supported=true;
    if(supported){id=key;cc=info;break;}
   }
   if(id==null)throw new Exception();
   StreamConfigurationMap map=cc.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
   Size[] rs=map.getOutputSizes(ImageFormat.RAW_SENSOR);
   a.canRaw=rs!=null&&rs.length>0;
   if(!a.canRaw)a.wantRaw=false;
   a.labels();
   angle=(cc.get(CameraCharacteristics.SENSOR_ORIENTATION)-90*a.getWindowManager().getDefaultDisplay().getRotation()+360)%360;
   full=largest(map.getOutputSizes(ImageFormat.JPEG));
   Size[] high=map.getHighResolutionOutputSizes(ImageFormat.JPEG);
   if(high!=null&&high.length>0&&area(largest(high))>area(full)&&!a.wantRaw&&!a.standardOnly){full=largest(high);highMode=true;}
   double score=-1e9;
   for(Size s:map.getOutputSizes(SurfaceTexture.class)){
    double rank=-Math.abs(s.getWidth()/(double)s.getHeight()-full.getWidth()/(double)full.getHeight())*100+area(s)/1e6-(s.getWidth()>1920||s.getHeight()>1080?1000:0);
    if(rank>score){score=rank;preview=s;}
   }
   SurfaceTexture texture=a.live.getSurfaceTexture();
   texture.setDefaultBufferSize(preview.getWidth(),preview.getHeight());
   surface=new Surface(texture);
   transform();
   jpeg=ImageReader.newInstance(full.getWidth(),full.getHeight(),ImageFormat.JPEG,2);
   jpeg.setOnImageAvailableListener(r->{
    if(closed)return;
    try(Image im=r.acquireNextImage()){
     if(im==null)return;
     ByteBuffer b=im.getPlanes()[0].getBuffer();bytes=new byte[b.remaining()];b.get(bytes);finish();
    }catch(Exception e){fail();}
   },ui);
   if(a.wantRaw){
    Size s=largest(rs);raw=ImageReader.newInstance(s.getWidth(),s.getHeight(),ImageFormat.RAW_SENSOR,2);
    raw.setOnImageAvailableListener(r->{if(!closed&&r==raw&&shooting){try{negative=r.acquireNextImage();finish();}catch(IllegalStateException e){timeout.run();}}},ui);
   }
   manager.openCamera(id,new CameraDevice.StateCallback(){
    public void onOpened(CameraDevice d){
     if(closed){d.close();return;}device=d;
     ArrayList<Surface> outputs=new ArrayList<>();outputs.add(surface);outputs.add(jpeg.getSurface());
     if(raw!=null)outputs.add(raw.getSurface());
     try{d.createCaptureSession(outputs,new CameraCaptureSession.StateCallback(){
      public void onConfigured(CameraCaptureSession s){if(closed){s.close();return;}session=s;repeat();if(!closed){ready=true;a.guide.reset();}}
      public void onConfigureFailed(CameraCaptureSession s){fail();}
     },ui);}catch(Exception e){fail();}
    }
    public void onDisconnected(CameraDevice d){d.close();fail();}
    public void onError(CameraDevice d,int code){d.close();fail();}
   },ui);
  }catch(Exception e){fail();}
 }
 void transform(){
  int vw=a.live.getWidth(),vh=a.live.getHeight();
  if(vw<=0||vh<=0||preview==null||cc==null)return;
  int rotation=a.getWindowManager().getDefaultDisplay().getRotation();
  int sensor=cc.get(CameraCharacteristics.SENSOR_ORIENTATION);
  boolean front=cc.get(CameraCharacteristics.LENS_FACING)==CameraCharacteristics.LENS_FACING_FRONT;
  angle=front?(sensor+rotation*90)%360:(sensor-rotation*90+360)%360;
  // Camera2Basic's display-rotation transform keeps TextureView and the capture
  // orientation independent. The sensor angle belongs to still capture metadata.
  Matrix matrix=new Matrix();
  float cx=vw/2f,cy=vh/2f;
  if(rotation==Surface.ROTATION_90||rotation==Surface.ROTATION_270){
   RectF viewRect=new RectF(0,0,vw,vh);
   RectF bufferRect=new RectF(0,0,preview.getHeight(),preview.getWidth());
   bufferRect.offset(cx-bufferRect.centerX(),cy-bufferRect.centerY());
   matrix.setRectToRect(viewRect,bufferRect,Matrix.ScaleToFit.FILL);
   float scale=Math.max(vh/(float)preview.getHeight(),vw/(float)preview.getWidth());
   matrix.postScale(scale,scale,cx,cy);
   matrix.postRotate(90f*(rotation-2),cx,cy);
  }else if(rotation==Surface.ROTATION_180){
   matrix.postRotate(180,cx,cy);
  }
  ViewGroup.LayoutParams params=a.live.getLayoutParams();
  if(params.width!=-1||params.height!=-1){params.width=-1;params.height=-1;
   if(params instanceof FrameLayout.LayoutParams)((FrameLayout.LayoutParams)params).gravity=Gravity.CENTER;
   a.live.setLayoutParams(params);
  }
  a.live.setRotation(0);
  a.live.setTransform(matrix);
 } void settings(CaptureRequest.Builder b){
  for(int mode:cc.get(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES))
   if(mode==CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)b.set(CaptureRequest.CONTROL_AF_MODE,mode);
  b.set(CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION,ev);
  if(torch)b.set(CaptureRequest.FLASH_MODE,CaptureRequest.FLASH_MODE_TORCH);
 }
 void repeat(){
  try{
   CaptureRequest.Builder b=device.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
   b.addTarget(surface);settings(b);session.setRepeatingRequest(b.build(),null,ui);
  }catch(Exception e){fail();}
 }
 void light(){
  if(!ready)return;
  if(!Boolean.TRUE.equals(cc.get(CameraCharacteristics.FLASH_INFO_AVAILABLE))){a.toast("Light unavailable");return;}
  torch=!torch;a.labels();repeat();
 }
 void exposure(int sign){
  if(!ready)return;
  ev=cc.get(CameraCharacteristics.CONTROL_AE_COMPENSATION_RANGE).clamp(ev+sign);
  a.note.setText(String.format("Exposure  %+.1f EV",ev*cc.get(CameraCharacteristics.CONTROL_AE_COMPENSATION_STEP).floatValue()));repeat();
 }
 final Runnable timeout=this::recoverShot; void recoverShot(){
  if(closed||!shooting)return;
  if(bytes==null){fail();return;}
  if(negative!=null){negative.close();negative=null;}
  if(raw!=null){raw.close();raw=null;a.toast("RAW unavailable for this shot. Saving JPEG.");}
  finish();
 };
 void shoot(){
  if(!ready||shooting)return;
  shooting=true;a.note.setText("Capturing…");name="Stillframe_"+System.currentTimeMillis();
  float w=a.stage.getWidth(),h=a.stage.getHeight();
  float pw=angle%180==0?preview.getWidth():preview.getHeight(),ph=angle%180==0?preview.getHeight():preview.getWidth();
  float scale=Math.max(w/pw,h/ph);
  ratio=a.ratio;crop=new RectF(a.guide.box);crop.offset((pw*scale-w)/2,(ph*scale-h)/2);
  crop.set(crop.left/(pw*scale),crop.top/(ph*scale),crop.right/(pw*scale),crop.bottom/(ph*scale));
  try{
   CaptureRequest.Builder b=device.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE);
   b.addTarget(jpeg.getSurface());if(raw!=null)b.addTarget(raw.getSurface());
   settings(b);b.set(CaptureRequest.JPEG_ORIENTATION,angle);b.set(CaptureRequest.JPEG_QUALITY,(byte)98);
   session.capture(b.build(),new CameraCaptureSession.CaptureCallback(){
    public void onCaptureCompleted(CameraCaptureSession s,CaptureRequest q,TotalCaptureResult result){metadata=result;finish();}
    public void onCaptureFailed(CameraCaptureSession s,CaptureRequest q,CaptureFailure reason){if(shooting)timeout.run();}
   },ui);
   ui.postDelayed(timeout,15000);
  }catch(Exception e){fail();}
 }
 interface Writer{void write(OutputStream out)throws Exception;}
 void store(String ext,String type,Writer writer)throws Exception{
  ContentResolver resolver=a.getContentResolver();ContentValues v=new ContentValues();
  v.put("_display_name",name+ext);v.put("relative_path","Pictures/Stillframe");v.put("mime_type",type);v.put("is_pending",1);
  Uri uri=resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,v);
  if(uri==null)throw new IOException();
  try{
   try(OutputStream o=resolver.openOutputStream(uri)){writer.write(o);}
   v.clear();v.put("is_pending",0);if(resolver.update(uri,v,null,null)==0)throw new IOException();
  }catch(Exception e){resolver.delete(uri,null,null);throw e;}
 }
 void finish(){
  if(closed||!shooting||bytes==null||(raw!=null&&(metadata==null||negative==null)))return;
  ui.removeCallbacks(timeout);shooting=false;ready=false;
  Image im=negative;negative=null;
  ImageReader held=raw;raw=null;
  a.note.setText("Saving original…");
  new Thread(()->{
   String message="";
   if(im!=null){
    try(DngCreator d=new DngCreator(cc,metadata)){
     d.setOrientation(new int[]{1,6,3,8}[angle/90]);store(".dng","image/x-adobe-dng",o->d.writeImage(o,im));message="DNG saved. ";
    }catch(Exception e){message="DNG failed. ";}
    finally{im.close();held.close();}
   }
   try{store(".jpg","image/jpeg",o->o.write(bytes));message+="Full JPEG saved.";}catch(Exception e){message+="JPEG save failed.";}
   String status=message;
   try{
    Bitmap bitmap=ImageDecoder.decodeBitmap(ImageDecoder.createSource(ByteBuffer.wrap(bytes)),(decoder,info,src)->{
     decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
     int w=info.getSize().getWidth(),h=info.getSize().getHeight();
     double scale=Math.min(1,Math.sqrt(12000000.0/((double)w*h)));
     w=(int)(w*scale);h=(int)(h*scale);decoder.setTargetSize(w,h);
     int rw=new int[]{3,4,1,9}[ratio],rh=new int[]{4,5,1,16}[ratio];
     int unit=Math.max(1,Math.min(Math.min(w/rw,h/rh),Math.round(Math.min(crop.width()*w/rw,crop.height()*h/rh))));
     int cw=unit*rw,ch=unit*rh;
     int left=Math.max(0,Math.min(w-cw,Math.round(crop.centerX()*w-cw*.5f)));
     int top=Math.max(0,Math.min(h-ch,Math.round(crop.centerY()*h-ch*.5f)));
     decoder.setCrop(new Rect(left,top,left+cw,top+ch));
    });
    ui.post(()->{if(!closed){a.toast(status);a.edit(bitmap);}});
   }catch(Exception|OutOfMemoryError e){ui.post(()->{if(!closed){a.toast(status+" Editor unavailable.");a.stop();a.start();}});}
  }).start();
 }
 void fail(){
  if(closed)return;
  if(highMode&&!ready){a.standardOnly=true;a.stop();a.toast("Using largest standard JPEG size");ui.post(a::start);return;} boolean retry=a.wantRaw;
  a.stop();a.wantRaw=false;a.labels();
  if(retry){a.toast("RAW session failed. Switching to JPEG.");ui.post(a::start);}
  else a.note.setText("Camera failed · Tap here to retry");
 }
 void close(){
  ui.removeCallbacks(timeout);closed=true;ready=false;
  if(session!=null)session.close();
  if(device!=null)device.close();
  if(negative!=null)negative.close();
  if(raw!=null)raw.close();
  if(jpeg!=null)jpeg.close();
  if(surface!=null)surface.release();
 }
}
