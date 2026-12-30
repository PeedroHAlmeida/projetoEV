// D-22: Official Projeto EV JavaScript SDK (ES Module)
export class ProjetoEvClient {
  constructor({ baseUrl, bearerToken, tenantId = '1' }) {
    this.baseUrl = baseUrl.replace(/\/$/, '');
    this.bearerToken = bearerToken;
    this.tenantId = String(tenantId);
  }

  async request(path, options = {}) {
    const res = await fetch(`${this.baseUrl}${path}`, {
      ...options,
      headers: {
        'Content-Type': 'application/json',
        'X-Tenant-Id': this.tenantId,
        ...(this.bearerToken ? { Authorization: `Bearer ${this.bearerToken}` } : {}),
        ...(options.headers || {})
      }
    });
    if (!res.ok) throw new Error(`ProjetoEV API error ${res.status}`);
    return res.json();
  }

  getWallet() { return this.request('/me/wallet'); }
  startSession(chargeBoxId, connectorId = 1) {
    return this.request('/me/sessions/start', {
      method: 'POST',
      body: JSON.stringify({ chargeBoxId, connectorId })
    });
  }
}
