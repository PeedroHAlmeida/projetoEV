# Roteiro de validação em bancada (B-01 / OCP-01)

Execute o roteiro completo uma vez para cada combinação de fabricante, modelo e firmware, e registre o
resultado em [matriz.md](matriz.md). Defeitos seguem o [modelo-issue.md](modelo-issue.md).

A tarefa só é concluída com o roteiro aprovado em pelo menos 2 modelos comerciais, a matriz publicada e os
defeitos críticos corrigidos ou com tarefa aberta. Testes com simulador não substituem o equipamento.

Escopo: OCPP 1.6J, perfis de segurança 0 e 1. Os perfis 2 e 3 entram depois da B-09.

## 1. Preparação

- Rede isolada. Os perfis 0 e 1 trafegam sem TLS.
- Use senha e idTags exclusivos da bancada, nunca os de produção.
- O carregador precisa alcançar o host do SteVe na porta HTTP configurada (confira IP e firewall).
- Confirme que o SteVe em execução foi gerado a partir do código atual e anote o commit.
- Mantenha `auto.register.unknown.stations = false`.
- Cadastre a estação (chargeBoxId) em `/steve/manager/chargepoints`.
- Cadastre em `/steve/manager/ocppTags` uma tag válida, uma bloqueada e uma expirada. Deixe uma quarta sem
  cadastro para o caso de tag desconhecida.
- Configure no carregador a URL `ws://<host>:<porta>/steve/websocket/CentralSystemService/<chargeBoxId>`,
  com o subprotocolo `ocpp1.6`. Alguns equipamentos acrescentam o chargeBoxId sozinhos: anote o
  comportamento.

Os comandos são enviados em `/steve/manager/operations/v1.6/`, e o resultado aparece em
`/steve/manager/operations/tasks`.

## 2. Evidências

Para cada passo, guarde o trecho do log do SteVe com a requisição e a resposta, o horário e o que foi
observado no equipamento. Antes de anexar, remova senhas, o valor de `AuthorizationKey`, o cabeçalho
`Authorization`, idTags reais e dados pessoais.

Resultado de cada passo: **OK**, **NOK** (abrir issue), **NS** (o equipamento declara não suportar) ou
**NT** (não testado).

## 3. Passos

### Conexão e registro

| Id | Passo | Resultado esperado |
|---|---|---|
| BOOT-A | Estação com "Registration status" Accepted; reiniciar o carregador | BootNotification respondido com Accepted; fabricante, modelo e firmware aparecem nos detalhes da estação |
| BOOT-P | Mudar o status para Pending; reiniciar | Resposta Pending; o carregador repete o Boot após o intervalo; anotar se envia outras mensagens enquanto isso |
| BOOT-R | Mudar o status para Rejected; reiniciar | Resposta Rejected; o carregador só volta a enviar Boot após o intervalo; anotar se envia outras mensagens |
| HB | Voltar para Accepted e deixar ocioso por mais de um intervalo (tela Settings, Heartbeat Interval) | Heartbeats no intervalo; "Last Heartbeat Timestamp" atualizado |
| STATUS | Plugar e desplugar o cabo | StatusNotification por conector coerente com o estado físico (Available, Preparing etc.) |

Uma estação não cadastrada recebe HTTP 404 no handshake e não chega a enviar o Boot.

### Autorização e recarga

| Id | Passo | Resultado esperado |
|---|---|---|
| AUTH-OK | Apresentar a tag válida | Authorize: Accepted |
| AUTH-NOK | Apresentar as tags bloqueada, expirada e desconhecida | Blocked, Expired e Invalid; a recarga não inicia |
| START | Plugar e apresentar a tag válida | StartTransaction com meterStart; transação em `/steve/manager/transactions`; conector Charging |
| METER | Carregar por pelo menos 10 minutos | MeterValues periódicos; anotar measurands, unidades (Wh ou kWh) e intervalo |
| STOP | Encerrar com a mesma tag | StopTransaction com meterStop e reason; energia coerente com o visor ou medidor do equipamento |

### Comandos remotos

| Id | Passo | Resultado esperado |
|---|---|---|
| RSTART | RemoteStartTransaction com o cabo plugado; repetir sem cabo | Accepted e a recarga inicia; sem cabo, anotar o tempo até desistir |
| RSTOP | RemoteStopTransaction da transação ativa | Accepted, StopTransaction com reason Remote |
| RESET-S | Reset Soft, ocioso e durante uma recarga | Accepted, novo Boot; a transação é encerrada corretamente |
| RESET-H | Reset Hard, ocioso e durante uma recarga | Accepted, novo Boot; anotar se o StopTransaction chega depois |
| UNLOCK | UnlockConnector com o cabo plugado | Unlocked e o conector destrava fisicamente; NotSupported se o cabo for fixo |
| GETCONF | GetConfiguration sem chaves | Lista de chaves; anexar à issue ou à pasta de evidências |
| CHGCONF | ChangeConfiguration de `MeterValueSampleInterval`; conferir com GetConfiguration | Accepted (ou RebootRequired) e o novo valor passa a valer |
| TRIGGER | TriggerMessage: BootNotification, Heartbeat, StatusNotification, MeterValues, DiagnosticsStatusNotification, FirmwareStatusNotification | Accepted e a mensagem pedida chega; anotar as respostas NotImplemented ou Rejected |

### Resiliência (recomendado)

| Id | Passo | Resultado esperado |
|---|---|---|
| OFFLINE | Cortar a rede durante uma recarga, encerrar no equipamento e religar | StartTransaction e StopTransaction entregues depois, sem transação duplicada |

### Segurança

| Id | Passo | Resultado esperado |
|---|---|---|
| SEC-0 | "Security Profile" 0, sem senha | Conecta |
| SEC-1 | "Security Profile" 1 e "Basic Auth Password" de 16 a 40 caracteres na estação; configurar a mesma senha no carregador (usuário igual ao chargeBoxId) | Conecta |
| SEC-1X | Senha errada no carregador | Handshake recusado com HTTP 401 |
| SEC-1K | ChangeConfiguration de `AuthorizationKey` (opcional no equipamento) | Accepted e a estação reconecta com a nova senha |

Antes do SEC-1K, garanta acesso físico ou local ao carregador para redefinir a senha se ele não reconectar.

## 4. Cobertura automatizada

O lado do CSMS é coberto por `Ocpp16JsonCsmsCertificationIT` e `Ocpp16BenchScriptIT`, em
`src/test/java/de/rwth/idsg/steve/certification/ocpp16/`. Os testes não exercitam o equipamento.
