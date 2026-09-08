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

/**
 * Database-owned claim-block balance for a user.
 *
 * @param available    available claim blocks
 * @param spent        spent claim blocks
 * @param hourlyEarned claim blocks earned from the hourly grant
 */
public record ClaimBlockBalance(long available, long spent, long hourlyEarned) {

    public ClaimBlockBalance {
        if (available < 0 || spent < 0 || hourlyEarned < 0) {
            throw new IllegalArgumentException("Claim-block balances cannot be negative");
        }
    }

}
