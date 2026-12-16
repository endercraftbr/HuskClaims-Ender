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

import org.bukkit.entity.MagmaCube;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Phantom;
import org.bukkit.entity.Slime;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;

/**
 * Classifies Bukkit entities as hostile for claim operation checks.
 * <p>
 * Paper 26.2 MagmaCubes no longer extend {@link Slime} or implement {@link Monster};
 * they implement {@code org.bukkit.entity.Enemy} instead. CloPLib 2.0.13 only checks
 * Monster, Phantom and Slime, so visitors would otherwise be blocked from attacking them.
 */
public final class HostileEntityClassifier {

    private static final String BUKKIT_ENEMY_INTERFACE = "org.bukkit.entity.Enemy";

    private HostileEntityClassifier() {
    }

    public static boolean isMonster(@Nullable Object entity) {
        return isMonster(entity, entity instanceof Monster
                || entity instanceof Phantom
                || entity instanceof Slime);
    }

    public static boolean isMonster(@Nullable Object entity, boolean cloplibMonster) {
        if (cloplibMonster) {
            return true;
        }
        return entity instanceof MagmaCube || implementsInterface(entity, BUKKIT_ENEMY_INTERFACE);
    }

    static boolean implementsInterface(@Nullable Object entity, @NotNull String canonicalName) {
        if (entity == null) {
            return false;
        }
        return implementsInterface(entity.getClass(), canonicalName, new HashSet<>());
    }

    private static boolean implementsInterface(@Nullable Class<?> type, @NotNull String canonicalName,
                                               @NotNull Set<Class<?>> visited) {
        if (type == null || !visited.add(type)) {
            return false;
        }
        if (canonicalName.equals(type.getName())) {
            return true;
        }
        for (Class<?> iface : type.getInterfaces()) {
            if (implementsInterface(iface, canonicalName, visited)) {
                return true;
            }
        }
        return implementsInterface(type.getSuperclass(), canonicalName, visited);
    }

}
