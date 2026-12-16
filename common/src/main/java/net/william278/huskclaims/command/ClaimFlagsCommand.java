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

package net.william278.huskclaims.command;

import com.google.common.collect.Lists;
import net.william278.cloplib.operation.OperationType;
import net.william278.huskclaims.HuskClaims;
import net.william278.huskclaims.claim.Claim;
import net.william278.huskclaims.claim.ClaimFlagBulkUpdate;
import net.william278.huskclaims.claim.ClaimWorld;
import net.william278.huskclaims.trust.TrustLevel;
import net.william278.huskclaims.user.CommandUser;
import net.william278.huskclaims.user.OnlineUser;
import net.william278.paginedown.PaginatedList;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;

public class ClaimFlagsCommand extends OnlineUserCommand implements TabCompletable {

    public static final String FLAG_PERMISSION = "huskclaims.flag";
    private static final String SETALL_CONFIRMATION_PATH = "terreno admin flags";

    private final int CLAIM_FLAGS_PER_PAGE = 8;
    private final TrustLevel.Privilege MANAGE_FLAGS = TrustLevel.Privilege.MANAGE_OPERATION_GROUPS;
    private final AtomicBoolean setAllRunning = new AtomicBoolean(false);

    public ClaimFlagsCommand(@NotNull HuskClaims plugin) {
        super(List.of("claimflags"), "[list|set|setall]", plugin);

        this.setOperatorCommand(true);
        this.addAdditionalPermissions(Map.of(
                "other", true,
                "world", true,
                "setall", true));
    }

    @Override
    public void execute(@NotNull OnlineUser executor, @NotNull String[] args) {
        final String action = parseStringArg(args, 0).orElse("list");
        if (action.equalsIgnoreCase("setall")) {
            this.handleSetAllClaimFlags(executor, removeFirstArg(args));
            return;
        }
        this.handleFlagsCommand(executor, action, removeFirstArg(args));
    }

    @Override
    @Nullable
    public List<String> suggest(@NotNull CommandUser user, @NotNull String[] args) {
        final String action = parseStringArg(args, 0).orElse("");
        final boolean setting = action.equals("set") || action.equals("setall");
        return switch (args.length) {
            case 0, 1 -> Lists.newArrayList("set", "setall", "list");
            case 2 -> setting ? plugin.getOperationListener().getRegisteredOperationTypes().stream()
                    .filter(op -> canManageFlag(user, op))
                    .map(OperationType::asMinimalString).toList() : null;
            case 3 -> setting ? List.of("true", "false") : null;
            case 4 -> action.equals("setall") ? List.of("confirm") : null;
            default -> null;
        };
    }

    private void handleFlagsCommand(@NotNull OnlineUser executor, @NotNull String action, @NotNull String[] args) {
        final Optional<ClaimWorld> optionalWorld = plugin.getClaimWorld(executor.getWorld());
        if (optionalWorld.isEmpty()) {
            plugin.getLocales().getLocale("world_not_claimable")
                    .ifPresent(executor::sendMessage);
            return;
        }

        // Resolve the region being modified
        final ClaimWorld world = optionalWorld.get();
        final @Nullable Claim claim = world.getClaimAt(executor.getPosition()).orElse(null);
        if (!canManageFlagsIn(executor, claim)) {
            plugin.getLocales().getLocale(claim != null ? "no_claim_privilege" : "error_no_permission")
                    .ifPresent(executor::sendMessage);
            return;
        }

        switch (action.toLowerCase(Locale.ENGLISH)) {
            case "set" -> this.handleSetClaimFlag(executor, claim, world, args);
            case "list" -> this.sendClaimFlagsList(executor, claim, world, parseIntArg(args, 0).orElse(1));
        }
    }

    private void handleSetAllClaimFlags(@NotNull OnlineUser executor, @NotNull String[] args) {
        if (!hasPermission(executor, "setall")) {
            plugin.getLocales().getLocale("error_no_permission")
                    .ifPresent(executor::sendMessage);
            return;
        }

        final Optional<OperationType> operationType = parseOperationTypeArg(args);
        final Optional<Boolean> optionalValue = parseBooleanArg(args, 1);
        if (operationType.isEmpty() || optionalValue.isEmpty()) {
            plugin.getLocales().getLocale("error_invalid_syntax", getPublicUsage())
                    .ifPresent(executor::sendMessage);
            return;
        }

        final OperationType type = operationType.get();
        if (!canManageFlag(executor, type)) {
            plugin.getLocales().getLocale("error_no_permission_flag", type.asMinimalString())
                    .ifPresent(executor::sendMessage);
            return;
        }

        final boolean value = optionalValue.get();
        if (!parseConfirmArg(args)) {
            plugin.getLocales().getLocale("claim_flags_setall_confirm",
                            type.asMinimalString(),
                            Boolean.toString(value),
                            UnClaimAllCommand.getConfirmationCommand(
                                    SETALL_CONFIRMATION_PATH, "setall",
                                    type.asMinimalString(), Boolean.toString(value)))
                    .ifPresent(executor::sendMessage);
            return;
        }

        if (!setAllRunning.compareAndSet(false, true)) {
            plugin.getLocales().getLocale("claim_flags_setall_already_running")
                    .ifPresent(executor::sendMessage);
            return;
        }

        try {
            plugin.getLocales().getLocale("claim_flags_setall_started", type.asMinimalString(), Boolean.toString(value))
                    .ifPresent(executor::sendMessage);

            int updated = 0;
            int unchanged = 0;
            int worldsUpdated = 0;
            for (ClaimWorld world : List.copyOf(plugin.getClaimWorlds().values())) {
                final ClaimFlagBulkUpdate.Result result = ClaimFlagBulkUpdate.apply(world.getClaims(), type, value);
                updated += result.updated();
                unchanged += result.unchanged();
                if (result.hasUpdates()) {
                    plugin.getDatabase().updateClaimWorld(world);
                    worldsUpdated++;
                }
            }

            plugin.log(Level.INFO, "Bulk-updated claim flag %s=%s (%s claims changed, %s already set, %s worlds saved)"
                    .formatted(type.asMinimalString(), value, updated, unchanged, worldsUpdated));
            plugin.getLocales().getLocale("claim_flags_setall_complete",
                            type.asMinimalString(),
                            Boolean.toString(value),
                            Integer.toString(updated),
                            Integer.toString(unchanged),
                            Integer.toString(worldsUpdated))
                    .ifPresent(executor::sendMessage);
        } finally {
            setAllRunning.set(false);
        }
    }

