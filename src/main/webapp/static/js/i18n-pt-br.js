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
(function () {
  const DICT = {
    'Charge Points': 'Estações de Recarga',
    'Charge Point Overview': 'Visão Geral das Estações',
    'ChargeBox ID': 'ID da Estação',
    'ChargeBox ID:': 'ID da Estação:',
    'Description': 'Descrição',
    'Description:': 'Descrição:',
    'Note': 'Observação',
    'Note:': 'Observação:',
    'OCPP Protocol': 'Protocolo OCPP',
    'Last Heartbeat': 'Último Heartbeat',
    'Heartbeat Period': 'Período de Heartbeat',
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
    'Name': 'Nome',
    'First Name:': 'Nome:',
    'Last Name:': 'Sobrenome:',
    'Phone': 'Telefone',
    'Phone:': 'Telefone:',
    'E-Mail': 'E-mail',
    'E-Mail:': 'E-mail:',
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
    'Start Value': 'Medidor Inicial',
    'Stop Value': 'Medidor Final',
    'Stop Reason': 'Motivo da Parada',
    'Get': 'Buscar',
    'Add New': 'Adicionar Novo',
    'Add': 'Adicionar',
    'Update': 'Atualizar',
    'Delete': 'Excluir',
    'Back to Overview': 'Voltar para Visão Geral',
    'Return as CSV?': 'Exportar como CSV?',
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
    'Last 10 days': 'Últimos 10 dias',
    'Last 30 days': 'Últimos 30 dias',
    'Last 90 days': 'Últimos 90 dias',
    'From/To': 'De/Até'
  };

  function translateTextNode(node) {
    const raw = node.nodeValue;
    if (!raw) return;
    const trimmed = raw.trim();
    if (trimmed && Object.prototype.hasOwnProperty.call(DICT, trimmed)) {
      node.nodeValue = raw.replace(trimmed, DICT[trimmed]);
    }
  }

  function translateDom() {
    const walker = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT);
    const nodes = [];
    while (walker.nextNode()) {
      const parent = walker.currentNode.parentElement;
      if (parent && parent.tagName !== 'SCRIPT' && parent.tagName !== 'STYLE') {
        nodes.push(walker.currentNode);
      }
    }
    nodes.forEach(translateTextNode);

    document.querySelectorAll('input[type="submit"], input[type="button"], button').forEach((el) => {
      if (el.value && DICT[el.value.trim()]) {
        el.value = DICT[el.value.trim()];
      }
    });
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', translateDom);
  } else {
    translateDom();
  }
})();
