package com.bgsoftware.wildchests.utils;

import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldMigrationTest {

    @Test
    void planMovesChestsWhenTargetCoordinatesAreFree() {
        List<BlockPosition> source = List.of(new BlockPosition("old", 0, 64, 0));

        WorldMigration.Result result = WorldMigration.plan(source, Collections.emptySet(), "new");

        assertEquals(1, result.getMovedCount());
        assertEquals(0, result.getSkippedCount());
        assertEquals(List.of(new BlockPosition("old", 0, 64, 0)), result.getMoved());
    }

    @Test
    void planSkipsChestsWhenTargetCoordinatesAreOccupied() {
        List<BlockPosition> source = List.of(new BlockPosition("old", 0, 64, 0));
        Set<BlockPosition> occupied = Set.of(new BlockPosition("new", 0, 64, 0));

        WorldMigration.Result result = WorldMigration.plan(source, occupied, "new");

        assertEquals(0, result.getMovedCount());
        assertEquals(1, result.getSkippedCount());
        assertEquals(List.of(new BlockPosition("old", 0, 64, 0)), result.getSkipped());
    }

    @Test
    void planMovesFreeChestsAndSkipsCollisions() {
        List<BlockPosition> source = List.of(
                new BlockPosition("old", 0, 64, 0),
                new BlockPosition("old", 8, 70, 8)
        );
        Set<BlockPosition> occupied = Set.of(new BlockPosition("new", 8, 70, 8));

        WorldMigration.Result result = WorldMigration.plan(source, occupied, "new");

        assertEquals(1, result.getMovedCount());
        assertEquals(1, result.getSkippedCount());
        assertEquals(new BlockPosition("old", 0, 64, 0), result.getMoved().get(0));
        assertEquals(new BlockPosition("old", 8, 70, 8), result.getSkipped().get(0));
    }

    @Test
    void remapSerializedLocationChangesWorldOnlyWhenItMatches() {
        assertEquals("new, 1, 2, 3",
                WorldMigration.remapSerializedLocation("old, 1, 2, 3", "old", "new"));
        assertEquals("other, 1, 2, 3",
                WorldMigration.remapSerializedLocation("other, 1, 2, 3", "old", "new"));
        assertEquals("", WorldMigration.remapSerializedLocation("", "old", "new"));
        assertEquals(null, WorldMigration.remapSerializedLocation(null, "old", "new"));
    }

    @Test
    void planWithNoChestsReturnsEmptyResult() {
        WorldMigration.Result result = WorldMigration.plan(Collections.emptyList(), Collections.emptySet(), "new");

        assertEquals(0, result.getMovedCount());
        assertEquals(0, result.getSkippedCount());
        assertTrue(result.getMoved().isEmpty());
        assertTrue(result.getSkipped().isEmpty());
    }

}
