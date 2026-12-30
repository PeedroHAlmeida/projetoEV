# Prontidão para Certificação OCPP 1.6 (OCTT) — Projeto EV (B-17)

## Perfis OCPP 1.6 Cobertos
1. **Core Profile:** `BootNotification`, `Heartbeat`, `Authorize`, `StartTransaction`, `StopTransaction`, `MeterValues`, `StatusNotification`, `RemoteStartTransaction`, `RemoteStopTransaction`, `Reset`, `UnlockConnector`, `ChangeConfiguration`, `GetConfiguration`, `DataTransfer` (`DataTransferRegistry`).
2. **Smart Charging Profile:** `SetChargingProfile` / `ClearChargingProfile` com balanceamento dinâmico por local (`DynamicLoadBalancer` + `SiteLimitProvider`).
3. **Reservation Profile:** `ReserveNow`, `CancelReservation` e expiração automática (`ReservationLifecycleService`).
4. **Firmware Management Profile:** `UpdateFirmware`, `SignedUpdateFirmware` com campanhas controladas (`FleetCampaignService`).
5. **Security Whitepaper (Perfis 1, 2 e 3):** `ProxyTlsValidationService`, `OcppSecurityHardeningService`, `ManagedPkiService`.

## Evidências Automatizadas
- Suítes `Ocpp16JsonCsmsCertificationIT`, `Ocpp16BenchScriptIT`, `OcppCommercialE2eTest` e `Etapa23OcppAdvancedTest` executadas no CI (`.github/workflows/main.yml`).
