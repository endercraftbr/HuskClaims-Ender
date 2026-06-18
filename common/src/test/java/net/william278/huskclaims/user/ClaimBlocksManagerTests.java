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

package net.william278.huskclaims.user;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ClaimBlocksManagerTests {

    @Test
    void calculateHourlyGrantReturnsFullRateWhenBelowCap() {
        assertEquals(25, ClaimBlocksManager.calculateHourlyGrant(0, 10_000, 25));
    }

    @Test
    void calculateHourlyGrantReturnsZeroWhenAtCap() {
        assertEquals(0, ClaimBlocksManager.calculateHourlyGrant(10_000, 10_000, 25));
    }

    @Test
    void calculateHourlyGrantReturnsPartialGrantOnLastCycle() {
        assertEquals(10, ClaimBlocksManager.calculateHourlyGrant(9_990, 10_000, 25));
    }

    @Test
    void calculateHourlyGrantReturnsZeroWhenHourlyRateDisabled() {
        assertEquals(0, ClaimBlocksManager.calculateHourlyGrant(0, 10_000, 0));
    }

    @Test
    void calculateHourlyGrantIsUnlimitedWhenMaxHourlyIsUnbounded() {
        assertEquals(25, ClaimBlocksManager.calculateHourlyGrant(50_000, Long.MAX_VALUE, 25));
    }

    @Test
    void calculateHourlyBlocksBackfillUsesHeuristicAndCapsAtMaximum() {
        assertEquals(0, SavedUser.calculateHourlyBlocksBackfill(100, 0, 100, 10_000));
        assertEquals(500, SavedUser.calculateHourlyBlocksBackfill(400, 200, 100, 10_000));
        assertEquals(10_000, SavedUser.calculateHourlyBlocksBackfill(20_000, 5_000, 100, 10_000));
    }

    @Test
    void calculateHourlyBlocksBackfillIsUnlimitedWhenMaxHourlyIsNegative() {
        assertEquals(9_900, SavedUser.calculateHourlyBlocksBackfill(5_000, 5_000, 100, -1));
    }

    @Test
    void computeEffectiveHourlyGrantRespectsGlobalClaimBlockCap() {
        assertEquals(50, ClaimBlocksManager.computeEffectiveHourlyGrant(0, 10_000, 100, 9_950, 0, 10_000));
        assertEquals(0, ClaimBlocksManager.computeEffectiveHourlyGrant(0, 10_000, 100, 10_000, 0, 10_000));
    }

}
