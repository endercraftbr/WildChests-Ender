package com.bgsoftware.wildchests.utils;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Set;

public final class WorldMigration {

    private WorldMigration() {
    }

    public static Result plan(Collection<BlockPosition> sourcePositions,
                              Set<BlockPosition> occupiedInTarget,
                              String toWorld) {
        List<BlockPosition> moved = new ArrayList<>();
        List<BlockPosition> skipped = new ArrayList<>();

        for (BlockPosition source : sourcePositions) {
            if (occupiedInTarget.contains(source.withWorld(toWorld))) {
                skipped.add(source);
            } else {
                moved.add(source);
            }
        }

        return new Result(moved, skipped);
    }

    @Nullable
    public static String remapSerializedLocation(@Nullable String serialized, String fromWorld, String toWorld) {
        if (serialized == null || serialized.isEmpty()) {
            return serialized;
        }

        BlockPosition position = BlockPosition.deserialize(serialized);
        if (!position.getWorldName().equals(fromWorld)) {
            return serialized;
        }

        return position.withWorld(toWorld).serialize();
    }

    public static final class Result {

        private final List<BlockPosition> moved;
        private final List<BlockPosition> skipped;

        public Result(List<BlockPosition> moved, List<BlockPosition> skipped) {
            this.moved = Collections.unmodifiableList(new ArrayList<>(moved));
            this.skipped = Collections.unmodifiableList(new ArrayList<>(skipped));
        }

        public List<BlockPosition> getMoved() {
            return moved;
        }

        public List<BlockPosition> getSkipped() {
            return skipped;
        }

        public int getMovedCount() {
            return moved.size();
        }

        public int getSkippedCount() {
            return skipped.size();
        }

    }

}
