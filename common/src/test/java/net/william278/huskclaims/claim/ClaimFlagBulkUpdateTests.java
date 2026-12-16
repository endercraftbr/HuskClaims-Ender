/*
 * This file is part of HuskClaims, licensed under the Apache License 2.0.
 *
 *  Copyright (c) William278 <will27528@gmail.com>
 *  Copyright (c) contributors
 *
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */

package net.william278.huskclaims.claim;

import net.william278.cloplib.operation.OperationType;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClaimFlagBulkUpdateTests {

    private static final OperationType FLAG = OperationType.BLOCK_PLACE;

    @Test
    void applyTrueAddsFlagToParentAndChildClaims() {
        final Claim parent = claim();
        final Claim child = claim();
        parent.getChildren().add(child);
        child.setParent(parent);

        final ClaimFlagBulkUpdate.Result result = ClaimFlagBulkUpdate.apply(List.of(parent), FLAG, true);

        assertTrue(parent.getDefaultFlags().contains(FLAG));
        assertTrue(child.getDefaultFlags().contains(FLAG));
        assertEquals(2, result.updated());
        assertEquals(0, result.unchanged());
        assertTrue(result.hasUpdates());
    }

    @Test
    void applyTrueIsIdempotentWhenFlagAlreadyPresent() {
        final Claim parent = claim();
        parent.getDefaultFlags().add(FLAG);

        final ClaimFlagBulkUpdate.Result result = ClaimFlagBulkUpdate.apply(List.of(parent), FLAG, true);

        assertTrue(parent.getDefaultFlags().contains(FLAG));
        assertEquals(0, result.updated());
        assertEquals(1, result.unchanged());
        assertFalse(result.hasUpdates());
    }

    @Test
    void applyFalseRemovesFlagFromParentAndChildClaims() {
        final Claim parent = claim();
        final Claim child = claim();
        parent.getChildren().add(child);
        child.setParent(parent);
        parent.getDefaultFlags().add(FLAG);
        child.getDefaultFlags().add(FLAG);

        final ClaimFlagBulkUpdate.Result result = ClaimFlagBulkUpdate.apply(List.of(parent), FLAG, false);

        assertFalse(parent.getDefaultFlags().contains(FLAG));
        assertFalse(child.getDefaultFlags().contains(FLAG));
        assertEquals(2, result.updated());
        assertEquals(0, result.unchanged());
    }

    @Test
    void applyCountsMixedUpdatedAndUnchangedClaims() {
        final Claim needsFlag = claim();
        final Claim alreadyHasFlag = claim();
        alreadyHasFlag.getDefaultFlags().add(FLAG);

        final ClaimFlagBulkUpdate.Result result = ClaimFlagBulkUpdate.apply(
                List.of(needsFlag, alreadyHasFlag), FLAG, true);

        assertTrue(needsFlag.getDefaultFlags().contains(FLAG));
        assertTrue(alreadyHasFlag.getDefaultFlags().contains(FLAG));
        assertEquals(1, result.updated());
        assertEquals(1, result.unchanged());
        assertEquals(2, result.total());
    }

    private static Claim claim() {
        return new Claim(UUID.randomUUID(), region(0, 0, 10, 10), concurrentMap(), concurrentMap(),
                concurrentMap(), concurrentMap(), ConcurrentHashMap.newKeySet(), true,
                ConcurrentHashMap.newKeySet(), false);
    }

    @NotNull
    private static Region region(int x1, int z1, int x2, int z2) {
        return Region.from(Region.Point.at(x1, z1), Region.Point.at(x2, z2));
    }

    @NotNull
    private static <K, V> ConcurrentMap<K, V> concurrentMap() {
        return new ConcurrentHashMap<>();
    }
}
