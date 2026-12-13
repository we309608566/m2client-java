package org.jootnet.m2client.texture.internal;

import static org.junit.Assert.*;
import java.io.*;
import java.nio.file.*;
import java.util.zip.DeflaterOutputStream;
import org.jootnet.m2client.texture.Texture;
import org.jootnet.m2client.util.SDK;
import org.junit.Test;

/** Synthetic fixtures exercise the original WIL/WIX, WIS and WZL/WZX readers. */
public class AssetDecoderSmokeTest {
    private static void u16(DataOutput o,int v)throws IOException{o.writeByte(v&255);o.writeByte((v>>>8)&255);}
    private static void i32(DataOutput o,int v)throws IOException{o.writeByte(v&255);o.writeByte((v>>>8)&255);o.writeByte((v>>>16)&255);o.writeByte((v>>>24)&255);}
    private static void header(DataOutput o,int n)throws IOException{for(int i=0;i<n;i++)o.writeByte(0);}
    private Path root(String prefix)throws IOException{return Files.createTempDirectory(prefix);}
    private void setDataDir(Path root){System.setProperty("org.jootnet.m2client.data.dir",root.resolve("data").toString());}
    private void assertPalettePixels(Texture t) {
        assertNotNull(t); assertFalse(t.empty()); assertEquals(2,t.getWidth()); assertEquals(1,t.getHeight());
        byte[] raw=t.getRawData();
        assertArrayEquals(new byte[]{SDK.palletes[0][1],SDK.palletes[0][2],SDK.palletes[0][3],
            SDK.palletes[1][1],SDK.palletes[1][2],SDK.palletes[1][3]},raw);
    }

    @Test public void readsWilWix8BitAndCaseInsensitivePair() throws Exception {
        Path root=root("mir2-wil"); Path data=Files.createDirectories(root.resolve("Data")); setDataDir(root);
        try(DataOutputStream o=new DataOutputStream(Files.newOutputStream(data.resolve("WilTiles.WIL")))) {
            header(o,44); i32(o,1); i32(o,256); i32(o,0); i32(o,0);
            u16(o,2); u16(o,1); u16(o,0); u16(o,0); o.write(new byte[]{0,0,0,1});
        }
        try(DataOutputStream o=new DataOutputStream(Files.newOutputStream(data.resolve("WilTiles.WIX")))) {
            header(o,44); i32(o,1); i32(o,60);
        }
        Texture t=Textures.getTextureImmediately("WilTiles",0);
        assertPalettePixels(t);
    }

    @Test public void readsWisRleFree8BitAndCaseInsensitiveExtension() throws Exception {
        Path root=root("mir2-wis"); Path data=Files.createDirectories(root.resolve("Data")); setDataDir(root);
        try(RandomAccessFile f=new RandomAccessFile(data.resolve("WisTiles.WIS").toFile(),"rw")) {
            f.setLength(512+14+12); f.seek(512);
            f.writeByte(0); f.write(new byte[3]); u16(f,2); u16(f,1); u16(f,4); u16(f,5); f.write(new byte[]{0,1});
            f.seek(512+14); i32(f,512); i32(f,14); i32(f,0);
        }
        Texture t=Textures.getTextureImmediately("WisTiles",0);
        assertPalettePixels(t); assertEquals(4,t.getOffsetX()); assertEquals(5,t.getOffsetY());
    }

    @Test public void readsWzlZlib8BitAndCaseInsensitiveIndex() throws Exception {
        Path root=root("mir2-wzl"); Path data=Files.createDirectories(root.resolve("Data")); setDataDir(root);
        ByteArrayOutputStream packedBytes=new ByteArrayOutputStream();
        try(DeflaterOutputStream z=new DeflaterOutputStream(packedBytes)){z.write(new byte[]{0,0,0,1});}
        byte[] packed=packedBytes.toByteArray();
        try(DataOutputStream o=new DataOutputStream(Files.newOutputStream(data.resolve("WzlTiles.WZL")))) {
            header(o,48); o.writeByte(0); header(o,3); u16(o,2); u16(o,1); u16(o,3); u16(o,0xfffe); i32(o,packed.length); o.write(packed);
        }
        try(DataOutputStream o=new DataOutputStream(Files.newOutputStream(data.resolve("WzlTiles.WZX")))) {
            header(o,44); i32(o,1); i32(o,48);
        }
        Texture t=Textures.getTextureImmediately("WzlTiles",0);
        assertPalettePixels(t); assertEquals(3,t.getOffsetX()); assertEquals(-2,t.getOffsetY());
    }

    private void assertRgb(Texture t, byte[] expected) {
        assertNotNull(t); assertFalse(t.empty()); assertArrayEquals(expected,t.getRawData());
    }

