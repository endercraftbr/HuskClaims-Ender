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
import net.william278.huskclaims.user.User;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClaimMutationTests {

    @Test
    void clearTrustLevelsClearsParentAndChildTrusts() {
        final UUID owner = UUID.randomUUID();
        final Claim parent = claim(owner, region(0, 0, 10, 10));
        final Claim child = claim(owner, region(1, 1, 3, 3));
        parent.getChildren().add(child);
        child.setParent(parent);

        parent.getTrustedUsers().put(UUID.randomUUID(), "manage");
        parent.getTrustedGroups().put("builders", "build");
        parent.getTrustedTags().put("public", "access");
        child.getTrustedUsers().put(UUID.randomUUID(), "manage");
        child.getTrustedGroups().put("visitors", "access");
        child.getTrustedTags().put("public", "access");

        parent.clearTrustLevels();

        assertTrue(parent.getTrustedUsers().isEmpty());
        assertTrue(parent.getTrustedGroups().isEmpty());
        assertTrue(parent.getTrustedTags().isEmpty());
        assertTrue(child.getTrustedUsers().isEmpty());
        assertTrue(child.getTrustedGroups().isEmpty());
        assertTrue(child.getTrustedTags().isEmpty());
    }

    @Test
    void transferClaimsByMovesOwnedClaimsToNewOwnerCache() {
        final User oldOwner = User.of(UUID.randomUUID(), "OldOwner");
        final User newOwner = User.of(UUID.randomUUID(), "NewOwner");
        final Claim parent = claim(oldOwner.getUuid(), region(0, 0, 10, 10));
        final Claim child = claim(oldOwner.getUuid(), region(1, 1, 3, 3));
        parent.getChildren().add(child);
        child.setParent(parent);
        final ClaimWorld world = ClaimWorld.convert(Set.of(parent), Map.of(oldOwner.getUuid(), oldOwner.getName()),
                Set.of());

        assertEquals(1, world.getClaimsByUser(oldOwner.getUuid()).size());

        assertEquals(parent.getRegion().getSurfaceArea(), world.transferClaimsBy(oldOwner, newOwner));

        assertTrue(world.getClaimsByUser(oldOwner.getUuid()).isEmpty());
        assertEquals(1, world.getClaimsByUser(newOwner.getUuid()).size());
        assertEquals(newOwner.getUuid(), parent.getOwner().orElseThrow());
        assertEquals(newOwner.getUuid(), child.getOwner().orElseThrow());
        assertEquals(newOwner, world.getUser(newOwner.getUuid()).orElseThrow());
    }

    private static Claim claim(@NotNull UUID owner, @NotNull Region region) {
        return new Claim(owner, region, concurrentMap(), concurrentMap(), concurrentMap(), concurrentMap(),
                ConcurrentHashMap.newKeySet(), true, ConcurrentHashMap.<OperationType>newKeySet(), false);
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
