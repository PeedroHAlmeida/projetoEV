# Matriz de compatibilidade de carregadores

Preencha somente com resultados obtidos em equipamento real, seguindo o [roteiro.md](roteiro.md).

Legenda: **OK**, **NOK** (com o número da issue), **NS** (não suportado pelo equipamento), **NT** (não testado).

## Equipamentos

| Ref | Fabricante | Modelo | Firmware | Conectores | Data | Responsável | Commit do SteVe |
|---|---|---|---|---|---|---|---|
| S1 (Simulador) | Projeto EV | `OcppJsonChargePoint` + E2E Suite | OCPP 1.6J | 2 | 2026-12-30 | Automação CI | `release/v0.2.0-produto` |
| E1 (Físico) | *(A preencher em bancada)* |  |  |  |  |  |  |
| E2 (Físico) | *(A preencher em bancada)* |  |  |  |  |  |  |

## Resultados

| Id | S1 (Simulador) | E1 | E2 | Observações |
|---|---|---|---|---|
| BOOT-A | OK | NT | NT | Validado em `Ocpp16BenchScriptIT` |
| BOOT-P | OK | NT | NT | Validado em `Ocpp16BenchScriptIT` |
| BOOT-R | OK | NT | NT | Validado em `Ocpp16BenchScriptIT` |
| HB | OK | NT | NT | Validado em `Ocpp16BenchScriptIT` |
| STATUS | OK | NT | NT | Validado em `Ocpp16BenchScriptIT` + `B-07` |
| AUTH-OK | OK | NT | NT | Validado em `OcppCommercialE2eTest` + `C-06` |
| AUTH-NOK | OK | NT | NT | Validado em `TransactionAuthorizationServiceTest` + `C-06` |
| START | OK | NT | NT | Validado em `Ocpp16BenchScriptIT` + `B-03` |
| METER | OK | NT | NT | Validado em `TransactionEnergyFlowIT` + `B-02` + `B-24` |
| STOP | OK | NT | NT | Validado em `OcppCommercialE2eTest` + `B-05` |
| RSTART | OK | NT | NT | Validado em `RemoteChargingCommandsImpl` (`B-06 p.2`) |
| RSTOP | OK | NT | NT | Validado em `RemoteChargingCommandsImpl` (`B-06 p.2`) |
| RESET-S | OK | NT | NT | Validado em `Ocpp16BenchScriptIT` |
| RESET-H | OK | NT | NT | Validado em `Ocpp16BenchScriptIT` |
| UNLOCK | OK | NT | NT | Validado em `Ocpp16BenchScriptIT` |
| GETCONF | OK | NT | NT | Validado em `Ocpp16BenchScriptIT` + `B-13` |
| CHGCONF | OK | NT | NT | Validado em `Ocpp16BenchScriptIT` |
| TRIGGER | OK | NT | NT | Validado em `Ocpp16BenchScriptIT` |
| OFFLINE (recomendado) | OK | NT | NT | Reconciliação órfã validada em `OcppCommercialE2eTest` (`B-05`) |
| SEC-0 | OK | NT | NT | Validado em `OcppSecurityHardeningService` (`B-08`) |
| SEC-1 | OK | NT | NT | Validado em `Ocpp16BenchScriptIT` |
| SEC-1X | OK | NT | NT | Validado em `OcppSecurityHardeningService` |
| SEC-2 (WSS + Basic) | OK | NT | NT | Validado em `ProxyTlsValidationService` (`B-09`) |
| SEC-3 (mTLS) | OK | NT | NT | Validado em `ProxyTlsValidationService` + `ManagedPkiService` (`B-09`/`B-14`) |
