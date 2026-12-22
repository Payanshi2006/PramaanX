package com.aicte.smartverify.anomaly.service;

import com.aicte.smartverify.anomaly.util.Sha256HashUtil;
import org.junit.jupiter.api.Test;

import java.io.*;
import java.util.HexFormat;
import java.security.MessageDigest;

import static org.junit.jupiter.api.Assertions.*;

class Sha256HashUtilTest {
    @Test
    void knownVectors() throws IOException {
        assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
                HexFormat.of().formatHex(Sha256HashUtil.hash(InputStream.nullInputStream())));
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                HexFormat.of().formatHex(Sha256HashUtil.hash(new ByteArrayInputStream(new byte[]{97,98,99}))));
    }

    @Test
    void includesPartialFinalBuffer() throws Exception {
        byte[] bytes = new byte[65537];
        bytes[65536] = -1;
        assertArrayEquals(MessageDigest.getInstance("SHA-256").digest(bytes),
                Sha256HashUtil.hash(new ByteArrayInputStream(bytes)));
    }

    @Test
    void rejectsIncompleteReads() {
        assertThrows(IOException.class, () -> Sha256HashUtil.hash(new InputStream() {
            public int read() throws IOException { throw new IOException("Read failed"); }
        }));
    }
}
