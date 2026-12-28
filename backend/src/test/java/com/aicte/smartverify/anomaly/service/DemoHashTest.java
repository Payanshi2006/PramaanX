package com.aicte.smartverify.anomaly.service;

import com.aicte.smartverify.anomaly.util.Sha256HashUtil;
import java.nio.file.*;
import java.util.HexFormat;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DemoHashTest {
    private String hash(String name) throws Exception {
        try (var stream = Files.newInputStream(Path.of("../sample-data/m3", name))) {
            return HexFormat.of().formatHex(Sha256HashUtil.hash(stream));
        }
    }

    @Test
    void renamedCopyHasSameBytesAndDigest() throws Exception {
        String original = hash("affiliation.pdf");
        assertEquals("f001fb5d3a6985474bdfb238730ed9f741e20404d447554d4fcbd2cbf281715c", original);
        assertEquals(original, hash("renamed_copy.pdf"));
        assertNotEquals(original, hash("land_mismatch.pdf"));
        var pack = Path.of("../sample-data/m3");
        assertEquals(-1L, Files.mismatch(pack.resolve("affiliation.pdf"), pack.resolve("renamed_copy.pdf")));
    }
}
