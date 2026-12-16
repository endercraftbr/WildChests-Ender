package com.bgsoftware.wildchests.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;

class BlockPositionTest {

    @Test
    void withWorldKeepsCoordinatesAndChangesWorldName() {
        BlockPosition original = new BlockPosition("old_world", 10, 64, -20);

        BlockPosition remapped = original.withWorld("new_world");

        assertEquals("new_world", remapped.getWorldName());
        assertEquals(10, remapped.getX());
        assertEquals(64, remapped.getY());
        assertEquals(-20, remapped.getZ());
        assertEquals("old_world", original.getWorldName());
        assertNotSame(original, remapped);
        assertNotEquals(original, remapped);
    }

    @Test
    void serializeMatchesPluginLocationFormat() {
        BlockPosition position = new BlockPosition("world", 1, 2, 3);

        assertEquals("world, 1, 2, 3", position.serialize());
    }

    @Test
    void deserializeRoundTripPreservesWorldAndCoordinates() {
        BlockPosition position = BlockPosition.deserialize("spawn, -8, 70, 16");

        assertEquals("spawn, -8, 70, 16", position.serialize());
        assertEquals("spawn", position.getWorldName());
        assertEquals(-8, position.getX());
        assertEquals(70, position.getY());
        assertEquals(16, position.getZ());
    }

}
