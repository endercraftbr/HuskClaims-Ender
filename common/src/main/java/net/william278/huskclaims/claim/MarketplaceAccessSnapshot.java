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

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

record MarketplaceAccessSnapshot(
        Claim claim,
        Map<UUID, String> trustedUsers,
        Map<String, String> trustedGroups,
        Map<String, String> trustedTags,
        Map<UUID, UUID> bannedUsers,
        boolean privateClaim,
        List<MarketplaceAccessSnapshot> children) {

    static MarketplaceAccessSnapshot capture(Claim claim) {
        return new MarketplaceAccessSnapshot(
                claim,
                new HashMap<>(claim.getTrustedUsers()),
                new HashMap<>(claim.getTrustedGroups()),
                new HashMap<>(claim.getTrustedTags()),
                new HashMap<>(claim.getBannedUsers()),
                claim.isPrivateClaim(),
                claim.getChildren().stream().map(MarketplaceAccessSnapshot::capture).toList());
    }

    void restore() {
        replace(claim.getTrustedUsers(), trustedUsers);
        replace(claim.getTrustedGroups(), trustedGroups);
        replace(claim.getTrustedTags(), trustedTags);
        replace(claim.getBannedUsers(), bannedUsers);
        claim.restoreMarketplacePrivateClaim(privateClaim);
        children.forEach(MarketplaceAccessSnapshot::restore);
    }

    private static <K, V> void replace(Map<K, V> target, Map<K, V> source) {
        target.clear();
        target.putAll(source);
    }
}
