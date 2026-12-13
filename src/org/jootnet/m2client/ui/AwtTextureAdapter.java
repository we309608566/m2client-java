package org.jootnet.m2client.ui;

import java.awt.image.BufferedImage;
import org.jootnet.m2client.texture.Texture;

/** Desktop-only image bridge. The shared texture decoder has no AWT dependency. */
public final class AwtTextureAdapter {
    private AwtTextureAdapter() {}
    public static BufferedImage toBufferedImage(Texture texture, boolean disposable) {
        if (texture == null || texture.empty()) return new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        int w=texture.getWidth(), h=texture.getHeight();
        byte[] rgb=texture.getRawData();
        int[] argb=new int[w*h];
        for(int i=0,p=0;i<argb.length;i++) {
            int r=rgb[p++]&255, g=rgb[p++]&255, b=rgb[p++]&255;
            argb[i]=0xff000000|(r<<16)|(g<<8)|b;
        }
        BufferedImage image=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
        image.setRGB(0,0,w,h,argb,0,w);
        return image;
    }
    public static BufferedImage toBufferedImageTransparent(Texture texture, byte tr, byte tg, byte tb) {
        if (texture == null || texture.empty()) return new BufferedImage(1,1,BufferedImage.TYPE_INT_ARGB);
        int w=texture.getWidth(), h=texture.getHeight();
        byte[] rgb=texture.getRawData();
        int[] argb=new int[w*h];
        for(int i=0,p=0;i<argb.length;i++) {
            int r=rgb[p++]&255, g=rgb[p++]&255, b=rgb[p++]&255;
            int a=(r==(tr&255)&&g==(tg&255)&&b==(tb&255))?0:255;
            argb[i]=(a<<24)|(r<<16)|(g<<8)|b;
        }
        BufferedImage image=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
        image.setRGB(0,0,w,h,argb,0,w);
        return image;
    }
}
