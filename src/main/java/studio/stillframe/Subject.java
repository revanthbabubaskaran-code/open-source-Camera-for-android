package studio.stillframe;
import java.util.Arrays;

/** Online logistic classifier trained on a selected patch and its surroundings. */
final class Subject {
 final int w,h;
 final float[] planes;
 final float[] f=new float[101];
 Subject(int width,int height){w=width;h=height;planes=new float[w*h*4];}
 void input(int[] pixels){
  for(int i=0;i<pixels.length;i++){
   int c=pixels[i];float r=(c>>16)&255,g=(c>>8)&255,b=c&255;
   planes[i*4]=(r-128)/128;planes[i*4+1]=(g-128)/128;planes[i*4+2]=(b-128)/128;
   planes[i*4+3]=i<w||i%w==0?0:Math.abs(planes[i*4+1]-planes[(i-1)*4+1])+Math.abs(planes[i*4+1]-planes[(i-w)*4+1]);
  }
 }
 float score(float[] weights,int cx,int cy){
  int k=0;float s=weights[100];
  for(int y=-10;y<=10;y+=5)for(int x=-10;x<=10;x+=5){
   int i=4*(Math.min(h-1,Math.max(0,cy+y))*w+Math.min(w-1,Math.max(0,cx+x)));
   for(int j=0;j<4;j++){f[k]=planes[i+j];s+=weights[k]*f[k];k++;}
  }
  f[100]=1;return s;
 }
 void train(float[] weights,int x,int y,int rounds){
  for(int n=0;n<rounds;n++)for(int j=0;j<16;j++){
   boolean positive=j%2==0;
   double angle=j*Math.PI/8+n*.36;
   int r=positive?n%3:15+n%15;
   int u=x+(int)Math.round(Math.cos(angle)*r),v=y+(int)Math.round(Math.sin(angle)*r);
   if(u<0||u>=w||v<0||v>=h)continue;
   float s=score(weights,u,v);
   float step=.035f*((positive?1:0)-(float)(1/(1+Math.exp(-s))));
   for(int k=0;k<weights.length;k++)weights[k]=weights[k]*.9999f+step*f[k];
  }
 }
 float[] locate(float[] weights,int ox,int oy){
  float best=-Float.MAX_VALUE;int bx=ox,by=oy;
  for(int y=Math.max(0,oy-36);y<Math.min(h,oy+37);y+=2)
   for(int x=Math.max(0,ox-36);x<Math.min(w,ox+37);x+=2){
    float s=score(weights,x,y)-.0015f*((x-ox)*(x-ox)+(y-oy)*(y-oy));
    if(s>best){best=s;bx=x;by=y;}
   }
  if(best<.4f)return null;
  if(best>1.5f)train(weights,bx,by,2);
  return new float[]{bx/(float)w,by/(float)h};
 }
}
