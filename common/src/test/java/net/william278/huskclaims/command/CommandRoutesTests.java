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

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommandRoutesTests {

    @Test
    void userRoutesAreUnique() {
        final Set<String> aliases = new HashSet<>(CommandRoutes.USER_ROUTES.keySet());
        assertEquals(CommandRoutes.USER_ROUTES.size(), aliases.size(),
                "Duplicate Portuguese alias in USER_ROUTES");
    }

    @Test
    void adminRoutesAreUnique() {
        final Set<String> aliases = new HashSet<>(CommandRoutes.ADMIN_ROUTES.keySet());
        assertEquals(CommandRoutes.ADMIN_ROUTES.size(), aliases.size(),
                "Duplicate Portuguese alias in ADMIN_ROUTES");
    }

    @Test
    void adminIsNotAUserRoute() {
        assertFalse(CommandRoutes.USER_ROUTES.containsKey("admin"),
                "'admin' must not appear as a user route -- it is the prefix for admin routes");
    }

    @Test
    void huskclaimsIsNotInAnyRoute() {
        assertFalse(CommandRoutes.USER_ROUTES.containsValue("huskclaims"));
        assertFalse(CommandRoutes.ADMIN_ROUTES.containsValue("huskclaims"));
    }

    @Test
    void rootShortcutsAreAlsoUserRoutes() {
        assertEquals(Set.of("trust", "untrust"), CommandRoutes.ROOT_SHORTCUTS);
        assertTrue(CommandRoutes.USER_ROUTES.values().containsAll(CommandRoutes.ROOT_SHORTCUTS));
    }

    @Test
    void resolveUserRouteReturnsInternalName() {
        assertEquals("claim", CommandRoutes.resolveUser("criar").orElseThrow());
        assertEquals("trust", CommandRoutes.resolveUser("confiar").orElseThrow());
        assertEquals("unclaimall", CommandRoutes.resolveUser("abandonartodos").orElseThrow());
        assertTrue(CommandRoutes.resolveUser("nope").isEmpty());
    }

    @Test
    void resolveAdminRouteReturnsInternalName() {
        assertEquals("claimflags", CommandRoutes.resolveAdmin("flags").orElseThrow());
        assertEquals("transferclaim", CommandRoutes.resolveAdmin("transferir").orElseThrow());
        assertEquals("clearclaimtrusts", CommandRoutes.resolveAdmin("limparconfiancas").orElseThrow());
        assertEquals("transferallclaims", CommandRoutes.resolveAdmin("transferirtodos").orElseThrow());
    }

    @Test
    void routedUnClaimAllUserConfirmationCommandUsesTerrenoPath() {
        assertEquals("terreno abandonartodos $MenyMine confirm",
                UnClaimAllCommand.getConfirmationCommand("terreno abandonartodos", "$MenyMine"));
    }

    @Test
    void routedUnClaimAllAdminConfirmationCommandUsesTerrenoPath() {
        assertEquals("terreno abandonartodos confirm",
                UnClaimAllCommand.getConfirmationCommand("terreno abandonartodos"));
    }

    @Test
    void publicPathResolvesUserRoutes() {
        assertEquals("terreno listar", CommandRoutes.publicPath("claimslist"));
        assertEquals("terreno abandonar", CommandRoutes.publicPath("unclaim"));
        assertEquals("terreno grupos", CommandRoutes.publicPath("usergroup"));
    }

    @Test
    void publicPathResolvesAdminRoutes() {
        assertEquals("terreno admin adminclaimslist", CommandRoutes.publicPath("adminclaimslist"));
        assertEquals("terreno admin flags", CommandRoutes.publicPath("claimflags"));
        assertEquals("terreno admin bypass", CommandRoutes.publicPath("ignoreclaims"));
    }

    @Test
    void setAllConfirmationCommandUsesTerrenoAdminPath() {
        assertEquals("terreno admin flags setall redstone_actuate true confirm",
                UnClaimAllCommand.getConfirmationCommand(
                        "terreno admin flags", "setall", "redstone_actuate", "true"));
    }

    @Test
    void publicPathFallsBackToInternalName() {
        assertEquals("huskclaims", CommandRoutes.publicPath("huskclaims"));
    }
}
