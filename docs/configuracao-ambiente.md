# Configuração de Variáveis de Ambiente e Segredos (D-01)

Este documento lista todas as variáveis de ambiente suportadas pelo **Projeto EV (CSMS SteVe)** para garantir **zero segredos versionados** no repositório (12-Factor App / OWASP ASVS).

---

## 1. Regras Obrigatórias
- **Nunca** faça commit de arquivos `.env`, senhas, chaves privadas, tokens ou keystores (protegidos por `.gitignore` e verificados por `gitleaks` no CI).
- Em **desenvolvimento local**, copie `.env.example` para `.env` e ajuste os valores locais.
- Em **produção / homologação**, injete todas as variáveis sensíveis por meio de um **Secret Manager** ou **Kubernetes Secret** (veja `k8s/yaml/Secret.example.yaml`).
- Se alguma variável obrigatória (sem valor padrão) não estiver definida nos perfis `prod`, `docker` ou `kubernetes`, a aplicação **falhará imediatamente na inicialização** (*fail-fast*).

---

## 2. Catálogo de Variáveis de Ambiente

### Banco de Dados (MySQL 8.4)
| Variável | Obrigatória em Prod | Padrão | Descrição |
| :--- | :---: | :---: | :--- |
| `DB_IP` (ou `DB_HOST` no K8s) | Sim | `localhost` / `db` | Endereço/host do servidor MySQL 8.4. |
| `DB_PORT` | Não | `3306` | Porta TCP do MySQL. |
| `DB_SCHEMA` (ou `DB_DATABASE` no K8s) | Não | `projetoev` | Nome do schema/banco da aplicação. |
| `DB_USER` (ou `DB_USERNAME` no K8s) | **Sim** | *(nenhum)* | Usuário dedicado do banco (privilégio mínimo). |
| `DB_PASSWORD` | **Sim** | *(nenhum)* | Senha do usuário do banco. |

### Painel Administrativo e API REST
| Variável | Obrigatória em Prod | Padrão | Descrição |
| :--- | :---: | :---: | :--- |
| `AUTH_USER` (ou `ADMIN_USERNAME` no K8s) | **Sim** | *(nenhum)* | Usuário do administrador inicial criado no bootstrap. |
| `AUTH_PASSWORD` (ou `ADMIN_PASSWORD` no K8s) | **Sim** | *(nenhum)* | Senha forte do administrador inicial (`>= 12` caracteres). |
| `WEBAPI_KEY` | Não | `STEVE-API-KEY` | Nome do header de autenticação da API legada. |
| `WEBAPI_VALUE` | Recomendada | *(vazio)* | Segredo da API legada (vazio bloqueia chamadas). |

### Servidor Web / TLS
| Variável | Obrigatória em Prod | Padrão | Descrição |
| :--- | :---: | :---: | :--- |
| `HTTPS_ENABLED` | Não | `false` | Habilita TLS direto no Jetty (em produção recomenda-se proxy reverso na `D-05`). |
| `HTTPS_PORT` | Não | `8443` | Porta HTTPS quando `HTTPS_ENABLED=true`. |
| `KEYSTORE_PATH` | Se HTTPS=true | *(vazio)* | Caminho do keystore PKCS12/JKS fora do repositório. |
| `KEYSTORE_PASSWORD` | Se HTTPS=true | *(vazio)* | Senha do keystore TLS. |

### OCPP Segurança (Perfil 3 — Assinatura Local de CSR)
| Variável | Obrigatória em Prod | Padrão | Descrição |
| :--- | :---: | :---: | :--- |
| `OCPP_RSA_CA_CERT_PEM` | Se CSR RSA local | *(vazio)* | Certificado PEM da CA RSA. |
| `OCPP_RSA_CA_KEY_PEM` | Se CSR RSA local | *(vazio)* | Chave privada PEM da CA RSA (injetar via Secret). |
| `OCPP_RSA_CA_KEY_PASSWORD` | Se chave protegida | *(vazio)* | Senha da chave privada RSA. |
| `OCPP_RSA_CA_CHAIN_PEM` | Se CSR RSA local | *(vazio)* | Cadeia PEM da CA RSA. |
| `OCPP_ECDSA_CA_CERT_PEM` | Se CSR ECDSA local | *(vazio)* | Certificado PEM da CA ECDSA. |
| `OCPP_ECDSA_CA_KEY_PEM` | Se CSR ECDSA local | *(vazio)* | Chave privada PEM da CA ECDSA (injetar via Secret). |
| `OCPP_ECDSA_CA_KEY_PASSWORD` | Se chave protegida | *(vazio)* | Senha da chave privada ECDSA. |
| `OCPP_ECDSA_CA_CHAIN_PEM` | Se CSR ECDSA local | *(vazio)* | Cadeia PEM da CA ECDSA. |

### Comportamento da Aplicação
| Variável | Obrigatória em Prod | Padrão | Descrição |
| :--- | :---: | :---: | :--- |
| `RELEASE_CHECK_ENABLED` | Não | `false` | Controla se o servidor consulta a API pública do GitHub para checar versões do upstream. Desligado por padrão em produção. |

---

## 3. Como Gerar Segredos Fortes (PowerShell)
```powershell
# Gera uma senha/token aleatório seguro de 32 bytes em Base64
[Convert]::ToBase64String((1..32 | ForEach-Object { [byte](Get-Random -Minimum 0 -Maximum 256) }))
```
