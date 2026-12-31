/*
 * SteVe - SteckdosenVerwaltung - https://github.com/steve-community/steve
 * Copyright (C) 2013-2026 SteVe Community Team
 * All Rights Reserved.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
/* AF-021: Safe pt-BR UI translation restricted to structural UI elements (never mutates user data cells in tbody td). */
(function () {
  const EXACT_DICT = {
    'Charge Points': 'Estações de Recarga',
    'Charge Point Overview': 'Visão Geral das Estações',
    'Unknown Charge Points': 'Estações Desconhecidas',
    'ChargeBox ID': 'ID da Estação',
    'ChargeBox ID:': 'ID da Estação:',
    'ChargeBox PK:': 'ID Interno (PK):',
    'Description': 'Descrição',
    'Description:': 'Descrição:',
    'Note': 'Observação',
    'Note:': 'Observação:',
    'OCPP Protocol': 'Protocolo OCPP',
    'Ocpp Version:': 'Versão OCPP:',
    'Last Heartbeat': 'Último Heartbeat',
    'Heartbeat Period': 'Período de Heartbeat',
    'Heartbeat Period:': 'Período de Heartbeat:',
    'Registration status': 'Status de Registro',
    'Registration status:': 'Status de Registro:',
    'Security Profile': 'Perfil de Segurança',
    'Security Profile:': 'Perfil de Segurança:',
    'Address': 'Endereço',
    'OCPP Tags': 'Tags OCPP / RFID',
    'OCPP Tag Overview': 'Visão Geral das Tags OCPP',
    'ID Tag': 'ID da Tag',
    'ID Tag:': 'ID da Tag:',
    'Parent ID Tag': 'Tag Pai (Parent ID)',
    'Parent ID Tag:': 'Tag Pai (Parent ID):',
    'Expiry Date/Time': 'Data/Hora de Expiração',
    'In Transaction?': 'Em Transação?',
    'Blocked?': 'Bloqueada?',
    'Users': 'Usuários / Motoristas',
    'User Overview': 'Visão Geral de Usuários',
    'User ID': 'ID do Usuário',
    'User ID:': 'ID do Usuário:',
    'Ocpp ID Tag Relationship': 'Relacionamento de Tag OCPP',
    'Ocpp ID Tag Relationship:': 'Relacionamento de Tag OCPP:',
    'Notifications': 'Notificações',
    'Name': 'Nome',
    'Name:': 'Nome:',
    'First name': 'Nome',
    'First Name:': 'Nome:',
    'First name:': 'Nome:',
    'Last name': 'Sobrenome',
    'Last Name:': 'Sobrenome:',
    'Last name:': 'Sobrenome:',
    'Phone': 'Telefone',
    'Phone:': 'Telefone:',
    'E-Mail': 'E-mail',
    'E-Mail:': 'E-mail:',
    'E-mail:': 'E-mail:',
    'Charging Profiles': 'Perfis de Carga',
    'Charging Profile Overview': 'Visão Geral dos Perfis de Carga',
    'Reservations': 'Reservas',
    'Reservation Overview': 'Visão Geral de Reservas',
    'Reservation ID': 'ID da Reserva',
    'Connector ID': 'Conector',
    'Start Date/Time': 'Início',
    'Stop Date/Time': 'Fim',
    'Status': 'Status',
    'Transactions': 'Transações',
    'Transaction Overview': 'Visão Geral de Transações',
    'Transaction ID': 'ID da Transação',
    'Transaction ID:': 'ID da Transação:',
    'Transaction Type': 'Tipo de Transação',
    'Transaction Type:': 'Tipo de Transação:',
    'Period Type': 'Período',
    'Period Type:': 'Período:',
    'From': 'De',
    'From:': 'De:',
    'To': 'Até',
    'To:': 'Até:',
    'Start Value': 'Medidor Inicial',
    'Stop Value': 'Medidor Final',
    'Stop Reason': 'Motivo da Parada',
    'Get': 'Buscar',
    'Add New': 'Adicionar Novo',
    'Add': 'Adicionar',
    'Update': 'Atualizar',
    'Delete': 'Excluir',
    'Stop': 'Encerrar',
    'Back to Overview': 'Voltar para Visão Geral',
    'Return as CSV?': 'Exportar como CSV?',
    'Get as CSV?': 'Exportar como CSV?',
    'Get as CSV?:': 'Exportar como CSV?:',
    'Settings': 'Configurações',
    'OCPP Settings': 'Configurações OCPP',
    'Mail Notification Settings': 'Configurações de Notificação por E-mail',
    'Change': 'Salvar Alterações',
    'Send Test Mail': 'Enviar E-mail de Teste',
    'About': 'Sobre',
    'System Time:': 'Hora do Sistema:',
    'System Time Zone:': 'Fuso Horário do Sistema:',
    'Tasks': 'Tarefas OCPP',
    'Task Overview': 'Visão Geral de Tarefas',
    'Clear Finished Tasks': 'Limpar Tarefas Concluídas',
    'Security Events': 'Eventos de Segurança',
    'Status Events': 'Eventos de Status',
    'Installed Certificates': 'Certificados Instalados',
    'Signed Certificates': 'Certificados Assinados',
    'Connector Status': 'Status dos Conectores',
    'OCPP JSON Status': 'Status OCPP JSON',
    'Operations': 'Operações OCPP',
    'Available': 'Disponível',
    'Preparing': 'Preparando',
    'Charging': 'Carregando',
    'SuspendedEVSE': 'Suspenso (Estação)',
    'SuspendedEV': 'Suspenso (Veículo)',
    'Finishing': 'Finalizando',
    'Reserved': 'Reservado',
    'Unavailable': 'Indisponível',
    'Faulted': 'Com Falha',
    'All': 'Todos',
    'Active': 'Ativas',
    'Stopped': 'Encerradas',
    'Today': 'Hoje',
    'Yesterday': 'Ontem',
    'Earlier': 'Anteriores',
    'Last 10 days': 'Últimos 10 dias',
    'Last 30 days': 'Últimos 30 dias',
    'Last 90 days': 'Últimos 90 dias',
    'From/To': 'De/Até'
  };

  const PHRASE_REPLACEMENTS = [
    ['Error while trying to add a charge point:', 'Erro ao tentar cadastrar estação de recarga:'],
    ['Error while trying to update a charge point:', 'Erro ao tentar atualizar estação de recarga:'],
    ['Error while trying to add a user:', 'Erro ao tentar cadastrar usuário:'],
    ['Error while trying to update a user:', 'Erro ao tentar atualizar usuário:'],
    ['ChargeBox ID is required', 'O ID da Estação (ChargeBox ID) é obrigatório'],
    ['ChargeBox ID violates the configured pattern', 'O ID da Estação contém caracteres inválidos ou viola o padrão permitido'],
    ['Not a valid e-mail address', 'Informe um endereço de e-mail válido'],
    ['Yesterday at ', 'Ontem às '],
    ['Today at ', 'Hoje às ']
  ];

  // Structural elements safe to translate (excludes tbody data cells to protect literal user data)
  const SAFE_SELECTOR = 'h1, h2, h3, h4, th, label, section span, option, .error, .info, .warning, .tileWrapper a, table.userInput td:first-child, table.userInputFullPage td:first-child';

  function translateTextNode(node, allowPhraseReplace) {
    const raw = node.nodeValue;
    if (!raw) return;
    const trimmed = raw.trim();
    if (!trimmed) return;
    if (Object.prototype.hasOwnProperty.call(EXACT_DICT, trimmed)) {
      node.nodeValue = raw.replace(trimmed, EXACT_DICT[trimmed]);
      return;
    }
    if (allowPhraseReplace) {
      let updated = raw;
      for (const [en, pt] of PHRASE_REPLACEMENTS) {
        if (updated.includes(en)) {
          updated = updated.split(en).join(pt);
        }
      }
      if (updated !== raw) {
        node.nodeValue = updated;
      }
    }
  }

  function translateElementTree(el, allowPhraseReplace) {
    const walker = document.createTreeWalker(el, NodeFilter.SHOW_TEXT);
    const nodes = [];
    while (walker.nextNode()) {
      const parent = walker.currentNode.parentElement;
      if (parent && parent.tagName !== 'SCRIPT' && parent.tagName !== 'STYLE') {
        nodes.push(walker.currentNode);
      }
    }
    nodes.forEach((n) => translateTextNode(n, allowPhraseReplace));
  }

  function translateDom() {
    document.querySelectorAll(SAFE_SELECTOR).forEach((el) => {
      const isAlert = el.classList && (el.classList.contains('error') || el.classList.contains('info') || el.classList.contains('warning'));
      translateElementTree(el, isAlert);
    });

    // Translate relative dates ("Yesterday at ...", "Today at ...") in table cells without touching user names
    document.querySelectorAll('table.res tbody td').forEach((td) => {
      const walker = document.createTreeWalker(td, NodeFilter.SHOW_TEXT);
      while (walker.nextNode()) {
        const raw = walker.currentNode.nodeValue;
        if (raw && (raw.includes('Yesterday at ') || raw.includes('Today at '))) {
          walker.currentNode.nodeValue = raw
            .replace('Yesterday at ', 'Ontem às ')
            .replace('Today at ', 'Hoje às ');
        }
      }
    });

    // Translate button labels safely (preserve named submit controls that Spring MVC binds by param value)
    document.querySelectorAll('input[type="submit"]:not([name]), input[type="button"]:not([name]), button').forEach((el) => {
      if (el.tagName === 'INPUT' && el.value && EXACT_DICT[el.value.trim()]) {
        el.value = EXACT_DICT[el.value.trim()];
      } else if (el.tagName === 'BUTTON' && el.textContent && EXACT_DICT[el.textContent.trim()]) {
        el.textContent = EXACT_DICT[el.textContent.trim()];
      }
    });
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', translateDom);
  } else {
    translateDom();
  }
})();
