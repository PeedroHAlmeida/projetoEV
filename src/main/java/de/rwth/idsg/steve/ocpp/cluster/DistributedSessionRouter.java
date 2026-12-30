/*
 * SteVe - SteckdosenVerwaltung - https://github.com/steve-community/steve
 * Copyright (C) 2013-2026 SteVe Community Team
 * All Rights Reserved.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package de.rwth.idsg.steve.ocpp.cluster;

import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Distributed OCPP session ownership registry and cross-node command router for horizontal scaling (B-20).
 */
@Service
public class DistributedSessionRouter {

    private final Map<String, String> stationOwnerNode = new ConcurrentHashMap<>();
    private final Set<String> healthyNodes = ConcurrentHashMap.newKeySet();

    public void registerNode(String nodeId) {
        if (nodeId != null && !nodeId.isBlank()) {
            healthyNodes.add(nodeId);
        }
    }

    public void markNodeDown(String nodeId) {
        healthyNodes.remove(nodeId);
        stationOwnerNode.entrySet().removeIf(e -> nodeId.equals(e.getValue()));
    }

    public void bindSession(String chargeBoxId, String nodeId) {
        registerNode(nodeId);
        stationOwnerNode.put(chargeBoxId, nodeId);
    }

    public Optional<String> resolveOwnerNode(String chargeBoxId) {
        String owner = stationOwnerNode.get(chargeBoxId);
        if (owner == null || !healthyNodes.contains(owner)) {
            return Optional.empty();
        }
        return Optional.of(owner);
    }

    public boolean isLocalNode(String chargeBoxId, String localNodeId) {
        return resolveOwnerNode(chargeBoxId).map(n -> n.equals(localNodeId)).orElse(false);
    }

    public int totalBoundStations() {
        return stationOwnerNode.size();
    }
}
