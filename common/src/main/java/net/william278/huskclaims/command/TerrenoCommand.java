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
import net.william278.huskclaims.config.Locales;
import net.william278.huskclaims.user.CommandUser;
import net.william278.paginedown.PaginatedList;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;

public class TerrenoCommand extends Command implements TabCompletable {

    private static final int ITEMS_PER_LIST_PAGE = 8;

    public TerrenoCommand(@NotNull HuskClaims plugin) {
        super(List.of(CommandRoutes.ROOT), "[acao] [args...]", plugin);
    }

    @Override
    public void execute(@NotNull CommandUser executor, @NotNull String[] args) {
        if (args.length == 0) {
            sendHelp(executor, false, 1);
            return;
        }

        final String first = args[0].toLowerCase(Locale.ROOT);

        if (first.equals(CommandRoutes.ADMIN_PREFIX)) {
            if (args.length == 1) {
                sendHelp(executor, true, 1);
                return;
            }
            final String adminAlias = args[1].toLowerCase(Locale.ROOT);
            if (adminAlias.equals("help")) {
                sendHelp(executor, true, parseIntArg(args, 2).orElse(1));
                return;
            }
            final Optional<String> internalAdmin = CommandRoutes.resolveAdmin(adminAlias);
            if (internalAdmin.isEmpty()) {
                plugin.getLocales().getLocale("error_invalid_syntax", getUsage())
                        .ifPresent(executor::sendMessage);
                return;
            }
            dispatch(executor, internalAdmin.get(), removeFirstArg(removeFirstArg(args)),
                    String.format("%s %s %s", CommandRoutes.ROOT, CommandRoutes.ADMIN_PREFIX, adminAlias));
            return;
        }

        if (first.equals("help")) {
            sendHelp(executor, false, parseIntArg(args, 1).orElse(1));
            return;
        }

        final Optional<String> internal = CommandRoutes.resolveUser(first);
        if (internal.isEmpty()) {
            plugin.getLocales().getLocale("error_invalid_syntax", getUsage())
                    .ifPresent(executor::sendMessage);
            return;
        }
        dispatch(executor, internal.get(), removeFirstArg(args),
                String.format("%s %s", CommandRoutes.ROOT, first));
    }

    private void dispatch(@NotNull CommandUser executor, @NotNull String internalName, @NotNull String[] childArgs,
                          @NotNull String commandPath) {
        final Optional<Command> target = findByName(internalName);
        if (target.isEmpty()) {
            plugin.getLocales().getLocale("error_invalid_syntax", getUsage())
                    .ifPresent(executor::sendMessage);
            return;
        }
        final Command cmd = target.get();
        if (!cmd.hasPermission(executor)) {
            plugin.getLocales().getLocale("error_no_permission")
                    .ifPresent(executor::sendMessage);
            return;
        }
        // Cooldown is already enforced by Command.onExecuted() on this TerrenoCommand
        // before execute() runs, so call execute() directly to avoid double cooldown.
        if (cmd instanceof UnClaimAllCommand unClaimAllCommand) {
            unClaimAllCommand.execute(executor, childArgs, commandPath);
            return;
        }
        cmd.execute(executor, childArgs);
    }

    private Optional<Command> findByName(@NotNull String internalName) {
        return plugin.getCommands().stream()
                .filter(c -> c.getName().equalsIgnoreCase(internalName))
                .findFirst();
    }

    private boolean hasAnyAdminAccess(@NotNull CommandUser user) {
        return CommandRoutes.ADMIN_ROUTES.values().stream()
                .map(this::findByName)
                .anyMatch(opt -> opt.map(c -> c.hasPermission(user)).orElse(false));
    }

    private void sendHelp(@NotNull CommandUser executor, boolean admin, int page) {
        executor.sendMessage(getHelpList(executor, admin).getNearestValidPage(page));
    }

