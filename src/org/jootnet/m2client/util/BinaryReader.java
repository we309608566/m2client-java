package org.jootnet.m2client.util;

import java.io.EOFException;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.RandomAccessFile;

/**
 * Random-access little-endian reader.
 *
 * The previous read-ahead implementation kept a second, partially synchronized
 * file position and could return stale bytes after seek/skip or return 0 at EOF.
 * RandomAccessFile already buffers at the OS level, so use its single cursor.
 */
public final class BinaryReader extends RandomAccessFile {
    public BinaryReader(File file) throws FileNotFoundException {
        super(file, "r");
    }

    public short readShortLE() throws IOException {
        int a = read();
        int b = read();
        if ((a | b) < 0) throw new EOFException();
        return (short) ((b << 8) | a);
    }

    public int readUnsignedShortLE() throws IOException {
        return readShortLE() & 0xffff;
    }

    public char readCharLE() throws IOException {
        return (char) readUnsignedShortLE();
    }

    public int readIntLE() throws IOException {
        int a = read(), b = read(), c = read(), d = read();
        if ((a | b | c | d) < 0) throw new EOFException();
        return (d << 24) | (c << 16) | (b << 8) | a;
    }

    public long readLongLE() throws IOException {
        return (readIntLE() & 0xffffffffL) | ((long) readIntLE() << 32);
    }

    public float readFloatLE() throws IOException {
        return Float.intBitsToFloat(readIntLE());
    }

    public double readDoubleLE() throws IOException {
        return Double.longBitsToDouble(readLongLE());
    }
}
