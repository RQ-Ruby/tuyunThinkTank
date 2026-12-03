package com.rq.tuyunthinktank.agent.application.tool;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ImportToLibraryToolTest {

    @Test
    void generatedRequestIdIsDeterministicAndFitsDatabaseColumn() {
        String first = ImportToLibraryTool.normalizeRequestId(
                null, "turn-client-request-with-a-long-id", 2120009665368285185L, 2120003732755910658L);
        String second = ImportToLibraryTool.normalizeRequestId(
                null, "turn-client-request-with-a-long-id", 2120009665368285185L, 2120003732755910658L);

        assertEquals(first, second);
        assertEquals(36, first.length());
        assertTrue(first.length() <= 64);
        assertNotEquals(first, ImportToLibraryTool.normalizeRequestId(
                null, "turn-client-request-with-a-long-id", 2120009665368285186L, 2120003732755910658L));
    }

    @Test
    void oversizedExplicitRequestIdIsStableAndFitsDatabaseColumn() {
        String requested = "x".repeat(96);
        String first = ImportToLibraryTool.normalizeRequestId(
                requested, "turn-1", 1L, 2L);
        String second = ImportToLibraryTool.normalizeRequestId(
                requested, "turn-1", 1L, 2L);

        assertEquals(first, second);
        assertEquals(36, first.length());
        assertTrue(first.length() <= 64);
    }

    @Test
    void shortExplicitRequestIdIsPreserved() {
        assertEquals("manual-request-1", ImportToLibraryTool.normalizeRequestId(
                "manual-request-1", "turn-1", 1L, 2L));
    }
}