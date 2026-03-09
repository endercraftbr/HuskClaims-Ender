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

import net.william278.cloplib.operation.Operation;
import net.william278.cloplib.operation.OperationType;
import net.william278.huskclaims.BukkitHuskClaims;
import net.william278.huskclaims.user.BukkitUser;
import net.william278.huskclaims.user.OnlineUser;
import org.bukkit.Location;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.hanging.HangingBreakEvent;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

public interface BukkitHangingListener extends Listener {

    @EventHandler(ignoreCancelled = true, priority = EventPriority.LOWEST)
    default void onHangingBreak(@NotNull HangingBreakEvent e) {
        // Ignora remoção por entidades, tratado no evento HangingBreakByEntityEvent
        if (e instanceof HangingBreakByEntityEvent) {
            return;
        }

        // Se for causa física, explosão, obstrução, bloqueio se estiver dentro de claim
        switch (e.getCause()) {
            case EXPLOSION:
            case PHYSICS:
            case OBSTRUCTION:
            case DEFAULT:
                if (isInClaim(e.getEntity().getLocation())) {
                    e.setCancelled(true);
                }
                break;
            default:
                break;
        }
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.LOWEST)
    default void onHangingBreakByEntity(@NotNull HangingBreakByEntityEvent e) {
        final Optional<Player> damager;
        if (e.getRemover() instanceof Player player) {
            damager = Optional.of(player);
        } else if (e.getRemover() instanceof Projectile projectile
                && projectile.getShooter() instanceof Player player) {
            damager = Optional.of(player);
        } else {
            damager = Optional.empty();
        }

        // Se a entidade que quebrou não é um jogador (ex: água, mob, etc) e está na
        // claim, blockeia
        if (damager.isEmpty()) {
            if (isInClaim(e.getEntity().getLocation())) {
                e.setCancelled(true);
            }
            return;
        }

        // Se é um jogador, deixamos o check base do cloplib resolver usando o sistema
        // de trust
        final OnlineUser user = getPlugin().getOnlineUser(damager.get());
        if (getPlugin().cancelOperation(Operation.of(
                user,
                OperationType.BREAK_HANGING_ENTITY,
                BukkitHuskClaims.Adapter.adapt(e.getEntity().getLocation())))) {
            e.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.LOWEST)
    default void onArmorStandDamage(@NotNull EntityDamageByEntityEvent e) {
        if (!(e.getEntity() instanceof ArmorStand)) {
            return;
        }

        final Optional<Player> damager;
        if (e.getDamager() instanceof Player player) {
            damager = Optional.of(player);
        } else if (e.getDamager() instanceof Projectile projectile
                && projectile.getShooter() instanceof Player player) {
            damager = Optional.of(player);
        } else {
            damager = Optional.empty();
        }

        // Se a entidade que causou dano não é jogador (ex: fogo, lava, mob) cancela na
        // claim
        if (damager.isEmpty()) {
            if (isInClaim(e.getEntity().getLocation())) {
                e.setCancelled(true);
            }
            return;
        }

        // Se é jogador, verifica operação de trust
        final OnlineUser user = getPlugin().getOnlineUser(damager.get());
        if (getPlugin().cancelOperation(Operation.of(
                user,
                OperationType.PLAYER_DAMAGE_ENTITY,
                BukkitHuskClaims.Adapter.adapt(e.getEntity().getLocation())))) {
            e.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.LOWEST)
    default void onArmorStandDamageEnvironment(@NotNull EntityDamageEvent e) {
        if (!(e.getEntity() instanceof ArmorStand)) {
            return;
        }

        if (e instanceof EntityDamageByEntityEvent) {
            return; // Tratado no evento acima
        }

        // Se sofreu dano do ambiente em um claim (explosão, bloco caindo, fogo),
        // bloqueia
        switch (e.getCause()) {
            case BLOCK_EXPLOSION:
            case ENTITY_EXPLOSION:
            case FIRE:
            case FIRE_TICK:
            case LAVA:
            case FALLING_BLOCK:
            case CONTACT:
            case MAGIC:
                if (isInClaim(e.getEntity().getLocation())) {
                    e.setCancelled(true);
                }
                break;
            default:
                break;
        }
    }

    default boolean isInClaim(@NotNull Location location) {
        return getPlugin().getClaimWorld(BukkitHuskClaims.Adapter.adapt(location.getWorld()))
                .flatMap(claimWorld -> claimWorld.getClaimAt(BukkitHuskClaims.Adapter.adapt(location)))
                .isPresent();
    }

    @NotNull
    BukkitHuskClaims getPlugin();

}
