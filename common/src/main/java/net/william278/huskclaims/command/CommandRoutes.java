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

import org.jetbrains.annotations.NotNull;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Public-facing route map for {@link TerrenoCommand}.
 *
 * <p>Maps Portuguese-language sub-command aliases to the internal
 * {@link Command#getName()} of the existing handler.
 *
 * <p>Entries pointing at trust-level commands (e.g. {@code permissiontrust}),
 * claiming-mode commands (e.g. {@code childclaim}), and operation-group commands
 * (e.g. {@code claimexplosions}) assume default config; if a server admin renames
 * those aliases the corresponding {@code /terreno <acao>} dispatch will not
 * resolve and will display {@code error_invalid_syntax}.
 */
public final class CommandRoutes {

    public static final String ROOT = "terreno";
    public static final String ADMIN_PREFIX = "admin";

    /**
     * Commands which are also exposed as standalone root commands, alongside their {@code /terreno} route.
     * Like the routes below, these assume the default trust level aliases.
     */
    public static final Set<String> ROOT_SHORTCUTS = Set.of("trust", "untrust");

    public static final Map<String, String> USER_ROUTES = Map.ofEntries(
            Map.entry("criar", "claim"),
            Map.entry("subterreno", "childclaim"),
            Map.entry("confiar", "trust"),
            Map.entry("confiarpermissoes", "permissiontrust"),
            Map.entry("confiarbaus", "containertrust"),
            Map.entry("confiaracesso", "accesstrust"),
            Map.entry("desconfiar", "untrust"),
            Map.entry("confiancas", "trustlist"),
            Map.entry("grupos", "usergroup"),
            Map.entry("listar", "claimslist"),
            Map.entry("blocos", "claimblocks"),
            Map.entry("comprarblocos", "buyclaimblocks"),
            Map.entry("expandir", "extendclaim"),
            Map.entry("reduzir", "reduceclaim"),
            Map.entry("restringirconfianca", "restrictclaim"),
            Map.entry("banir", "claimban"),
            Map.entry("banirtodos", "claimprivate"),
            Map.entry("abandonar", "unclaim"),
            Map.entry("abandonartodos", "unclaimall"),
            Map.entry("transferirpet", "transferpet"),
            Map.entry("liberardrops", "unlockdrops"),
            Map.entry("trapped", "trapped"),
            Map.entry("explosoes", "claimexplosions")
    );

    public static final Map<String, String> ADMIN_ROUTES = Map.ofEntries(
            Map.entry("adminclaim", "adminclaim"),
            Map.entry("adminclaimslist", "adminclaimslist"),
            Map.entry("flags", "claimflags"),
            Map.entry("bypass", "ignoreclaims"),
            Map.entry("signspy", "signspy"),
            Map.entry("transferir", "transferclaim"),
            Map.entry("limparconfiancas", "clearclaimtrusts"),
            Map.entry("transferirtodos", "transferallclaims")
    );

    public static Optional<String> resolveUser(@NotNull String alias) {
        return Optional.ofNullable(USER_ROUTES.get(alias.toLowerCase(Locale.ROOT)));
    }

    public static Optional<String> resolveAdmin(@NotNull String alias) {
        return Optional.ofNullable(ADMIN_ROUTES.get(alias.toLowerCase(Locale.ROOT)));
    }

    /**
     * Resolve the public {@code /terreno ...} command path for an internal handler name.
     *
     * @param internalName the {@link Command#getName()} of the handler
     * @return the public-facing path without a leading slash (e.g. {@code terreno listar})
     */
    @NotNull
    public static String publicPath(@NotNull String internalName) {
        final String normalized = internalName.toLowerCase(Locale.ROOT);
        for (Map.Entry<String, String> entry : USER_ROUTES.entrySet()) {
            if (entry.getValue().equalsIgnoreCase(normalized)) {
                return ROOT + " " + entry.getKey();
            }
        }
        for (Map.Entry<String, String> entry : ADMIN_ROUTES.entrySet()) {
            if (entry.getValue().equalsIgnoreCase(normalized)) {
                return ROOT + " " + ADMIN_PREFIX + " " + entry.getKey();
            }
        }
        return internalName;
    }

    private CommandRoutes() {
    }
}
