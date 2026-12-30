# Roteiro de Resolução para IA — B-07: Monitorar Disponibilidade Online/Offline das Estações

**Etapa:** 1.2 (MVP) | **Escopo:** `[OCPP]` | **Prioridade:** Alta | **Dependências:** Nenhuma

---

## 1. Contexto Obrigatório (Ler Antes de Agir)
1. `AGENTS.md` e `planejamento/INTEGRACAO.txt` (seção 4.1 — evento `OcppStationAvailabilityChanged`, `CF-09`).
2. `planejamento/GRUPO_B.txt` (tarefa `B-07`).
3. Arquivos-alvo: `ocpp/ws/SessionContextStoreImpl.java`, `ocpp/ws/PingTask.java`, `repository/ChargePointRepository.java` (+ impl), `service/notification/OcppStationAvailabilityChanged.java`.

## 2. Objetivo & Fronteiras
- **Fazer:** Criar regra única e confiável de status online/offline (sessão WS ativa ou heartbeat dentro de timeout configurável, cobrindo também SOAP), persistir períodos offline no banco (base para uptime/SLA), publicar o evento `OcppStationAvailabilityChanged` a cada transição real e resolver o `TODO` de falha no `PingTask`.
- **NÃO fazer:** Não envie e-mails, SMS ou alertas diretamente (o envio de alertas fica para `D-16`).

## 3. Passo a Passo (Ordens Simples)
1. **Criar migração Flyway:** Crie `V1_2_<AAAAMMDDHHmm>__b_station_availability.sql` para registrar histórico de períodos offline (`charge_box_id`, `offline_since`, `online_at`, `reason`) com índices para cálculo de uptime por período.
2. **Definir regra única de online/offline:** Configure timeout em `steve.ocpp.availability.*`. Uma estação está online se tiver sessão WS saudável dentro do timeout ou heartbeat recente (SOAP/WS).
3. **Tratar falha no `PingTask`:** Resolva o `TODO` em `PingTask.java` fechando/invalidando sessões mortas quando o ping falhar ou exceder limite de tentativas.
4. **Publicar `OcppStationAvailabilityChanged`:** Crie/finalize o evento (`chargeBoxId`, `online`, `since`, `reason`) e dispare apenas nas transições de estado (evitando spam repetido), sempre após o commit da persistência.
5. **Integrar com `ChargePointStatusQuery`:** Garanta que `isOnline(chargeBoxId)` use essa regra única.

## 4. Checklist de Segurança (Obrigatório)
- [ ] Evitar storm de eventos/escritas em quedas de rede em massa (transição idempotente por estação).
- [ ] Sessões WebSocket mortas são encerradas corretamente para liberar recursos do servidor.

## 5. Checklist de Usabilidade & DX (Obrigatório)
- [ ] Timeout configurável por ambiente com valor padrão sensato (compatível com intervalo de heartbeat).
- [ ] Motivo da transição (`WS_DISCONNECTED`, `PING_TIMEOUT`, `HEARTBEAT_TIMEOUT`, `CONNECTED`) claro para dashboards e alertas.

## 6. Validação & Critério de Conclusão
- Teste simulando queda de rede comprovando detecção offline em `<= timeout + 1 min` e disparo do evento.
- Teste comprovando cálculo de uptime por período a partir da tabela de períodos offline.
