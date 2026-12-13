package com.mir2.android;

import android.app.Activity;
import android.os.Bundle;
import android.os.Build;
import android.os.Environment;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;
import android.widget.FrameLayout;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Color;
import android.graphics.Rect;
import org.jootnet.m2client.graphics.GraphicsContext;
import org.jootnet.m2client.map.Map;
import org.jootnet.m2client.map.internal.Maps;
import org.jootnet.m2client.texture.Texture;
import java.io.File;

public final class MainActivity extends Activity {
    private static final String ROOT="/storage/emulated/0/mir2";
    private GameSurface game;
    private volatile boolean loadStarted;
    private TextView status;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().getDecorView().setSystemUiVisibility(5894|1024|512);
        FrameLayout root=new FrameLayout(this);
        game=new GameSurface();
        root.addView(game);
        status=new TextView(this); status.setTextColor(Color.WHITE); status.setBackgroundColor(0xcc202020);
        status.setText("正在检查素材目录…"); root.addView(status);
        setContentView(root);
        checkStorageAndLoad();
    }
    private boolean hasStorageAccess(){ if(Build.VERSION.SDK_INT>=30)return Environment.isExternalStorageManager(); if(Build.VERSION.SDK_INT>=23)return checkSelfPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE)==android.content.pm.PackageManager.PERMISSION_GRANTED; return true; }
    private void checkStorageAndLoad() {
        if(Build.VERSION.SDK_INT>=30 && !Environment.isExternalStorageManager()) {
            status.setText("需要允许访问所有文件，以读取 /storage/emulated/0/mir2
点击此处打开授权设置");
            status.setOnClickListener(v->{try { Intent i=new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:"+getPackageName())); startActivity(i); } catch(Exception e){startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));}});
            return;
        }
        if(Build.VERSION.SDK_INT<30 && Build.VERSION.SDK_INT>=23 && checkSelfPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE)!=android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.READ_EXTERNAL_STORAGE},7); return;
        }
        loadMap();
    }
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==7)checkStorageAndLoad();}
    @Override protected void onResume(){super.onResume();if(game!=null)game.resume();if(game!=null && !loadStarted && hasStorageAccess()) loadMap();}
    @Override protected void onPause(){if(game!=null)game.pause();super.onPause();}
    @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);checkStorageAndLoad();}
    private void loadMap() {
        if(loadStarted)return; loadStarted=true;
        status.setText("正在加载原生地图与素材…");
        new Thread(()->{
            File root=new File(ROOT);
            System.setProperty("org.jootnet.m2client.root",ROOT);
            System.setProperty("org.jootnet.m2client.data.dir",new File(root,"data").getPath());
            System.setProperty("org.jootnet.m2client.map.dir",new File(root,"map").getPath());
            System.setProperty("org.jootnet.m2client.wav.dir",new File(root,"wav").getPath());
            Map map=Maps.get("0");
            if(map!=null)map.move(333,330);
            runOnUiThread(()->{
                if(map==null){loadStarted=false;status.setText("地图加载失败：请检查 "+ROOT+" 下的 map/Map、data/Data 素材及地图编号 0");}
                else {status.setVisibility(View.GONE);game.setMap(map);}
            });
        },"Mir2-Map-Init").start();
    }
    private final class GameSurface extends SurfaceView implements SurfaceHolder.Callback,Runnable {
        private volatile boolean running; private Thread thread; private Map map;
        private final Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG); private Bitmap bitmap; private Texture lastTexture;
        private final Rect dst=new Rect(); private long lastNs=System.nanoTime(); private int frames; private long fpsStart=lastNs; private int fps;
        private final GraphicsContext ctx=new GraphicsContext(){
            public int getWidth(){return Math.max(1,getHolder().getSurfaceFrame().width());}
            public int getHeight(){return Math.max(1,getHolder().getSurfaceFrame().height());}
            public int getMaxFps(){return 60;} public float getDeltaTime(){return 1f/60f;}
            public int getFramesPerSecond(){return fps;} public int getCurrentFrame(){return frames;} public int getTickFrames(){return (frames%60)+1;}
        };
        GameSurface(){super(MainActivity.this);getHolder().addCallback(this);setFocusable(true);}
        void setMap(Map m){map=m;}
        void resume(){if(getHolder().getSurface().isValid())start();}
        void pause(){running=false;if(thread!=null){try{thread.join(500);}catch(InterruptedException ignored){}thread=null;}}
        private void start(){if(running)return;running=true;thread=new Thread(this,"Mir2-Render");thread.start();}
        public void surfaceCreated(SurfaceHolder h){start();}
        public void surfaceChanged(SurfaceHolder h,int f,int w,int he){}
        public void surfaceDestroyed(SurfaceHolder h){pause();if(bitmap!=null){bitmap.recycle();bitmap=null;}}
        public void run(){
            while(running){long now=System.nanoTime(); if(now-fpsStart>=1000000000L){fps=frames;frames=0;fpsStart=now;} frames++;
                Canvas c=null; try{c=getHolder().lockCanvas();if(c!=null){c.drawColor(Color.BLACK);Map current=map;if(current!=null){current.adjust(ctx);Texture t=current.content();if(t!=null&&!t.empty()){if(t!=lastTexture||bitmap==null||t.dirty()){if(bitmap!=null)bitmap.recycle();byte[] raw=t.getRawData();int w=t.getWidth(),h=t.getHeight();int[] px=new int[w*h];for(int i=0,p=0;i<px.length;i++){int r=raw[p++]&255,g=raw[p++]&255,b=raw[p++]&255;px[i]=0xff000000|(r<<16)|(g<<8)|b;}bitmap=Bitmap.createBitmap(px,w,h,Bitmap.Config.ARGB_8888);lastTexture=t;}if(bitmap!=null){float sx=c.getWidth()/(float)bitmap.getWidth(),sy=c.getHeight()/(float)bitmap.getHeight();float scale=Math.min(sx,sy);int dw=(int)(bitmap.getWidth()*scale),dh=(int)(bitmap.getHeight()*scale);dst.set((c.getWidth()-dw)/2,(c.getHeight()-dh)/2,(c.getWidth()+dw)/2,(c.getHeight()+dh)/2);c.drawBitmap(bitmap,null,dst,paint);}}}}}catch(Throwable e){android.util.Log.e("M2Client","render failed",e);}finally{if(c!=null)getHolder().unlockCanvasAndPost(c);}
                long elapsed=System.nanoTime()-now;long sleep=16666666L-elapsed;if(sleep>0)try{Thread.sleep(sleep/1000000L,(int)(sleep%1000000L));}catch(InterruptedException ignored){}
            }
        }
    }
}