    @Test public void readsWilWix16BitRgb565() throws Exception {
        Path root=root("mir2-wil16"); Path data=Files.createDirectories(root.resolve("Data")); setDataDir(root);
        try(DataOutputStream o=new DataOutputStream(Files.newOutputStream(data.resolve("Wil16.WIL")))) {
            header(o,44); i32(o,1); i32(o,65536);
            u16(o,2); u16(o,1); u16(o,0); u16(o,0);
            o.write(new byte[]{0, (byte)0xf8, (byte)0xe0, 0x07});
        }
        try(DataOutputStream o=new DataOutputStream(Files.newOutputStream(data.resolve("Wil16.WIX")))) {
            header(o,44); i32(o,1); i32(o,52);
        }
        Texture t=Textures.getTextureImmediately("Wil16",0);
        assertEquals(2,t.getWidth()); assertEquals(1,t.getHeight());
        assertRgb(t,new byte[]{(byte)248,0,0,0,(byte)252,0});
    }

    @Test public void readsWisRunLengthEncodedPixels() throws Exception {
        Path root=root("mir2-wis-rle"); Path data=Files.createDirectories(root.resolve("Data")); setDataDir(root);
        try(RandomAccessFile f=new RandomAccessFile(data.resolve("WisRle.WIS").toFile(),"rw")) {
            f.setLength(512+16+12); f.seek(512);
            f.writeByte(1); f.write(new byte[3]); u16(f,2); u16(f,1); u16(f,0); u16(f,0);
            f.write(new byte[]{0,2,0,1});
            f.seek(512+16); i32(f,512); i32(f,16); i32(f,0);
        }
        assertPalettePixels(Textures.getTextureImmediately("WisRle",0));
    }

    @Test public void readsWzlZlib16BitRgb565() throws Exception {
        Path root=root("mir2-wzl16"); Path data=Files.createDirectories(root.resolve("Data")); setDataDir(root);
        ByteArrayOutputStream packedBytes=new ByteArrayOutputStream();
        try(DeflaterOutputStream z=new DeflaterOutputStream(packedBytes)){z.write(new byte[]{0,(byte)0xf8,(byte)0xe0,0x07});}
        byte[] packed=packedBytes.toByteArray();
        try(DataOutputStream o=new DataOutputStream(Files.newOutputStream(data.resolve("Wzl16.WZL")))) {
            header(o,48); o.writeByte(5); header(o,3); u16(o,2); u16(o,1); u16(o,0); u16(o,0); i32(o,packed.length); o.write(packed);
        }
        try(DataOutputStream o=new DataOutputStream(Files.newOutputStream(data.resolve("Wzl16.WZX")))) {
            header(o,44); i32(o,1); i32(o,48);
        }
        Texture t=Textures.getTextureImmediately("Wzl16",0);
        assertEquals(2,t.getWidth()); assertEquals(1,t.getHeight());
        assertRgb(t,new byte[]{(byte)248,0,0,0,(byte)252,0});
    }


    @Test public void asyncLoaderDeduplicatesAndRestartsAfterQueueDrains() throws Exception {
        Path root=root("mir2-async"); Path data=Files.createDirectories(root.resolve("Data")); setDataDir(root);
        try(DataOutputStream o=new DataOutputStream(Files.newOutputStream(data.resolve("AsyncTiles.WIL")))) {
            header(o,44); i32(o,2); i32(o,256); i32(o,0); i32(o,0);
            u16(o,1); u16(o,1); u16(o,0); u16(o,0); o.write(new byte[]{0,0,0,0});
            u16(o,1); u16(o,1); u16(o,0); u16(o,0); o.write(new byte[]{0,0,0,1});
        }
        try(DataOutputStream o=new DataOutputStream(Files.newOutputStream(data.resolve("AsyncTiles.WIX")))) {
            header(o,44); i32(o,2); i32(o,60); i32(o,72);
        }
        Textures.loadTextureAsync("AsyncTiles",0);
        Textures.loadTextureAsync("AsyncTiles",0);
        long deadline=System.currentTimeMillis()+5000;
        while(!Textures.isTextureInCache("AsyncTiles",0) && System.currentTimeMillis()<deadline) Thread.sleep(10);
        assertTrue("first async frame should finish",Textures.isTextureInCache("AsyncTiles",0));
        Textures.loadTextureAsync("AsyncTiles",1);
        deadline=System.currentTimeMillis()+5000;
        while(!Textures.isTextureInCache("AsyncTiles",1) && System.currentTimeMillis()<deadline) Thread.sleep(10);
        assertTrue("worker must restart for later requests",Textures.isTextureInCache("AsyncTiles",1));
        assertFalse(Textures.isTextureInLoad("AsyncTiles",0));
        assertFalse(Textures.isTextureInLoad("AsyncTiles",1));
    }

}