    @NotNull
    private PaginatedList getHelpList(@NotNull CommandUser executor, boolean admin) {
        final Locales locales = plugin.getLocales();
        final Map<String, String> routes = admin ? CommandRoutes.ADMIN_ROUTES : CommandRoutes.USER_ROUTES;
        final String pathPrefix = admin
                ? "/" + CommandRoutes.ROOT + " " + CommandRoutes.ADMIN_PREFIX + " "
                : "/" + CommandRoutes.ROOT + " ";
        final String headerKey = admin ? "terreno_admin_help_header" : "terreno_help_header";
        final String pagingCmd = admin
                ? "/" + CommandRoutes.ROOT + " " + CommandRoutes.ADMIN_PREFIX + " help"
                : "/" + CommandRoutes.ROOT + " help";

        final List<String> rows = new ArrayList<>();
        routes.forEach((alias, internal) -> findByName(internal)
                .filter(c -> c.hasPermission(executor))
                .ifPresent(c -> {
                    final String path = pathPrefix + alias;
                    final String usage = c.getRawUsage().isBlank() ? path : path + " " + c.getRawUsage();
                    rows.add(locales.getRawLocale("command_list_row",
                            Locales.escapeText(path),
                            Locales.escapeText(usage),
                            Locales.escapeText(locales.truncateText(c.getDescription(), 40)),
                            Locales.escapeText(c.getDescription())
                    ).orElse(usage));
                }));

        return PaginatedList.of(
                rows,
                locales.getBaseList(ITEMS_PER_LIST_PAGE)
                        .setHeaderFormat(locales.getRawLocale(headerKey).orElse(""))
                        .setItemSeparator("\n")
                        .setCommand(pagingCmd)
                        .build()
        );
    }

    @Nullable
    @Override
    public List<String> suggest(@NotNull CommandUser user, @NotNull String[] args) {
        return switch (args.length) {
            case 0, 1 -> {
                final List<String> out = new ArrayList<>(CommandRoutes.USER_ROUTES.entrySet().stream()
                        .filter(e -> findByName(e.getValue()).map(c -> c.hasPermission(user)).orElse(false))
                        .map(Map.Entry::getKey)
                        .toList());
                if (hasAnyAdminAccess(user)) {
                    out.add(CommandRoutes.ADMIN_PREFIX);
                }
                out.add("help");
                yield out;
            }
            case 2 -> {
                if (args[0].equalsIgnoreCase(CommandRoutes.ADMIN_PREFIX)) {
                    yield CommandRoutes.ADMIN_ROUTES.entrySet().stream()
                            .filter(e -> findByName(e.getValue()).map(c -> c.hasPermission(user)).orElse(false))
                            .map(Map.Entry::getKey)
                            .toList();
                }
                if (args[0].equalsIgnoreCase("help")) {
                    yield IntStream.rangeClosed(1, getHelpList(user, false).getTotalPages())
                            .mapToObj(Integer::toString).toList();
                }
                yield CommandRoutes.resolveUser(args[0])
                        .flatMap(this::findByName)
                        .filter(c -> c instanceof TabCompletable)
                        .map(c -> ((TabCompletable) c).getSuggestions(user, removeFirstArg(args)))
                        .orElse(null);
            }
            default -> {
                final String[] childArgs;
                final String internal;
                if (args[0].equalsIgnoreCase(CommandRoutes.ADMIN_PREFIX)) {
                    internal = CommandRoutes.resolveAdmin(args[1]).orElse(null);
                    childArgs = removeFirstArg(removeFirstArg(args));
                } else {
                    internal = CommandRoutes.resolveUser(args[0]).orElse(null);
                    childArgs = removeFirstArg(args);
                }
                if (internal == null) {
                    yield null;
                }
                yield findByName(internal)
                        .filter(c -> c instanceof TabCompletable)
                        .map(c -> ((TabCompletable) c).getSuggestions(user, childArgs))
                        .orElse(null);
            }
        };
    }
}
