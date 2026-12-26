# Energia por transação (B-02)

A energia entregue é calculada pelo CSMS e gravada em `transaction_energy`, em Wh inteiros.
Os dados brutos (`transaction_start`, `transaction_stop`, `connector_meter_value`) não são alterados.

## Tabela `transaction_energy`

| Coluna | Significado |
|---|---|
| `energy_wh` | Energia em Wh. `NULL` quando não é possível saber (não equivale a zero) |
| `source` | `STATION_STOP`, `METER_VALUES`, `NEXT_TRANSACTION` ou `NONE` |
| `needs_review` / `review_reasons` | Se o valor precisa ser conferido, e por quê |
| `revision` | `0` enquanto a transação não foi finalizada; começa em `1` e sobe quando a energia ou a marca de revisão mudam |

A marca de revisão de uma transação finalizada é permanente: os motivos já gravados são somados aos novos,
e nenhum dado posterior os remove. Só uma conferência humana pode retirá-la, e ainda não há tela para isso
(D-06/D-09). Com `revision` 0, `REJECTED_STOP` é substituído quando a transação é finalizada.

Transação sem linha significa "não calculado": as anteriores à B-02 não são preenchidas.

## Quando é calculada

- StopTransaction aceito.
- Parada manual (painel ou API).
- MeterValues com `transactionId` de uma transação já parada (a leitura tardia é gravada).
- StopTransaction rejeitado em transação aberta: linha sem valor, com `REJECTED_STOP`.

Uma falha no cálculo não muda a resposta ao carregador: é registrada no log com o número da transação,
e `TransactionEnergyService.recalculate(pk)` refaz o cálculo. Não há varredura automática (ver B-05).

## Regras

1. Parada pela estação: `meterStop - meterStart`.
2. Parada manual: última leitura de energia válida menos `meterStart`.
3. Parada manual sem leitura válida: estimativa pela transação seguinte (com revisão) ou `NULL`.

Leitura de energia: measurand ausente ou `Energy.Active.Import.Register`; unidade ausente, `Wh` ou `kWh`;
formato diferente de `SignedData`; valor numérico não negativo; sem fase (fases não são somadas);
location ausente ou `Outlet` (`Inlet` só se não houver outra). Leituras com `transactionId` valem de
5 minutos antes do início até 5 minutos depois do fim (na parada manual, sem limite final). Leituras sem
`transactionId` valem apenas entre o início e o fim, e não disparam recálculo quando chegam depois.

O resultado é arredondado para baixo.

Números são aceitos com até 32 caracteres, até 15 dígitos inteiros e escala entre -15 e 20. Fora disso o
valor é tratado como inválido (`INVALID_SAMPLE` ou `INVALID_METER_VALUE`), o que protege o cálculo contra
expoentes extremos. O texto recebido continua gravado.

O medidor é considerado em regressão quando uma leitura fica mais de 1 Wh abaixo do maior valor já visto.

## Motivos de revisão

| Motivo | Situação |
|---|---|
| `NO_DATA` | Parada manual sem nenhuma leitura de energia utilizável |
| `ZERO_METER` | `meterStart` e `meterStop` zerados, sem leituras |
| `INVALID_METER_VALUE` | `meterStart` ou valor final inválido ou negativo |
| `INVALID_SAMPLE` | Leitura não numérica ou negativa (ignorada) |
| `PHASE_ONLY` | Só há leituras por fase |
| `SIGNED_DATA_ONLY` | Parada manual em que só há leituras assinadas |
| `METER_REGRESSION` | O medidor andou para trás ou reiniciou |
| `SAMPLES_MISMATCH` | Leitura acima do `meterStop`, ou leitura `Transaction.End` diferente dele, além de `max(100 Wh, 2%)` |
| `NEXT_TRANSACTION_ESTIMATE` | Valor vindo do início da transação seguinte |
| `IMPLAUSIBLE_VALUE` | Acima do limite por sessão ou de potência média. Na parada manual com leituras, a duração vai até a última leitura usada, porque o horário da parada é estimado |
| `REJECTED_STOP` | StopTransaction rejeitado; a transação continua aberta |

## Configuração

```yaml
steve:
  ocpp:
    energy:
      max-session-energy-wh: 500000
      max-average-power-w: 400000
```

## Operação

- A migração `V1_2_202612261900__b_transaction_energy.sql` é aplicada pelo build Maven.
- A exportação completa inclui `transaction_energy.csv`. Ao importar um arquivo exportado por versão
  anterior (sem esse CSV), o log mostra um aviso: linhas já existentes podem não corresponder às
  transações importadas e devem ser conferidas.
- Um arquivo exportado por esta versão não é aceito por versões anteriores.

## Pendências a resolver antes da C-05 (cobrança)

- Limitar o recálculo causado por excesso de leituras tardias (B-18).
- Varrer transações sem linha ou com cálculo falho (B-05). Até lá, linha ausente significa não cobrar.
- Limpar `transaction_energy` ao importar um ZIP antigo (hoje há apenas um aviso no log).
- Leitura tardia pode mudar a energia de uma parada manual sem marca de revisão anterior: a C-05 deve
  conferir transações com `revision` maior que 1.

## Pendências de validação

Só um carregador real comprova unidades, comportamento do medidor entre sessões, measurands e fases
enviados, paradas offline e a adequação dos limites.
