# Roteiro de Resolução para IA — C-04: Cadastro Comercial de Operadores e Locais de Recarga

**Etapa:** 1.1 (MVP) | **Escopo:** `[Back]` | **Prioridade:** Crítica | **Dependências:** Nenhuma

---

## 1. Contexto Obrigatório (Ler Antes de Agir)
1. `AGENTS.md` (integridade de tabelas core e regra sobre `charge_box`).
2. `planejamento/INTEGRACAO.txt` (seção 4.3 — contrato `LocationService`).
3. `planejamento/GRUPO_C.txt` (tarefa `C-04`).

## 2. Objetivo & Fronteiras
- **Fazer:** Criar o modelo comercial base no novo pacote `location/`: entidades **Operador** (dados fiscais) e **Local/Site** (endereço, latitude/longitude, horário de funcionamento, acesso público/privado, potência máxima contratada para Smart Charging `B-12`), tabela de vínculo `charge_box_location` (1 estação → no máximo 1 local) com coluna `tenant_id` padrão (preparando `C-09`), e serviço `LocationService`.
- **NÃO fazer:** **NÃO altere a tabela `charge_box`** (mantenha a tabela core do SteVe intacta usando tabela satélite). Não crie telas JSP nem endpoints REST (ficam para `D-06`/`D-07`).

## 3. Passo a Passo (Ordens Simples)
1. **Criar migração Flyway:** Crie `V1_2_<AAAAMMDDHHmm>__c_location.sql` com:
   - `operator` (id, `tenant_id`, razão social, nome fantasia, CNPJ/documento fiscal, ativo, timestamps UTC).
   - `location` (id, `tenant_id`, `operator_id`, nome, endereço, lat/lng, horário, `access_type` PUBLIC/PRIVATE, `max_power_kw`, ativo, timestamps UTC).
   - `charge_box_location` (`charge_box_id` UNIQUE, `location_id` FK, `tenant_id`, timestamps UTC) garantindo que uma estação pertença a no máximo um local.
   - Preencher `tenant_id` com um valor padrão (ex.: `1`) para facilitar a evolução na `C-09`.
2. **Criar pacote `location/`:** Implemente DTOs/records, validações (CNPJ/coordenadas/potência > 0), repositório jOOQ e `LocationService`.
3. **Implementar contrato `LocationService`:**
   - CRUD de Operador e Local.
   - `assignChargeBox(long locationId, String chargeBoxId)` e desvinculação.
   - `Optional<Location> findByChargeBox(String chargeBoxId)`.
4. **Escrever testes de integração:** Cubra criação, atualização, tentativa de vincular a mesma estação em dois locais (deve falhar de forma controlada) e consultas por `chargeBoxId`.

## 4. Checklist de Segurança (Obrigatório)
- [ ] Consultas exclusivamente em jOOQ parametrizado.
- [ ] Validação rigorosa de entrada (CNPJ/CPF, faixas válidas de latitude `-90..90`, longitude `-180..180`, potência positiva).
- [ ] Nenhuma alteração na tabela core `charge_box`.
- [ ] Operações de escrita anotadas para controle de acesso futuro/RBAC (`ADMIN` / `OPERADOR`).

## 5. Checklist de Usabilidade & DX (Obrigatório)
- [ ] Exceções de negócio claras em pt-BR (ex.: "Estação já vinculada ao local X").
- [ ] Campos de endereço e coordenadas estruturados para exibição direta no mapa do painel (`D-07`) e do app (`D-08`).
- [ ] Datas em `java.time.Instant` (UTC).

## 6. Validação & Critério de Conclusão
- Aplicar migração em banco vazio e em banco com dados existentes.
- Rodar testes unitários e `*IT` do pacote `location/`.
- Confirmar que o contrato de `LocationService` bate exatamente com `planejamento/INTEGRACAO.txt`.
