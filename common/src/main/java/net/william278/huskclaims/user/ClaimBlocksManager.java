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

import net.william278.huskclaims.HuskClaims;
import org.apache.commons.text.WordUtils;
import org.jetbrains.annotations.Blocking;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.logging.Level;

public interface ClaimBlocksManager {

    // How many times per hour to run the claim block update task for all users
    int HOURLY_BLOCKS_UPDATES = 5;

    // Permission to grant hourly claim blocks
    String HOURLY_BLOCKS_PERMISSION = "huskclaims.hourly_blocks.";
    String MAX_CLAIM_BLOCKS_PERMISSION = "huskclaims.max_claim_blocks.";
    String MAX_HOURLY_CLAIM_BLOCKS_PERMISSION = "huskclaims.max_hourly_claim_blocks.";

    Optional<SavedUser> getCachedSavedUser(@NotNull UUID uuid);

    @Blocking
    Optional<SavedUser> getSavedUser(@NotNull UUID uuid);

    @Blocking
    void editSavedUser(@NotNull UUID uuid, @NotNull Consumer<SavedUser> consumer);

    void publishSavedUserInvalidation(@NotNull UUID uuid);

    private long getCachedClaimBlocks(@NotNull UUID uuid) {
        return getCachedSavedUser(uuid).map(SavedUser::getClaimBlocks)
                .orElseThrow(() -> new IllegalArgumentException("Couldn't get cached claim blocks for: " + uuid));
    }

    private long getCachedSpentClaimBlocks(@NotNull UUID uuid) {
        return getCachedSavedUser(uuid).map(SavedUser::getSpentClaimBlocks)
                .orElseThrow(() -> new IllegalArgumentException("Couldn't get cached spent claim blocks for: " + uuid));
    }

    default long getCachedClaimBlocks(@NotNull OnlineUser user) {
        return getCachedClaimBlocks(user.getUuid());
    }

    default long getCachedSpentClaimBlocks(@NotNull OnlineUser user) {return getCachedSpentClaimBlocks(user.getUuid());}

    @Blocking
    default long getClaimBlocks(@NotNull UUID uuid) {
        return getSavedUser(uuid).map(SavedUser::getClaimBlocks)
                .orElseThrow(() -> new IllegalArgumentException("Couldn't get cached/saved claim blocks for: " + uuid));
    }

    @Blocking
    default long getSpentClaimBlocks(@NotNull UUID uuid) {
        return getSavedUser(uuid).map(SavedUser::getSpentClaimBlocks)
                .orElseThrow(() -> new IllegalArgumentException("Couldn't get cached/saved spent claim blocks for: " + uuid));
    }

    @Blocking
    default void editClaimBlocks(@NotNull User user, @NotNull SavedUserProvider.ClaimBlockSource source,
                                 @NotNull Function<Long, Long> consumer, @Nullable Consumer<Long> callback) {
        editClaimBlocks(user, source, consumer,
                callback == null ? null : (savedUser, newBlocks) -> callback.accept(newBlocks));
    }

    @Blocking
    default void editClaimBlocks(@NotNull User user, @NotNull SavedUserProvider.ClaimBlockSource source,
                                 @NotNull Function<Long, Long> consumer,
                                 @Nullable BiConsumer<SavedUser, Long> callback) {
        final long maxClaimBlocks = getMaxClaimBlocks(user);

        // Calculate block balance
        long originalBlocks = getPlugin().getClaimBlocks(user.getUuid());
        long spent = getPlugin().getSpentClaimBlocks(user.getUuid());
        long currentTotal = originalBlocks + spent;
        long newTotal = consumer.apply(currentTotal);
        long finalTotal = Math.min(newTotal, maxClaimBlocks);
        final long newBlocks = Math.max(0, finalTotal - spent);

        // Fire the event, update the blocks, trigger callback
        getPlugin().fireClaimBlocksChangeEvent(
                user, originalBlocks, newBlocks, source,
                (event) -> getPlugin().runQueued(() -> getPlugin().getDatabase()
                        .mutateClaimBlockBalance(user.getUuid(), balance -> {
                            final long persistedTotal = Math.addExact(balance.available(), balance.spent());
                            final long persistedNewTotal = consumer.apply(persistedTotal);
                            final long persistedFinalTotal = Math.min(persistedNewTotal, maxClaimBlocks);
                            final long persistedNewBlocks = Math.max(0, persistedFinalTotal - balance.spent());
                            final long hourlyEarned = source == ClaimBlockSource.HOURLY_BLOCKS
                                    ? Math.addExact(balance.hourlyEarned(),
                                    Math.max(0, persistedNewBlocks - balance.available()))
                                    : balance.hourlyEarned();
                            return new ClaimBlockBalance(persistedNewBlocks, balance.spent(), hourlyEarned);
                        }).ifPresent(balance -> getSavedUser(user.getUuid()).ifPresent(savedUser -> {
                            savedUser.setClaimBlocks(balance.available());
                            savedUser.setSpentClaimBlocks(balance.spent());
                            savedUser.setHourlyClaimBlocksEarned(balance.hourlyEarned());
                            if (source != ClaimBlockSource.HOURLY_BLOCKS) {
                                savedUser.getPreferences().log(source, balance.available());
                                getPlugin().getDatabase().updateUser(savedUser);
                            }
                            publishSavedUserInvalidation(user.getUuid());
                            if (callback != null) {
                                callback.accept(savedUser, balance.available());
                            }
                        })))
        );
    }

