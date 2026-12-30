# Acessibilidade WCAG 2.1 AA e Especificação de Apps Nativos (Android Auto / CarPlay) — Projeto EV (D-24)

## 1. Auditoria WCAG 2.1 AA (Painel SPA + App Motorista PWA)
- **Contraste:** Relação ≥ 4.5:1 em textos e ≥ 3:1 em componentes de interface (`#f8fafc` sobre `#0f172a` / `#1e293b`, `#052e16` sobre `#10b981`).
- **Semântica e Teclado:** Todos os inputs possuem `<label for="...">` explícito, foco visível (`outline: 2px solid`), navegação completa por `Tab`/`Enter` e regiões `aria-live="polite"` para feedbacks assíncronos.
- **Responsividade:** Layouts adaptativos testados de `360px` (mobile) até `1440px+` (desktop).

## 2. Arquitetura para Apps Nativos, Android Auto e Apple CarPlay
- **Camada de API única:** Os apps nativos (iOS/Android) consomem exclusivamente `/api/v1/auth/**`, `/api/v1/locations`, `/api/v1/me/**` e `/api/v1/realtime/events`.
- **Android Auto (Car App Library — POI Template):** Exibe estações próximas com disponibilidade em tempo real, potência (kW), tarifa estimada e navegação turn-by-turn.
- **Apple CarPlay (`CPPointOfInterestTemplate`):** Lista de pontos de recarga com status de conectores e início rápido de sessão por Plug & Charge (`B-22`) ou confirmação no veículo.
