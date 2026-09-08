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

import net.william278.huskclaims.HuskClaims;
import net.william278.huskclaims.claim.ServerWorldClaim;
import net.william278.huskclaims.user.OnlineUser;
import net.william278.huskclaims.user.SavedUser;
import net.william278.huskclaims.user.User;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;

public class TransferAllClaimsCommand extends OnlineUserCommand implements UserListTabCompletable, GlobalClaimsProvider {

    private static final String CONFIRMATION_COMMAND = "terreno admin transferirtodos";

    protected TransferAllClaimsCommand(@NotNull HuskClaims plugin) {
        super(
                List.of("transferallclaims"),
                "<from_player> <to_player> [confirm]",
                plugin
        );
        setOperatorCommand(true);
    }

    @Override
    public void execute(@NotNull OnlineUser executor, @NotNull String[] args) {
        final Optional<String> sourceName = parseStringArg(args, 0);
        final Optional<String> targetName = parseStringArg(args, 1);
        if (sourceName.isEmpty() || targetName.isEmpty()) {
            plugin.getLocales().getLocale("error_invalid_syntax", getUsage())
                    .ifPresent(executor::sendMessage);
            return;
        }

        final Optional<User> optionalSource = plugin.getDatabase().getUser(sourceName.get()).map(SavedUser::getUser);
        if (optionalSource.isEmpty()) {
            plugin.getLocales().getLocale("error_invalid_user", sourceName.get())
                    .ifPresent(executor::sendMessage);
            return;
        }
        final Optional<User> optionalTarget = plugin.getDatabase().getUser(targetName.get()).map(SavedUser::getUser);
        if (optionalTarget.isEmpty()) {
            plugin.getLocales().getLocale("error_invalid_user", targetName.get())
                    .ifPresent(executor::sendMessage);
            return;
        }

        final User source = optionalSource.get();
        final User target = optionalTarget.get();
        if (source.equals(target)) {
            plugin.getLocales().getLocale("error_transfer_same_owner", target.getName())
                    .ifPresent(executor::sendMessage);
            return;
        }

        final List<ServerWorldClaim> claims = getUserClaims(source).stream()
                .filter(claim -> !claim.claim().isMarketplaceLocked())
                .toList();
        if (claims.isEmpty()) {
            plugin.getLocales().getLocale("error_no_claims_made", source.getName())
                    .ifPresent(executor::sendMessage);
            return;
        }

        if (!parseConfirmArg(args)) {
            plugin.getLocales().getLocale("transfer_all_claims_confirm", source.getName(), target.getName(),
                            Integer.toString(claims.size()),
                            UnClaimAllCommand.getConfirmationCommand(
                                    CONFIRMATION_COMMAND, source.getName(), target.getName()))
                    .ifPresent(executor::sendMessage);
            return;
        }

        final long transferredBlocks = claims.stream().mapToLong(ServerWorldClaim::getSurfaceArea).sum();
        final long availableBlocks = plugin.getClaimBlocks(target.getUuid());
        if (availableBlocks < transferredBlocks) {
            plugin.getLocales().getLocale("error_not_enough_claim_blocks",
                            Long.toString(transferredBlocks - availableBlocks))
                    .ifPresent(executor::sendMessage);
            return;
        }
        plugin.transferAllClaims(executor, source, target);
        plugin.getLocales().getLocale("transfer_all_claims", source.getName(), target.getName(),
                        Integer.toString(claims.size()), Long.toString(transferredBlocks))
                .ifPresent(executor::sendMessage);
    }

}
