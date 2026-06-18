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

public class ClearClaimTrustsCommand extends OnlineUserCommand implements UserListTabCompletable, GlobalClaimsProvider {

    private static final String CONFIRMATION_COMMAND = "terreno admin limparconfiancas";

    protected ClearClaimTrustsCommand(@NotNull HuskClaims plugin) {
        super(
                List.of("clearclaimtrusts"),
                "<player> [confirm]",
                plugin
        );
        setOperatorCommand(true);
    }

    @Override
    public void execute(@NotNull OnlineUser executor, @NotNull String[] args) {
        final Optional<String> username = parseStringArg(args, 0);
        if (username.isEmpty()) {
            plugin.getLocales().getLocale("error_invalid_syntax", getUsage())
                    .ifPresent(executor::sendMessage);
            return;
        }

        final Optional<User> optionalUser = plugin.getDatabase().getUser(username.get()).map(SavedUser::getUser);
        if (optionalUser.isEmpty()) {
            plugin.getLocales().getLocale("error_invalid_user", username.get())
                    .ifPresent(executor::sendMessage);
            return;
        }

        final User user = optionalUser.get();
        final List<ServerWorldClaim> claims = getUserClaims(user);
        if (claims.isEmpty()) {
            plugin.getLocales().getLocale("error_no_claims_made", user.getName())
                    .ifPresent(executor::sendMessage);
            return;
        }

        if (!parseConfirmArg(args)) {
            plugin.getLocales().getLocale("clear_claim_trusts_confirm", user.getName(),
                            Integer.toString(claims.size()),
                            UnClaimAllCommand.getConfirmationCommand(CONFIRMATION_COMMAND, user.getName()))
                    .ifPresent(executor::sendMessage);
            return;
        }

        plugin.clearClaimTrusts(executor, user);
        plugin.getLocales().getLocale("clear_claim_trusts", user.getName(), Integer.toString(claims.size()))
                .ifPresent(executor::sendMessage);
    }

}