    @Blocking
    default void editClaimBlocks(@NotNull User user, @NotNull SavedUserProvider.ClaimBlockSource source,
                                 @NotNull Function<Long, Long> consumer) {
        editClaimBlocks(user, source, consumer, (BiConsumer<SavedUser, Long>) null);
    }

    @Blocking
    default void editSpentClaimBlocks(@NotNull User user, @NotNull SavedUserProvider.ClaimBlockSource ignoredSource,
                                 @NotNull Function<Long, Long> consumer, @Nullable Consumer<Long> callback) {
        getPlugin().runQueued(() -> getPlugin().getDatabase().mutateClaimBlockBalance(user.getUuid(), balance ->
                new ClaimBlockBalance(balance.available(), consumer.apply(balance.spent()), balance.hourlyEarned())
        ).ifPresent(balance -> getSavedUser(user.getUuid()).ifPresent(savedUser -> {
            savedUser.setClaimBlocks(balance.available());
            savedUser.setSpentClaimBlocks(balance.spent());
            savedUser.setHourlyClaimBlocksEarned(balance.hourlyEarned());
            publishSavedUserInvalidation(user.getUuid());
            if (callback != null) {
                callback.accept(balance.spent());
            }
        })));
    }

    @Blocking
    default void editSpentClaimBlocks(@NotNull User user, @NotNull SavedUserProvider.ClaimBlockSource source,
                                 @NotNull Function<Long, Long> consumer) {
        editSpentClaimBlocks(user, source, consumer, null);
    }

    @Blocking
    default void grantHourlyClaimBlocks(@NotNull OnlineUser user) {
        final Optional<SavedUser> cached = getCachedSavedUser(user.getUuid());
        if (cached.isEmpty()) {
            return;
        }

        final SavedUser savedUser = cached.get();
        final long hourlyBlocks = user.getNumericalPermission(HOURLY_BLOCKS_PERMISSION)
                .orElse(getPlugin().getSettings().getClaims().getHourlyClaimBlocks()) / HOURLY_BLOCKS_UPDATES;
        final long toGrant = computeEffectiveHourlyGrant(
                savedUser.getHourlyClaimBlocksEarned(),
                getMaxHourlyClaimBlocks(user),
                hourlyBlocks,
                savedUser.getClaimBlocks(),
                savedUser.getSpentClaimBlocks(),
                getMaxClaimBlocks(user)
        );
        if (toGrant <= 0) {
            return;
        }

        if (!getPlugin().getOnlineUserMap().containsKey(user.getUuid())) {
            return;
        }

        // Fire hourly claim blocks event to allow booster plugins (e.g. AxBoosters) to modify the amount
        getPlugin().fireHourlyClaimBlocksEvent(user, hourlyBlocks, (adjustedAmount) -> {
            try {
                // Double-check user is still online right before block editing to minimize TOCTOU window
                if (!getPlugin().getOnlineUserMap().containsKey(user.getUuid())) {
                    return;
                }
                final long adjustedGrant = computeEffectiveHourlyGrant(
                        savedUser.getHourlyClaimBlocksEarned(),
                        getMaxHourlyClaimBlocks(user),
                        adjustedAmount,
                        savedUser.getClaimBlocks(),
                        savedUser.getSpentClaimBlocks(),
                        getMaxClaimBlocks(user)
                );
                if (adjustedGrant <= 0) {
                    return;
                }
                editClaimBlocks(user, ClaimBlockSource.HOURLY_BLOCKS,
                        blocks -> blocks + adjustedGrant);
            } catch (IllegalArgumentException e) {
                // Log warning if user data becomes unavailable during execution
                // This can happen if user disconnects after validation but before block editing
                getPlugin().log(Level.WARNING, "Failed to grant hourly claim blocks to user "
                        + user.getUuid() + " (user data unavailable): " + e.getMessage());
            }
        });
    }

