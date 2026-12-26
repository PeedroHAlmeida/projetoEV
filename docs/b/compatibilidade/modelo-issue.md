# Modelo de issue de defeito de bancada

Título: `[B-01][<fabricante> <modelo>] <passo do roteiro>: <resumo>`

Antes de publicar, remova senhas, o valor de `AuthorizationKey`, o cabeçalho `Authorization`, idTags reais e
dados pessoais dos logs e das capturas.

```
Severidade: crítica | alta | média | baixa
  crítica = impede recarregar ou encerrar, perde ou duplica transação, mede energia errada ou fura a
            autenticação

Equipamento: fabricante, modelo, firmware
SteVe: commit
Perfil de segurança: 0 | 1
Passo do roteiro:

Passos para reproduzir:
1.

Resultado esperado:

Resultado obtido:

Frequência: sempre | intermitente (x de y tentativas)

Origem provável: SteVe | carregador | não determinada

Evidências (log com horário, requisição e resposta, sem dados sensíveis):
```
