# Banco de Dados — Projeto EV (MySQL 8.4)

Esta pasta centraliza os scripts SQL do banco de dados **próprio em MySQL 8.4** (`projetoev`) — sem depender de MariaDB — incluindo criação do banco e usuário, estrutura completa de tabelas e relacionamentos, carga inicial realista e consultas de teste.

---

## Arquivos e Ordem de Execução

| Ordem | Arquivo | Finalidade |
| :---: | :--- | :--- |
| 1 | `01_create_database.sql` | Cria o banco `projetoev` (`utf8mb4`, UTC) e o usuário dedicado `projetoev_app` com privilégios restritos ao banco do projeto. |
| 2 | `02_schema_and_relationships.sql` | Cria todas as tabelas, chaves primárias, chaves estrangeiras (`FOREIGN KEY`), índices, constraints e views do núcleo OCPP (SteVe) + tabelas satélites comerciais do Projeto EV. |
| 3 | `03_seed_data.sql` | Gera uma carga inicial realista e idempotente (operador, locais no Brasil, estações AC/DC, conectores, motoristas, tags RFID, tarifas, transações, medições, energia em Wh, reservas, carteira e cobranças). |
| 4 | `04_test_queries.sql` | Conjunto de consultas SQL para validar integridade referencial, volumetria, cálculo de kWh/receita, transações abertas/em revisão, disponibilidade de conectores e saldo de carteira. |

---

## Como Executar no MySQL 8.4 (Windows)

### Opção A — Usando o banco para rodar a aplicação SteVe (Flyway + jOOQ)
1. Execute **`01_create_database.sql`** como `root` no MySQL Workbench ou PowerShell:
   ```powershell
   & "C:\Program Files\MySQL\MySQL Server 8.4\bin\mysql.exe" -u root -p < database\01_create_database.sql
   ```
2. Compile e suba o projeto com o perfil **`mysql`** (`-Pdev,mysql`). O Flyway aplicará automaticamente as 50 migrações oficiais em `projetoev` e o jOOQ gerará o código.
3. Depois que a aplicação criar as tabelas via Flyway, você pode rodar `03_seed_data.sql` (para carga de desenvolvimento) e `04_test_queries.sql` (para validar as consultas).

### Opção B — Subir o modelo completo direto no MySQL (Standalone / Workbench)
Se quiser testar o modelo completo (núcleo OCPP + tabelas comerciais) diretamente no MySQL sem rodar o Maven antes:
```powershell
& "C:\Program Files\MySQL\MySQL Server 8.4\bin\mysql.exe" -u root -p < database\01_create_database.sql
& "C:\Program Files\MySQL\MySQL Server 8.4\bin\mysql.exe" -u projetoev_app -p projetoev < database\02_schema_and_relationships.sql
& "C:\Program Files\MySQL\MySQL Server 8.4\bin\mysql.exe" -u projetoev_app -p projetoev < database\03_seed_data.sql
& "C:\Program Files\MySQL\MySQL Server 8.4\bin\mysql.exe" -u projetoev_app -p projetoev < database\04_test_queries.sql
```

> **Atenção:** Nunca use a senha de desenvolvimento (`ProjetoEvDev#2026`) em produção. Em produção, defina a senha via variável de ambiente / secret manager (`AGENTS.md`, Seção 4).