    default void loadClaimBlockScheduler() {
        getPlugin().getRepeatingTask(
                () -> {
                    // Create a stable snapshot of online users to prevent concurrent modification issues
                    final Collection<OnlineUser> onlineUsers = getPlugin().getOnlineUsers();
                    if (onlineUsers.isEmpty()) {
                        return; // No users online, skip this cycle
                    }

                    // Process each user with individual error handling to prevent one failure from affecting others
                    int processedUsers = 0;
                    int skippedUsers = 0;
                    
                    for (OnlineUser user : onlineUsers) {
                        try {
                            // Double-check user is still in the online users map (not just in the collection snapshot)
                            if (getPlugin().getOnlineUserMap().containsKey(user.getUuid())) {
                                grantHourlyClaimBlocks(user);
                                processedUsers++;
                            } else {
                                skippedUsers++;
                            }
                        } catch (Exception e) {
                            getPlugin().log(Level.SEVERE, "Unexpected error granting hourly claim blocks to user " +
                                user.getUuid() + ": " + e.getMessage(), e);
                            skippedUsers++;
                        }
                    }

                    if (skippedUsers > 0) {
                        getPlugin().log(Level.INFO, String.format(
                            "Hourly claim blocks cycle completed: %d users processed, %d users skipped", 
                            processedUsers, skippedUsers));
                    }
                },
                Duration.ofMinutes(60 / HOURLY_BLOCKS_UPDATES),
                getFirstClaimBlocksUpdateDelay()
        ).run();
    }

    default long getMaxClaimBlocks(@NotNull User user) {
        long maxClaimBlocks = getPlugin().getSettings().getClaims().getMaximumClaimBlocks();
        if (user instanceof OnlineUser onlineUser) {
            maxClaimBlocks = onlineUser.getNumericalPermission(MAX_CLAIM_BLOCKS_PERMISSION).orElse(maxClaimBlocks);
        }
        return maxClaimBlocks < 0 ? Long.MAX_VALUE : maxClaimBlocks;
    }

    default long getMaxHourlyClaimBlocks(@NotNull OnlineUser user) {
        long maxHourly = user.getNumericalPermission(MAX_HOURLY_CLAIM_BLOCKS_PERMISSION)
                .orElse(getPlugin().getSettings().getClaims().getMaximumHourlyClaimBlocks());
        return maxHourly < 0 ? Long.MAX_VALUE : maxHourly;
    }

    static long calculateHourlyGrant(long earned, long maxHourly, long hourlyBlocks) {
        if (hourlyBlocks <= 0) {
            return 0;
        }
        if (maxHourly == Long.MAX_VALUE) {
            return hourlyBlocks;
        }
        if (earned >= maxHourly) {
            return 0;
        }
        return Math.min(hourlyBlocks, maxHourly - earned);
    }

    static long computeEffectiveHourlyGrant(long earned, long maxHourly, long hourlyBlocks,
                                            long available, long spent, long maxClaimBlocks) {
        final long hourlyGrant = calculateHourlyGrant(earned, maxHourly, hourlyBlocks);
        if (hourlyGrant <= 0) {
            return 0;
        }
        final long room = maxClaimBlocks - (available + spent);
        if (room <= 0) {
            return 0;
        }
        return Math.min(hourlyGrant, room);
    }

    @NotNull
    private Duration getFirstClaimBlocksUpdateDelay() {
        return Duration.between(
                OffsetDateTime.now(),
                OffsetDateTime.now()
                        .plusMinutes(60 / HOURLY_BLOCKS_UPDATES -
                                OffsetDateTime.now().getMinute() % (60 / HOURLY_BLOCKS_UPDATES))
                        .withSecond(0)
                        .withNano(0)
        );
    }

    @NotNull
    HuskClaims getPlugin();

    enum ClaimBlockSource {
        ADMIN_ADJUSTMENT,
        HOURLY_BLOCKS,
        PURCHASE,
        CLAIM_RESIZED,
        CLAIM_CREATED,
        CLAIM_TRANSFER_AWAY,
        CLAIM_DELETED,
        CLAIMS_DELETED_PRUNED,
        USER_GIFTED,
        API;

        @NotNull
        public String getFormattedName() {
            return WordUtils.capitalizeFully(name().replace("_", " "));
        }
    }

}