    private void handleSetClaimFlag(@NotNull OnlineUser onlineUser, @Nullable Claim claim,
            @NotNull ClaimWorld world, @NotNull String[] args) {
        final Optional<OperationType> operationType = parseOperationTypeArg(args);
        if (operationType.isEmpty()) {
            plugin.getLocales().getLocale("error_invalid_syntax", getPublicUsage())
                    .ifPresent(onlineUser::sendMessage);
            return;
        }

        // Parse operation type
        final OperationType type = operationType.get();
        if (!canManageFlag(onlineUser, type)) {
            plugin.getLocales().getLocale("error_no_permission_flag", type.asMinimalString())
                    .ifPresent(onlineUser::sendMessage);
            return;
        }
        final boolean value = parseBooleanArg(args, 1).orElse(claim == null
                ? world.getWildernessFlags().contains(type)
                : claim.getDefaultFlags().contains(type));

        // Update flags
        final Collection<OperationType> types = claim == null ? world.getWildernessFlags() : claim.getDefaultFlags();
        if (value) {
            types.add(type);
        } else {
            types.remove(type);
        }
        plugin.getDatabase().updateClaimWorld(world);

        // Send flag list on correct page to indicate the update
        final double changedIndex = plugin.getOperationListener()
                .getRegisteredOperationTypes().stream()
                .filter(op -> canManageFlag(onlineUser, op)).toList().indexOf(type);
        final int changedPage = (int) Math.ceil(changedIndex / CLAIM_FLAGS_PER_PAGE);
        this.sendClaimFlagsList(onlineUser, claim, world, changedPage);
    }

    private void sendClaimFlagsList(@NotNull OnlineUser onlineUser, @Nullable Claim claim,
            @NotNull ClaimWorld world, int page) {
        List<String> flags = plugin.getOperationListener().getRegisteredOperationTypes().stream()
                .filter(op -> canManageFlag(onlineUser, op))
                .map(op -> plugin.getLocales().getRawLocale("claim_flag_%s"
                        .formatted((claim == null ? world.getWildernessFlags() : claim.getDefaultFlags())
                                .contains(op) ? "enabled" : "disabled"),
                        op.asMinimalString()).orElse(op.asMinimalString()))
                .toList();
        if (flags.isEmpty()) {
            plugin.getLocales().getLocale("error_no_flags")
                    .ifPresent(onlineUser::sendMessage);
            return;
        }

        final String header;
        if (claim != null) {
            header = plugin.getLocales().getRawLocale("claim_flags_header", claim.getOwnerName(world, plugin))
                    .orElse(claim.getOwnerName(world, plugin));
        } else {
            header = plugin.getLocales().getRawLocale("claim_flags_wilderness_header", world.getName(plugin))
                    .orElse(world.getName(plugin));
        }

        onlineUser.sendMessage(
                PaginatedList.of(
                        flags,
                        plugin.getLocales().getBaseList(CLAIM_FLAGS_PER_PAGE)
                                .setCommand("/%s list".formatted(CommandRoutes.publicPath(getName())))
                                .setHeaderFormat(header).setItemSeparator("\n")
                                .build())
                        .getNearestValidPage(page));
    }

    // Check that the user has permission to modify flags in this claim
    private boolean canManageFlagsIn(@NotNull OnlineUser user, @Nullable Claim claim) {
        if (claim == null) {
            return hasPermission(user, "world");
        }
        return hasPermission(user, "other") || claim.isPrivilegeAllowed(MANAGE_FLAGS, user, plugin);
    }

    private boolean canManageFlag(@NotNull CommandUser user, @NotNull OperationType type) {
        if (plugin.getSettings().getClaims().isForceDisablePvp() && type == OperationType.PLAYER_DAMAGE_PLAYER) {
            return false;
        }
        return user.hasPermission(String.join(".", FLAG_PERMISSION, type.asMinimalString()), true);
    }

    @NotNull
    private String getPublicUsage() {
        return "/%s %s".formatted(CommandRoutes.publicPath(getName()), getRawUsage());
    }

}
