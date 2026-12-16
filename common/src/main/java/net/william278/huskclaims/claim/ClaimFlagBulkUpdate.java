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

import java.util.Collection;
import java.util.Set;

/**
 * Applies an operation-type flag to a collection of top-level claims and their children.
 */
public final class ClaimFlagBulkUpdate {

    private ClaimFlagBulkUpdate() {
    }

    /**
     * Apply {@code type} to every supplied top-level claim and each of its children.
     *
     * @param claims top-level claims (children are walked from {@link Claim#getChildren()})
     * @param type   operation type flag to add or remove
     * @param value  {@code true} to add the flag, {@code false} to remove it
     * @return counts of claims whose flag set changed versus those already in the requested state
     */
    @NotNull
    public static Result apply(@NotNull Collection<Claim> claims, @NotNull OperationType type, boolean value) {
        int updated = 0;
        int unchanged = 0;
        for (Claim claim : claims) {
            if (setFlag(claim, type, value)) {
                updated++;
            } else {
                unchanged++;
            }
            for (Claim child : claim.getChildren()) {
                if (setFlag(child, type, value)) {
                    updated++;
                } else {
                    unchanged++;
                }
            }
        }
        return new Result(updated, unchanged);
    }

    private static boolean setFlag(@NotNull Claim claim, @NotNull OperationType type, boolean value) {
        final Set<OperationType> flags = claim.getDefaultFlags();
        return value ? flags.add(type) : flags.remove(type);
    }

    public record Result(int updated, int unchanged) {
        public int total() {
            return updated + unchanged;
        }

        public boolean hasUpdates() {
            return updated > 0;
        }
    }
}
