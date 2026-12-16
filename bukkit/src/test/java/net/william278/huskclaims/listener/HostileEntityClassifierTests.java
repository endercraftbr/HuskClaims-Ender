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

package net.william278.huskclaims.listener;

import org.bukkit.entity.Cow;
import org.bukkit.entity.MagmaCube;
import org.bukkit.entity.Zombie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

@DisplayName("Hostile Entity Classifier Tests")
class HostileEntityClassifierTests {

    @Test
    @DisplayName("Magma cubes are hostile even when CloPLib does not treat them as monsters")
    void magmaCubeIsHostileWhenCloplibDoesNot() {
        assertTrue(HostileEntityClassifier.isMonster(mock(MagmaCube.class), false));
    }

    @Test
    @DisplayName("CloPLib monster classification is preserved")
    void cloplibMonsterRemainsHostile() {
        assertTrue(HostileEntityClassifier.isMonster(mock(Zombie.class), true));
    }

    @Test
    @DisplayName("Passive mobs are not hostile when CloPLib does not treat them as monsters")
    void cowIsNotHostileWhenCloplibDoesNot() {
        assertFalse(HostileEntityClassifier.isMonster(mock(Cow.class), false));
    }

    @Test
    @DisplayName("Bukkit Enemy superinterfaces are detected by name")
    void detectsBukkitEnemyInterfaceByName() {
        assertTrue(HostileEntityClassifier.implementsInterface(new ArrayList<>(), "java.util.List"));
        assertFalse(HostileEntityClassifier.implementsInterface(new ArrayList<>(), "org.bukkit.entity.Enemy"));
        assertFalse(HostileEntityClassifier.implementsInterface(null, "org.bukkit.entity.Enemy"));
    }

}
