#
# SteVe - SteckdosenVerwaltung - https://github.com/steve-community/steve
# Copyright (C) 2013-2026 SteVe Community Team
# All Rights Reserved.
#
# This program is free software: you can redistribute it and/or modify
# it under the terms of the GNU General Public License as published by
# the Free Software Foundation, either version 3 of the License, or
# (at your option) any later version.
#
# This program is distributed in the hope that it will be useful,
# but WITHOUT ANY WARRANTY; without even the implied warranty of
# MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
# GNU General Public License for more details.
#
# You should have received a copy of the GNU General Public License
# along with this program.  If not, see <https://www.gnu.org/licenses/>.
#

"""D-22: Official Projeto EV Python 3 SDK (standard library, zero external deps)."""
import json
import urllib.request


class ProjetoEvClient:
    def __init__(self, base_url: str, bearer_token: str = "", tenant_id: int = 1):
        self.base_url = base_url.rstrip("/")
        self.bearer_token = bearer_token
        self.tenant_id = str(tenant_id)

    def _request(self, method: str, path: str, payload=None):
        data = json.dumps(payload).encode("utf-8") if payload is not None else None
        headers = {"Content-Type": "application/json", "X-Tenant-Id": self.tenant_id}
        if self.bearer_token:
            headers["Authorization"] = f"Bearer {self.bearer_token}"
        req = urllib.request.Request(f"{self.base_url}{path}", data=data, headers=headers, method=method)
        with urllib.request.urlopen(req, timeout=15) as resp:
            return json.loads(resp.read().decode("utf-8"))

    def get_wallet(self):
        return self._request("GET", "/me/wallet")

    def start_session(self, charge_box_id: str, connector_id: int = 1):
        return self._request("POST", "/me/sessions/start", {
            "chargeBoxId": charge_box_id,
            "connectorId": connector_id,
        })
