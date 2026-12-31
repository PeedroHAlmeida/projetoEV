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
/* Complete pt-BR UI translation for SteVe / Projeto EV admin views (loaded only when locale is pt-BR). */
(function () {
  const EXACT_DICT = {
    // --- General & Navigation ---
    'About SteVe': 'Sobre o Projeto EV (SteVe)',
    'About': 'Sobre',
    'Home': 'Início',
    'Settings': 'Configurações',
    'All': 'Todos',
    'ALL': 'Todos',
    'Active': 'Ativas',
    'ACTIVE': 'Ativas',
    'Stopped': 'Encerradas',
    'True': 'Sim',
    'False': 'Não',
    'true': 'Sim',
    'false': 'Não',
    'Yes': 'Sim',
    'No': 'Não',
    'Male': 'Masculino',
    'Female': 'Feminino',
    'Other': 'Outro',
    '-- Empty --': '-- Vazio --',
    'Select one:': 'Selecione:',
    'None': 'Nenhum',
    'Details': 'Detalhes',
    'Parameters': 'Parâmetros',
    'Filter:': 'Filtro:',
    'Filter Type:': 'Tipo de Filtro:',
    'Status': 'Status',
    'Status:': 'Status:',
    'Type': 'Tipo',
    'Value': 'Valor',
    'Value:': 'Valor:',
    'Key': 'Chave',
    'Unit': 'Unidade',
    'Phase': 'Fase',
    'Format': 'Formato',
    'Location': 'Local',
    'Location:': 'Local:',
    'Origin': 'Origem',
    'Response': 'Resposta',
    'Error': 'Erro',
    'Error:': 'Erro:',
    'Error Code': 'Código de Erro',
    'Reason:': 'Motivo:',
    'Info:': 'Informação:',
    'Misc.': 'Diversos',
    'Timestamp': 'Data/Hora',
    'Date/Time': 'Data/Hora',
    'Created at:': 'Criado em:',
    'Start Timestamp': 'Início',
    'Start timestamp': 'Início',
    'End Timestamp': 'Fim',
    'End timestamp': 'Fim',
    'Start Date/Time': 'Data/Hora de Início',
    'Start Date/Time:': 'Data/Hora de Início:',
    'Stop Date/Time': 'Data/Hora de Término',
    'Stop Date/Time:': 'Data/Hora de Término:',
    'Value Timestamp': 'Data/Hora da Leitura',
    'Oldest Timestamp:': 'Mais Antigo:',
    'Oldest timestamp:': 'Mais Antigo:',
    'Latest Timestamp:': 'Mais Recente:',
    'Latest timestamp:': 'Mais Recente:',
    'From:': 'De:',
    'From': 'De',
    'To:': 'Até:',
    'To': 'Até',
    'Today': 'Hoje',
    'Yesterday': 'Ontem',
    'Tomorrow': 'Amanhã',
    'Earlier': 'Anteriores',
    'Last 10 days': 'Últimos 10 dias',
    'Last 30 days': 'Últimos 30 dias',
    'Last 90 days': 'Últimos 90 dias',
    'From/To': 'De/Até',
    'Period Type:': 'Período:',
    'Period Type': 'Período',
    'Version:': 'Versão:',
    'Database Version:': 'Versão do Banco de Dados:',
    'Last Database Update:': 'Última Atualização do Banco:',
    'Log File:': 'Arquivo de Log:',
    'GitHub Page:': 'Página no GitHub:',
    'System Time:': 'Hora do Sistema:',
    'System Time Zone:': 'Fuso Horário do Sistema:',
    'Endpoint Info': 'Informações de Endpoints',
    'Enabled OCPP Protocols:': 'Protocolos OCPP Habilitados:',
    'SOAP endpoint for OCPP:': 'Endpoint SOAP para OCPP:',
    'WebSocket/JSON endpoint for OCPP:': 'Endpoint WebSocket/JSON para OCPP:',
    'Export Data': 'Exportar Dados',
    'Export Type:': 'Tipo de Exportação:',
    'Master Data': 'Dados Mestres (Cadastros)',
    'All Data': 'Todos os Dados',
    'Import Data': 'Importar Dados',
    'Select ZIP file:': 'Selecionar arquivo ZIP:',
    'Release Info': 'Notas da Versão',
    'Download': 'Baixar',
    'Go': 'Ir',
    'Related Data Pages': 'Páginas Relacionadas',
    'See Operations': 'Ver Operações OCPP',
    'Show on Google Maps': 'Ver no Google Maps',
    'Something went wrong.': 'Ocorreu um erro inesperado.',
    'Charge Box ID list should contain at least 1 element': 'Selecione pelo menos 1 estação de recarga.',
    'ChargeBox ID is required': 'O ID da Estação é obrigatório.',
    'ID Tag is required': 'A Tag RFID / OCPP é obrigatória.',
    'Will be set automatically': 'Será preenchido automaticamente',
    'Optional, omitted for now': 'Opcional (omitido por enquanto)',
    'No parameters required.': 'Nenhum parâmetro necessário.',

    // --- Charge Points ---
    'Charge Points': 'Estações de Recarga',
    'Charge Point Overview': 'Visão Geral das Estações',
    'Charge Point Details': 'Detalhes da Estação de Recarga',
    'Add Charge Point': 'Cadastrar Estação de Recarga',
    'Add Charge Point List': 'Cadastrar Lista de Estações',
    'Unknown Charge Points': 'Estações Desconhecidas',
    'Charge Points with OCPP': 'Estações com OCPP',
    'ChargeBox ID': 'ID da Estação',
    'ChargeBox ID:': 'ID da Estação:',
    'ChargeBox IDs:': 'IDs das Estações:',
    'ChargeBox PK:': 'ID Interno (PK):',
    'Description': 'Descrição',
    'Description:': 'Descrição:',
    'Note': 'Observação',
    'Note:': 'Observação:',
    'Additional Note:': 'Observação Adicional:',
    'OCPP Protocol': 'Protocolo OCPP',
    'Ocpp Protocol:': 'Protocolo OCPP:',
    'OCPP Version': 'Versão OCPP',
    'Ocpp Version:': 'Versão OCPP:',
    'Last Heartbeat': 'Último Heartbeat',
    'Last Heartbeat Timestamp:': 'Último Heartbeat:',
    'Heartbeat Period': 'Período de Heartbeat',
    'Heartbeat Period:': 'Período de Heartbeat:',
    'Registration status:': 'Status de Registro:',
    'Registration status': 'Status de Registro',
    'Security Profile:': 'Perfil de Segurança:',
    'Security Profile': 'Perfil de Segurança',
    'Basic Auth Password:': 'Senha Basic Auth:',
    'Basic Auth Password (plain text):': 'Senha Basic Auth (texto plano):',
    'Insert connector status after start/stop transaction:': 'Atualizar status do conector após início/fim de transação:',
    'Endpoint Address:': 'Endereço do Endpoint:',
    'Charge Point Vendor:': 'Fabricante:',
    'Charge Point Model:': 'Modelo:',
    'Charge Point Serial Number:': 'Nº de Série da Estação:',
    'Charge Box Serial Number:': 'Nº de Série do ChargeBox:',
    'Firmware Version:': 'Versão do Firmware:',
    'Firmware Update Timestamp:': 'Última Atualização de Firmware:',
    'Iccid:': 'ICCID:',
    'Imsi:': 'IMSI:',
    'Meter Type:': 'Tipo de Medidor:',
    'Meter Serial Number:': 'Nº de Série do Medidor:',
    'Diagnostics Status:': 'Status de Diagnóstico:',
    'Diagnostics Timestamp:': 'Data/Hora do Diagnóstico:',
    'Admin Address:': 'Endereço Administrativo:',
    'Device Model': 'Modelo de Dispositivo (EVSE)',
    'Topology': 'Topologia',
    'EVSE ID': 'ID EVSE',
    'External EVSE ID': 'ID EVSE Externo',
    'Connectors': 'Conectores',
    'Connector ID': 'Conector',
    'Connector ID:': 'Conector:',
    'Connector ID (integer):': 'Conector (número inteiro):',
    'Connector Status': 'Status dos Conectores',
    'Connector Status:': 'Status dos Conectores:',
    'Power Type': 'Tipo de Corrente',
    'Max Voltage': 'Tensão Máx.',
    'Max Amperage': 'Corrente Máx.',
    'Max Power (in W)': 'Potência Máx. (em W)',
    'Connection Status for JSON Charge Points': 'Status de Conexão das Estações JSON',
    'Connected Since': 'Conectada Desde',
    'Connection Duration': 'Duração da Conexão',
    'OCPP JSON Status': 'Status OCPP JSON',

    // --- Address ---
    'Address': 'Endereço',
    'Street:': 'Rua / Logradouro:',
    'House Number:': 'Número:',
    'Zip code:': 'CEP:',
    'City:': 'Cidade:',
    'Country:': 'País:',
    'Latitude:': 'Latitude:',
    'Longitude:': 'Longitude:',
    'Time Zone:': 'Fuso Horário:',

    // --- OCPP Tags ---
    'OCPP Tags': 'Tags OCPP / RFID',
    'OCPP Tag Overview': 'Visão Geral das Tags OCPP',
    'OCPP Tag Details': 'Detalhes da Tag OCPP',
    'Add OCPP Tag': 'Cadastrar Tag OCPP',
    'Add OCPP Tag List': 'Cadastrar Lista de Tags OCPP',
    'Unknown Tags': 'Tags Desconhecidas',
    'ID Tag': 'ID da Tag',
    'ID Tag:': 'ID da Tag:',
    'ID Tags:': 'IDs das Tags:',
    'OCPP ID Tag': 'Tag OCPP',
    'OCPP ID Tag:': 'Tag OCPP:',
    'OCPP ID Tags': 'Tags OCPP',
    'Ocpp ID Tag:': 'Tag OCPP:',
    'Ocpp ID Tags': 'Tags OCPP',
    'Parent ID Tag': 'Tag Pai (Parent ID)',
    'Parent ID Tag:': 'Tag Pai (Parent ID):',
    'Expiry Date/Time': 'Data/Hora de Expiração',
    'Expiry Date/Time:': 'Data/Hora de Expiração:',
    'In Transaction?': 'Em Transação?',
    'In Transaction?:': 'Em Transação?:',
    'Blocked?': 'Bloqueada?',
    'Blocked?:': 'Bloqueada?:',
    'Expired?:': 'Expirada?:',
    'Active Transaction Count:': 'Transações Ativas:',
    'Max. Active Transaction Count:': 'Máx. de Transações Ativas:',
    'User Relationship:': 'Vínculo com Usuário:',

    // --- Users ---
    'Users': 'Usuários / Motoristas',
    'User Overview': 'Visão Geral de Usuários',
    'User Details': 'Detalhes do Usuário',
    'Add User': 'Cadastrar Usuário',
    'User ID': 'ID do Usuário',
    'User ID:': 'ID do Usuário:',
    'Ocpp ID Tag Relationship:': 'Vínculo com Tag OCPP:',
    'Ocpp ID Tag Relationship': 'Vínculo com Tag OCPP',
    'OnlyUsersWithTags': 'Somente usuários com tags',
    'OnlyUsersWithoutTags': 'Somente usuários sem tags',
    'OnlyTagsWithUser': 'Somente tags com usuário',
    'OnlyTagsWithoutUser': 'Somente tags sem usuário',
    'FirmwareUpdate': 'Atualização de Firmware',
    'LogUpload': 'Envio de Log',
    'Absolute': 'Absoluto',
    'Recurring': 'Recorrente',
    'Relative': 'Relativo',
    'Daily': 'Diário',
    'Weekly': 'Semanal',
    '0: No HTTP basic authentication, no TLS': '0: Sem autenticação HTTP Basic, sem TLS',
    '1: HTTP basic authentication, no TLS': '1: Autenticação HTTP Basic, sem TLS',
    '2: HTTP basic authentication, TLS with server-side certificate': '2: Autenticação HTTP Basic, TLS com certificado do servidor',
    '3: TLS with client-side and server-side certificates (mutual TLS or mTLS)': '3: TLS com certificados de cliente e servidor (TLS mútuo / mTLS)',
    'Name': 'Nome',
    'Name:': 'Nome:',
    'First name:': 'Nome:',
    'First Name:': 'Nome:',
    'First name': 'Nome',
    'Last name:': 'Sobrenome:',
    'Last Name:': 'Sobrenome:',
    'Last name': 'Sobrenome',
    'Birthday:': 'Data de Nascimento:',
    'Sex:': 'Sexo:',
    'Phone': 'Telefone',
    'Phone:': 'Telefone:',
    'E-Mail': 'E-mail',
    'E-Mail:': 'E-mail:',
    'E-mail:': 'E-mail:',
    'Notifications': 'Notificações',
    'Notify when...': 'Notificar quando...',

    // --- Charging Profiles ---
    'Charging Profiles': 'Perfis de Carga',
    'Charging Profiles:': 'Perfis de Carga:',
    'Charging Profile Overview': 'Visão Geral dos Perfis de Carga',
    'Charging Profile Details': 'Detalhes do Perfil de Carga',
    'Add Charging Profile': 'Cadastrar Perfil de Carga',
    'Charging Profile Assignments': 'Atribuições de Perfis de Carga',
    'Charging Profile ID': 'ID do Perfil de Carga',
    'Charging Profile ID:': 'ID do Perfil de Carga:',
    'Charging Profile ID (integer):': 'ID do Perfil de Carga (inteiro):',
    'Charging Profile Description': 'Descrição do Perfil',
    'Charging Profile Description:': 'Descrição do Perfil:',
    'Charging Profile Purpose:': 'Finalidade do Perfil:',
    'Profile Purpose': 'Finalidade',
    'Profile Purpose:': 'Finalidade:',
    'Charging Profile Kind:': 'Tipo do Perfil:',
    'Profile Kind': 'Tipo',
    'Profile Kind:': 'Tipo:',
    'Recurrency Kind': 'Recorrência',
    'Recurrency Kind:': 'Recorrência:',
    'Stack Level': 'Nível de Pilha (Stack)',
    'Stack Level (integer):': 'Nível de Pilha (inteiro):',
    'Valid From': 'Válido De',
    'Valid From:': 'Válido De:',
    'Valid To': 'Válido Até',
    'Valid To:': 'Válido Até:',
    'Duration (in seconds):': 'Duração (em segundos):',
    'Start Schedule:': 'Início da Programação:',
    'Schedule Start:': 'Início da Programação:',
    'Charging Rate Unit:': 'Unidade da Taxa de Carga:',
    'Min Charging Rate:': 'Taxa Mínima de Carga:',
    'Min Charging Rate (decimal, multiple of 0.1):': 'Taxa Mínima de Carga (decimal, múltiplo de 0,1):',
    'Schedule Periods': 'Períodos Programados',
    'Start Period (in sec)': 'Início do Período (seg)',
    'Power Limit (in Charging Rate Unit selected above)': 'Limite de Potência (na unidade selecionada acima)',
    'Power Limit (in amperes)': 'Limite de Potência (em amperes)',
    'Number Phases': 'Número de Fases',
    'Stations using this profile:': 'Estações utilizando este perfil:',
    'Profile': 'Perfil',

    // --- Reservations & Transactions ---
    'Reservations': 'Reservas',
    'Reservations:': 'Reservas:',
    'Reservation Overview': 'Visão Geral de Reservas',
    'Reservation ID': 'ID da Reserva',
    'Reservation ID:': 'ID da Reserva:',
    'Reservation Status:': 'Status da Reserva:',
    'Status definitions:': 'Definições de status:',
    'Transactions': 'Transações',
    'Transactions:': 'Transações:',
    'Transaction Overview': 'Visão Geral de Transações',
    'Transaction Details': 'Detalhes da Transação',
    'Transaction ID': 'ID da Transação',
    'Transaction ID:': 'ID da Transação:',
    'Transaction ID (integer):': 'ID da Transação (inteiro):',
    'Transaction Type:': 'Tipo de Transação:',
    'Transaction Type': 'Tipo de Transação',
    'Start Value': 'Medidor Inicial',
    'Stop Value': 'Medidor Final',
    'Stop Reason': 'Motivo da Parada',
    'Stop Event Actor': 'Origem da Parada',
    'Get as CSV?:': 'Exportar como CSV?:',
    'Return as CSV?': 'Exportar como CSV?',
    'Intermediate Meter Values': 'Leituras Intermediárias do Medidor',
    'All meter values': 'Todas as leituras do medidor',
    'Energy values only': 'Somente leituras de energia',
    'Reading Context': 'Contexto da Leitura',
    'Measurand': 'Grandeza Medida',

    // --- Events & Certificates ---
    'Security Events': 'Eventos de Segurança',
    'Status Events': 'Eventos de Status',
    'Event Type': 'Tipo de Evento',
    'Event Type:': 'Tipo de Evento:',
    'Technical Info': 'Informação Técnica',
    'Job/Request ID': 'ID da Tarefa/Requisição',
    'Job/Request ID:': 'ID da Tarefa/Requisição:',
    'Request ID:': 'ID da Requisição:',
    'Firmware Update Job Details': 'Detalhes da Atualização de Firmware',
    'Log Upload Job Details': 'Detalhes do Envio de Logs',
    'Installed Certificates': 'Certificados Instalados',
    'Signed Certificates': 'Certificados Assinados',
    'Certificate Type': 'Tipo de Certificado',
    'Certificate Type:': 'Tipo de Certificado:',
    'Certificate (PEM encoded, X.509):': 'Certificado (PEM, X.509):',
    'Signing Certificate:': 'Certificado de Assinatura:',
    'Signing Certificate (PEM encoded, X.509):': 'Certificado de Assinatura (PEM, X.509):',
    'Hash Algorithm': 'Algoritmo de Hash',
    'Hash (String):': 'Hash (texto):',
    'Issuer Name': 'Emissor',
    'Issuer Name:': 'Emissor:',
    'Issuer Name Hash': 'Hash do Emissor',
    'Issuer Key Hash': 'Hash da Chave do Emissor',
    'Serial Number': 'Nº de Série',
    'Serial Number:': 'Nº de Série:',
    'Subject Name': 'Titular (Subject)',
    'Subject Name:': 'Titular (Subject):',
    'Org. Name': 'Organização',
    'Organization Name:': 'Nome da Organização:',
    'CPO Name:': 'Nome do CPO:',
    'Accepted?': 'Aceito?',
    'Accepted?:': 'Aceito?:',
    'Signature:': 'Assinatura:',
    'Signature (Base64 encoded):': 'Assinatura (Base64):',

    // --- Settings ---
    'OCPP Settings': 'Configurações OCPP',
    'Heartbeat Interval:': 'Intervalo de Heartbeat:',
    'Expiration:': 'Expiração do Cache Local:',
    'Mail Notification Setting': 'Configurações de Notificação por E-mail',
    'Mail Notification Settings': 'Configurações de Notificação por E-mail',
    'Enable Notifications?:': 'Habilitar Notificações?:',
    'Protocol:': 'Protocolo:',
    'Host:': 'Servidor (Host):',
    'Port:': 'Porta:',
    'User name:': 'Usuário:',
    'Password:': 'Senha:',
    'Recipients:': 'Destinatários:',

    // --- Tasks & OCPP Operations ---
    'Tasks': 'Tarefas OCPP',
    'Request Tasks': 'Tarefas de Requisição OCPP',
    'Task Overview': 'Visão Geral de Tarefas',
    'Task Details': 'Detalhes da Tarefa',
    'Task Result': 'Resultado da Tarefa',
    'Task ID': 'ID da Tarefa',
    'Operation name': 'Nome da Operação',
    'Responses / Requests': 'Respostas / Requisições',
    'Responded At': 'Respondido Em',
    '# of Attempts': 'Nº de Tentativas',
    '# of charge point requests': 'Nº de requisições a estações',
    '# of responses': 'Nº de respostas',
    '# of errors': 'Nº de erros',
    'Last Attempt': 'Última Tentativa',
    'Operations': 'Operações OCPP',
    'Change Availability': 'Alterar Disponibilidade',
    'Availability Type:': 'Tipo de Disponibilidade:',
    'Change Configuration': 'Alterar Configuração',
    'Configuration Key:': 'Chave de Configuração:',
    'Custom Configuration Key:': 'Chave Personalizada:',
    'Custom Configuration Keys:': 'Chaves Personalizadas:',
    'Key Type:': 'Tipo da Chave:',
    'Clear Cache': 'Limpar Cache Local',
    'Get Diagnostics': 'Obter Diagnósticos',
    'Remote Start Transaction': 'Iniciar Recarga Remota',
    'Remote Stop Transaction': 'Parar Recarga Remota',
    'ID of the Active Transaction:': 'ID da Transação Ativa:',
    'Reset': 'Reiniciar Estação (Reset)',
    'Reset Type:': 'Tipo de Reinício:',
    'Unlock Connector': 'Destravar Conector',
    'Update Firmware': 'Atualizar Firmware',
    'Signed Update Firmware': 'Atualizar Firmware Assinado',
    'Retrieve Date/Time:': 'Data/Hora de Coleta:',
    'Install Date/Time:': 'Data/Hora de Instalação:',
    'Retries (integer):': 'Tentativas (inteiro):',
    'Retry Interval (integer):': 'Intervalo entre Tentativas (seg):',
    'Location (directory URI):': 'Destino (URI do diretório):',
    'Remote Location:': 'Local Remoto (URI):',
    'Reserve Now': 'Reservar Agora',
    'Cancel Reservation': 'Cancelar Reserva',
    'ID of the Existing Reservation:': 'ID da Reserva Existente:',
    'Data Transfer': 'Transferência de Dados',
    'Vendor ID (String):': 'ID do Fabricante (Vendor ID):',
    'Message ID (String):': 'ID da Mensagem:',
    'Data (Text):': 'Dados (Texto):',
    'Get Configuration': 'Consultar Configuração',
    'GetConfigurationResponse from': 'Resposta de Configuração de',
    'Read only?': 'Somente leitura?',
    'Unknown keys:': 'Chaves desconhecidas:',
    'Get Local List Version': 'Consultar Versão da Lista Local',
    'Send Local List': 'Enviar Lista Local',
    'List Version (integer):': 'Versão da Lista (inteiro):',
    'Update Type:': 'Tipo de Atualização:',
    'Send empty list?:': 'Enviar lista vazia?:',
    'Add/Update List:': 'Lista de Inclusão/Atualização:',
    'Delete List:': 'Lista de Exclusão:',
    'Trigger Message': 'Disparar Mensagem (Trigger)',
    'Trigger Message:': 'Mensagem a Disparar:',
    'Extended Trigger Message': 'Disparo Estendido de Mensagem',
    'Get Composite Schedule': 'Consultar Programação Composta',
    'Clear Charging Profile': 'Limpar Perfil de Carga',
    'Set Charging Profile': 'Aplicar Perfil de Carga',
    'Get Log': 'Obter Log da Estação',
    'Log Type:': 'Tipo de Log:',
    'Get Installed Certificate Ids': 'Consultar Certificados Instalados',
    'Install Certificate': 'Instalar Certificado',
    'Delete Certificate': 'Excluir Certificado',
    'ID of the Installed Certificate:': 'ID do Certificado Instalado:',

    // --- OCPP Connector Statuses & Enum Labels ---
    'Available': 'Disponível',
    'Available :': 'Disponível :',
    'Preparing': 'Preparando',
    'Preparing :': 'Preparando :',
    'Charging': 'Carregando',
    'Charging :': 'Carregando :',
    'Occupied': 'Ocupado',
    'Occupied :': 'Ocupado :',
    'SuspendedEVSE': 'Suspenso (Estação)',
    'SuspendedEVSE :': 'Suspenso (Estação) :',
    'SuspendedEV': 'Suspenso (Veículo)',
    'SuspendedEV :': 'Suspenso (Veículo) :',
    'Finishing': 'Finalizando',
    'Finishing :': 'Finalizando :',
    'Reserved': 'Reservado',
    'Reserved :': 'Reservado :',
    'Unavailable': 'Indisponível',
    'Unavailable :': 'Indisponível :',
    'Faulted': 'Com Falha',
    'Faulted :': 'Com Falha :',
    'NoError': 'Sem Erro',
    'Accepted': 'Aceito',
    'Pending': 'Pendente',
    'Rejected': 'Rejeitado',
    'station': 'Estação',
    'manual': 'Manual',
    'Soft': 'Suave (Soft)',
    'Hard': 'Forçado (Hard)',
    'Operative': 'Operacional',
    'Inoperative': 'Inoperante',
    'View \u25BC': 'Ver \u25BC',
    'Hide \u25B2': 'Ocultar \u25B2',

    // --- Buttons / Submits ---
    'Get': 'Buscar',
    'Add': 'Adicionar',
    'Add New': 'Adicionar Novo',
    'Add All': 'Adicionar Todos',
    'Add Period': 'Adicionar Período',
    'Apply': 'Aplicar',
    'Update': 'Atualizar',
    'Delete': 'Excluir',
    'Delete Finished': 'Limpar Concluídas',
    'Delete Unfinished': 'Limpar Em Andamento',
    'Back to Overview': 'Voltar para Visão Geral',
    'Change': 'Salvar Alterações',
    'Send Test Mail': 'Enviar E-mail de Teste',
    'Export ZIP': 'Exportar ZIP',
    'Import ZIP': 'Importar ZIP',
    'Download CSV': 'Baixar CSV',
    'Disconnect': 'Desconectar',
    'Forget': 'Remover',
    'Perform': 'Executar',
    'Select All': 'Selecionar Todos',
    'Select None': 'Limpar Seleção',
    'Stop': 'Encerrar',
    'Clear Finished Tasks': 'Limpar Tarefas Concluídas',

    // --- Notification Features ---
    'a charging station sends a boot notification (Note: This activates notifications about failed connection attempts for unregistered JSON stations, as well)':
      'uma estação envia BootNotification (também notifica tentativas de estações JSON não cadastradas)',
    'a connector gets faulted': 'um conector entra em falha (Faulted)',
    'a JSON charging station connects': 'uma estação JSON se conecta',
    'a JSON charging station disconnects': 'uma estação JSON se desconecta',
    'a charging station starts a transaction': 'uma estação inicia uma transação',
    'a EV suspended charging': 'o veículo suspende o carregamento',
    'a charging station ends a transaction': 'uma estação encerra uma transação',

    // --- Full Tooltips, Info Boxes & Inline Fragments ---
    'Click on Task IDs for detailed task information.': 'Clique nos IDs das tarefas para ver informações detalhadas.',
    'This page automatically reloads every 5 seconds until the task is finished.': 'Esta página recarrega automaticamente a cada 5 segundos até a conclusão da tarefa.',
    'Read-only fields are updated by the charge point.': 'Campos somente leitura são atualizados automaticamente pela estação de recarga.',
    'Specify the recipients of the notifications by entering one e-mail address per line': 'Informe os destinatários das notificações digitando um endereço de e-mail por linha.',
    'A list of charge points that attempted to connect and send a boot notification but were not present in database.':
      'Lista de estações que tentaram conectar e enviar BootNotification, mas não estavam cadastradas no banco de dados.',
    'A list of RFID tags that were used in authorization attempts but were not present in database.':
      'Lista de tags RFID usadas em tentativas de autorização que não estavam cadastradas no banco de dados.',
    'Insert multiple charge points at once by entering one ID per line. This operation will leave other fields empty, which can be set later.':
      'Cadastre várias estações de uma vez informando um ID por linha. Os demais campos ficarão vazios e poderão ser preenchidos depois.',
    'Insert multiple OCPP Tags at once by entering one ID Tag per line. This operation will leave other fields empty, which can be set later.':
      'Cadastre várias tags OCPP de uma vez informando um ID Tag por linha. Os demais campos ficarão vazios e poderão ser preenchidos depois.',
    'Deleting a charge point causes losing all related information including transactions, reservations, connector status and connector meter values.':
      'Excluir uma estação de recarga apaga todas as informações vinculadas, incluindo transações, reservas, status e medições dos conectores.',
    'Deleting an OCPP tag causes losing all related information including transactions and reservations.':
      'Excluir uma tag OCPP apaga todas as informações vinculadas, incluindo transações e reservas.',
    'After a transaction start/stop message, a charging station might send a connector status notification, but it is not required. If this is enabled, SteVe will update the connector status no matter what.':
      'Após iniciar ou encerrar uma transação, a estação pode não enviar StatusNotification. Com esta opção ativa, o sistema atualiza o status do conector automaticamente.',
    'This field is set when adding a charge point, and cannot be changed later':
      'Este campo é definido no cadastro da estação e não pode ser alterado depois.',
    'This field is set when adding an OCPP Tag, and cannot be changed later':
      'Este campo é definido no cadastro da tag OCPP e não pode ser alterado depois.',
    'Last status information and corresponding date/time of connectors received from charging stations. The OCPP term \'connector\' refers to the charging socket of a station.':
      'Último status e data/hora de cada conector recebidos das estações. No OCPP, "conector" refere-se à tomada de recarga da estação.',
    'There can be multiple entries for a charge point. This indicates that charge point has opened more than one actual connection.':
      'Pode haver múltiplas entradas para uma mesma estação, indicando que ela abriu mais de uma conexão simultânea.',
    'This JSON charge point is currently disconnected. The status information of its connectors might be not up-to-date.':
      'Esta estação JSON está desconectada no momento. O status de seus conectores pode estar desatualizado.',
    'If stop date/time and stop value are empty, this means that a transaction is still active (i.e. it has started but not stopped yet or the charging station did not inform SteVe about the stopped transaction yet).':
      'Se a data/hora e o medidor final estiverem vazios, a transação ainda está ativa (ou a estação ainda não informou o encerramento).',
    'Status definitions: WAITING (Waiting for charge point to respond to a reservation request), ACCEPTED (Charge point accepted - The only status for active, usable reservations), USED (Reservation used by the user for a transaction), CANCELLED (Reservation cancelled by the user)':
      'Definições de status: WAITING (Aguardando resposta da estação à solicitação de reserva), ACCEPTED (Aceita pela estação — único status de reserva ativa e utilizável), USED (Reserva utilizada em uma recarga), CANCELLED (Reserva cancelada pelo usuário)',
    'WAITING (Waiting for charge point to respond to a reservation request),': 'WAITING (Aguardando resposta da estação à solicitação de reserva),',
    'ACCEPTED (Charge point accepted - The only status for active, usable reservations),': 'ACCEPTED (Aceita pela estação — único status de reserva ativa e utilizável),',
    'USED (Reservation used by the user for a transaction),': 'USED (Reserva utilizada pelo motorista em uma recarga),',
    'CANCELLED (Reservation cancelled by the user)': 'CANCELLED (Reserva cancelada pelo usuário)',
    'Once this operation is triggered at a station, it will send status notifications about the progress and result.':
      'Assim que esta operação for disparada na estação, ela enviará notificações de status sobre o progresso e o resultado.',
    'The certificates sent by the station will be stored in database.':
      'Os certificados enviados pela estação serão armazenados no banco de dados.',
    'This page allows you to delete a certificate from a station as well.':
      'Esta página também permite excluir um certificado de uma estação.',
    'As a result, the charge point will remove all idTags from its list.':
      'Como resultado, a estação removerá todas as tags da sua lista local.',
    'Master Data contains only the core business-related information. Temporal data such as transactions, reservations, connector status values are omitted by design. It will export the following tables:':
      'Dados Mestres incluem apenas os cadastros principais. Dados temporais (transações, reservas e status de conectores) são omitidos por padrão. Tabelas exportadas:',
    'The time interval in': 'Intervalo de tempo em',
    'minutes': 'minutos',
    'for how often a charge point': 'para a frequência com que a estação',
    'should request the current time from SteVe.': 'deve solicitar a hora atual ao sistema (heartbeat).',
    'for how often a charge point should request the current time from SteVe.': 'com que cada estação deve enviar heartbeat ao sistema.',
    'The value 0 requests clients to use reasonable default values.': 'O valor 0 instrui as estações a usarem seu intervalo padrão.',
    'The amount of time in': 'Tempo em',
    'hours': 'horas',
    'for how long a charge point should cache': 'durante o qual a estação mantém em cache',
    'the authorization info of an idTag in its local white list, if an expiry date is not explicitly set.':
      'a autorização de uma tag OCPP em sua lista local quando não há data de expiração definida.',
    'for how long a charge point should cache the authorization info of an idTag in its local white list, if an expiry date is not explicitly set.':
      'durante o qual a estação mantém em cache a autorização de uma tag OCPP sem data de expiração explícita.',
    'The value 0 disables this functionality (i.e. no expiry date will be set).': 'O valor 0 desativa a expiração automática no cache local.',
    'The import function only supports what we exported. Therefore, the file and data structure must follow a predetermined format. Arbitrary formats are not allowed. The import process will':
      'A importação aceita apenas arquivos exportados por este sistema, seguindo exatamente o formato gerado. O processo irá',
    'delete all existing data': 'excluir todos os dados existentes',
    'in a table before importing data in order to prevent data conflict issues. Therefore, we advise to use this function only with empty databases. Moreover, database version reconciliation is not supported (i.e. you cannot import data from an earlier schema version).':
      'de cada tabela antes de importar para evitar conflitos. Recomenda-se usar apenas em bancos vazios e da mesma versão de schema.',
    'If none selected, the charge point returns a list of': 'Se nenhuma chave for selecionada, a estação retornará',
    'all': 'todas as',
    'configuration settings.': 'configurações disponíveis.',
    'If selected and the update type is': 'Se marcado e o tipo de atualização for',
    ', an empty list will be sent.': ', uma lista vazia será enviada.',
    'Set to': 'Defina como',
    'to block this tag. Set to a': 'para bloquear esta tag. Defina um valor',
    'negative': 'negativo',
    'value to disable concurrent transaction checks (i.e. every transaction':
      'para desativar o limite de transações simultâneas (ou seja, toda transação',
    'will be allowed). Set to a': 'será permitida). Defina um valor',
    'value to disable concurrent transaction checks (i.e. every transaction will be allowed). Set to a':
      'para desativar o limite de transações simultâneas. Defina um valor',
    'positive': 'positivo',
    'value to control the number of active transactions that is allowed.':
      'para limitar a quantidade de transações simultâneas permitidas.',
    'To delete a certificate, we first need to know about it. Therefore, the station must':
      'Para excluir um certificado, primeiro precisamos conhecê-lo. Portanto, a estação deve',
    'send its certificates': 'enviar seus certificados',
    'to us so we can store them in our database.': 'para armazená-los no banco de dados.',
    'You can view the stored certificates': 'Você pode visualizar os certificados armazenados',
    'You can view them': 'Você pode visualizá-los',
    'here': 'aqui',
    'Logs are not available here, because they are being directed to console/stdout instead':
      'Os logs não estão em arquivo porque estão configurados para o console/stdout.',

    // --- Placeholders & Title Tooltips ---
    '0 = charge point as a whole': '0 = estação inteira',
    '0 = charge point as a whole. Leave empty to not set.': '0 = estação inteira. Deixe vazio para não definir.',
    'if empty, 0 = charge point as a whole': 'se vazio, 0 = estação inteira',
    'if empty, 1 will be assumed': 'se vazio, será assumido 1',
    'if empty, 3 will be assumed': 'se vazio, será assumido 3',
    'if empty, charge point as a whole': 'se vazio, estação inteira',
    'only necessary for TxProfile': 'necessário apenas para TxProfile',
    'optional': 'opcional',
    'optional comma separated list': 'lista opcional separada por vírgulas',
    'Enter password': 'Digite a senha',
    'Enter new password': 'Digite a nova senha',
    'Close this connection/session': 'Encerrar esta conexão/sessão',
    'Manually set this transaction from \'active\' to \'stopped\'. The actual transaction is not affected by this!':
      'Altera manualmente o status desta transação de ativa para encerrada no banco (não envia comando à estação).',
    'This certificate cannot be deleted, because the station is not connected at the moment.':
      'Este certificado não pode ser excluído porque a estação não está conectada no momento.'
  };

  const PHRASE_REPLACEMENTS = [
    ['Error while trying to add a charge point:', 'Erro ao cadastrar estação de recarga:'],
    ['Error while trying to update a charge point:', 'Erro ao atualizar estação de recarga:'],
    ['Error while trying to add charge point list:', 'Erro ao cadastrar lista de estações:'],
    ['Error while trying to add a user:', 'Erro ao cadastrar usuário:'],
    ['Error while trying to update a user:', 'Erro ao atualizar usuário:'],
    ['Error while trying to add an OCPP Tag:', 'Erro ao cadastrar tag OCPP:'],
    ['Error while trying to update an OCPP tag:', 'Erro ao atualizar tag OCPP:'],
    ['Error while trying to add OCPP Tag list:', 'Erro ao cadastrar lista de tags OCPP:'],
    ['Error while trying to add a charging profile:', 'Erro ao cadastrar perfil de carga:'],
    ['Error while trying to update a charging profile:', 'Erro ao atualizar perfil de carga:'],
    ['ChargeBox ID is required', 'O ID da Estação (ChargeBox ID) é obrigatório'],
    ['ChargeBox ID violates the configured pattern', 'O ID da Estação contém caracteres inválidos ou viola o padrão permitido'],
    ['ID Tag must not be null or empty', 'O ID da Tag é obrigatório'],
    ['ID Tag can only contain upper or lower case letters, numbers and dot, colon, dash, underscore or hash symbols',
      'O ID da Tag aceita apenas letras, números e os símbolos . : - _ #'],
    ['Not a valid e-mail address', 'Informe um endereço de e-mail válido'],
    ['Please select at least 1 charge point', 'Selecione pelo menos 1 estação de recarga'],
    ['Please select exactly 1 charge point', 'Selecione exatamente 1 estação de recarga'],
    ['Reset Type is required', 'O tipo de reinício é obrigatório'],
    ['Connector ID is required', 'O número do conector é obrigatório'],
    ['Transaction ID is required', 'O ID da transação é obrigatório'],
    ['Location is required', 'O endereço/URI de destino é obrigatório'],
    ['Location cannot contain any whitespace', 'O endereço/URI não pode conter espaços'],
    ['Expiry Date/Time is required', 'A data/hora de expiração é obrigatória'],
    ['Expiry Date/Time must be in future', 'A data/hora de expiração deve estar no futuro'],
    ['Retrieve Date/Time is required', 'A data/hora de coleta é obrigatória'],
    ['Retrieve Date/Time must be in future', 'A data/hora de coleta deve estar no futuro'],
    ['Install Date/Time must be in future', 'A data/hora de instalação deve estar no futuro'],
    ['Start Date/Time must be in the past', 'A data/hora inicial deve estar no passado'],
    ['Stop Date/Time must be in the past', 'A data/hora final deve estar no passado'],
    ['Stop Date/Time must be after Start Date/Time', 'A data/hora final deve ser posterior à data/hora inicial'],
    ['Filter Type is required', 'O tipo de filtro é obrigatório'],
    ['Vendor ID is required', 'O Vendor ID é obrigatório'],
    ['Trigger Message is required', 'A mensagem de disparo é obrigatória'],
    ['Requested Message required', 'A mensagem solicitada é obrigatória'],
    ['Log type is required', 'O tipo de log é obrigatório'],
    ['Certificate type is required', 'O tipo de certificado é obrigatório'],
    ['Certificate is required', 'O certificado é obrigatório'],
    ['Firmware signature is required', 'A assinatura do firmware é obrigatória'],
    ['Signing certificate is required', 'O certificado de assinatura é obrigatório'],
    ['List version is required', 'A versão da lista é obrigatória'],
    ['Update Type is required', 'O tipo de atualização é obrigatório'],
    ['Master Data contains only the core business-related information. Temporal data such as transactions, reservations, connector status values are omitted by design. It will export the following tables:',
      'Dados Mestres incluem apenas os cadastros principais. Dados temporais (transações, reservas e status de conectores) são omitidos por padrão. Tabelas exportadas:'],
    ['The values \'From\' and \'To\' must be both set', 'Os campos "De" e "Até" devem ser preenchidos juntos'],
    ['A new version (', 'Uma nova versão ('],
    [') is available!', ') está disponível!'],
    ['GetConfigurationResponse from ', 'Resposta de Configuração de '],
    ['Charge Points with OCPP ', 'Estações com OCPP '],
    ['Yesterday at ', 'Ontem às '],
    ['Today at ', 'Hoje às '],
    ['Tomorrow at ', 'Amanhã às ']
  ];

  // Safe enum values that may appear as exact cell content in status/event/transaction tables
  const SAFE_CELL_ENUMS = {
    'Available': 'Disponível',
    'Preparing': 'Preparando',
    'Charging': 'Carregando',
    'Occupied': 'Ocupado',
    'SuspendedEVSE': 'Suspenso (Estação)',
    'SuspendedEV': 'Suspenso (Veículo)',
    'Finishing': 'Finalizando',
    'Reserved': 'Reservado',
    'Unavailable': 'Indisponível',
    'Faulted': 'Com Falha',
    'NoError': 'Sem Erro',
    'true': 'Sim',
    'false': 'Não',
    'station': 'Estação',
    'manual': 'Manual',
    'WAITING': 'Aguardando',
    'ACCEPTED': 'Aceita',
    'USED': 'Utilizada',
    'CANCELLED': 'Cancelada',
    'EXPIRED': 'Expirada',
    'INTERNAL': 'Interno',
    'EXTERNAL': 'Externo',
    'Details': 'Detalhes',
    'FirmwareUpdate': 'Atualização de Firmware',
    'LogUpload': 'Envio de Log',
    'OcppStationBooted': 'Inicialização de estação (Boot)',
    'OcppStationStatusFailure': 'Falha em conector',
    'OcppStationWebSocketConnected': 'Estação JSON conectada',
    'OcppStationWebSocketDisconnected': 'Estação JSON desconectada',
    'OcppTransactionStarted': 'Início de transação',
    'OcppStationStatusSuspendedEV': 'Recarga suspensa pelo veículo',
    'OcppTransactionEnded': 'Término de transação',
    'Logs are not available here, because they are being directed to console/stdout instead':
      'Os logs estão sendo enviados para o console/stdout'
  };

  // Uppercase OCPP enum labels translated strictly inside <option> dropdowns (form values remain untouched)
  const OPTION_ENUM_DICT = {
    'WAITING': 'Aguardando (WAITING)',
    'ACCEPTED': 'Aceita (ACCEPTED)',
    'USED': 'Utilizada (USED)',
    'CANCELLED': 'Cancelada (CANCELLED)',
    'HARD': 'Forçado (HARD)',
    'SOFT': 'Suave (SOFT)',
    'INOPERATIVE': 'Inoperante (INOPERATIVE)',
    'OPERATIVE': 'Operacional (OPERATIVE)',
    'ABSOLUTE': 'Absoluto (ABSOLUTE)',
    'RECURRING': 'Recorrente (RECURRING)',
    'RELATIVE': 'Relativo (RELATIVE)',
    'DAILY': 'Diário (DAILY)',
    'WEEKLY': 'Semanal (WEEKLY)',
    'DIFFERENTIAL': 'Diferencial (DIFFERENTIAL)',
    'FULL': 'Completa (FULL)',
    'CHARGE_POINT_MAX_PROFILE': 'Limite Máx. da Estação (ChargePointMaxProfile)',
    'TX_DEFAULT_PROFILE': 'Padrão de Transação (TxDefaultProfile)',
    'TX_PROFILE': 'Perfil da Transação (TxProfile)',
    'ChargePointMaxProfile': 'Limite Máx. da Estação (ChargePointMaxProfile)',
    'TxDefaultProfile': 'Padrão de Transação (TxDefaultProfile)',
    'TxProfile': 'Perfil da Transação (TxProfile)'
  };

  const STRUCTURAL_SELECTOR = [
    'h1', 'h2', 'h3', 'h4', 'th', 'label', 'section span', 'a.tooltip span',
    'option', '.error', '.info', '.warning', '.tileWrapper a', '.ev-legend-name',
    '.left-menu a', '.left-menu li',
    'table.userInput td:first-child', 'table.userInputFullPage td:first-child',
    'table.cpd td:first-child', 'table.userInput i', 'table.userInputFullPage i',
    'table.userInput b', 'table.userInputFullPage b',
    'table.userInput label', 'table.userInputFullPage label',
    'table.userInput span', 'table.userInputFullPage span',
    '.content > p', '.content > div > p', '.content > i', '.content > b'
  ].join(', ');

  function normalizeWs(s) {
    return s.replace(/\s+/g, ' ').trim();
  }

  function translateRelativeDatesAndDurations(raw) {
    let out = raw;
    if (out.includes('Yesterday at ')) out = out.replace(/Yesterday at /g, 'Ontem às ');
    if (out.includes('Today at ')) out = out.replace(/Today at /g, 'Hoje às ');
    if (out.includes('Tomorrow at ')) out = out.replace(/Tomorrow at /g, 'Amanhã às ');
    // YYYY-MM-DD at HH:mm -> YYYY-MM-DD às HH:mm
    out = out.replace(/(\d{4}-\d{2}-\d{2}) at (\d{2}:\d{2})/g, '$1 às $2');
    // Connection duration units ("2 days 3 hours 1 minute 5 seconds")
    if (/\b\d+\s+(?:day|hour|minute|second)s?\b/.test(out)) {
      out = out
        .replace(/\bdays\b/g, 'dias').replace(/\bday\b/g, 'dia')
        .replace(/\bhours\b/g, 'horas').replace(/\bhour\b/g, 'hora')
        .replace(/\bminutes\b/g, 'minutos').replace(/\bminute\b/g, 'minuto')
        .replace(/\bseconds\b/g, 'segundos').replace(/\bsecond\b/g, 'segundo');
    }
    return out;
  }

  function translateTextNode(node, allowPhrases) {
    const raw = node.nodeValue;
    if (!raw) return;
    const norm = normalizeWs(raw);
    if (!norm) return;

    if (Object.prototype.hasOwnProperty.call(EXACT_DICT, norm)) {
      const leading = raw.match(/^\s*/)[0];
      const trailing = raw.match(/\s*$/)[0];
      node.nodeValue = leading + EXACT_DICT[norm] + trailing;
      return;
    }

    let updated = translateRelativeDatesAndDurations(raw);
    if (allowPhrases) {
      let candidate = /[\r\n]/.test(updated) ? normalizeWs(updated) : updated;
      let matched = false;
      for (const [en, pt] of PHRASE_REPLACEMENTS) {
        if (candidate.includes(en)) {
          candidate = candidate.split(en).join(pt);
          matched = true;
        }
      }
      if (matched) {
        const leading = raw.match(/^\s*/)[0];
        const trailing = raw.match(/\s*$/)[0];
        updated = (leading ? ' ' : '') + candidate + (trailing ? ' ' : '');
      }
      const updatedNorm = normalizeWs(updated);
      if (Object.prototype.hasOwnProperty.call(EXACT_DICT, updatedNorm)) {
        updated = EXACT_DICT[updatedNorm];
      }
    }
    if (updated !== raw) {
      node.nodeValue = updated;
    }
  }

  function translateElementTree(el, allowPhrases) {
    const walker = document.createTreeWalker(el, NodeFilter.SHOW_TEXT);
    const nodes = [];
    while (walker.nextNode()) {
      const parent = walker.currentNode.parentElement;
      if (parent && parent.tagName !== 'SCRIPT' && parent.tagName !== 'STYLE' && parent.tagName !== 'PRE') {
        nodes.push(walker.currentNode);
      }
    }
    nodes.forEach((n) => translateTextNode(n, allowPhrases));
  }

  function translateRoot(root) {
    if (!root || !root.querySelectorAll) return;

    root.querySelectorAll(STRUCTURAL_SELECTOR).forEach((el) => {
      translateElementTree(el, true);
    });

    // Clarify uppercase OCPP enum dropdown labels without altering submitted option values
    root.querySelectorAll('option').forEach((opt) => {
      const norm = normalizeWs(opt.textContent || '');
      if (Object.prototype.hasOwnProperty.call(OPTION_ENUM_DICT, norm)) {
        opt.textContent = OPTION_ENUM_DICT[norm];
      }
    });

    // Translate links/buttons inside .content without altering user data cells
    root.querySelectorAll('.content a:not(table.res tbody td a)').forEach((a) => {
      translateElementTree(a, true);
    });

    // Safe translation in table data cells: ONLY relative dates, durations, exact OCPP enums/booleans, and nested tooltips
    root.querySelectorAll('table.res tbody td, table.userInputFullPage td:nth-child(2)').forEach((td) => {
      const walker = document.createTreeWalker(td, NodeFilter.SHOW_TEXT);
      while (walker.nextNode()) {
        const node = walker.currentNode;
        const parent = node.parentElement;
        if (parent && parent.closest('a.tooltip span')) {
          translateTextNode(node, true);
          continue;
        }
        const raw = node.nodeValue;
        if (!raw) continue;
        const trimmed = normalizeWs(raw);
        if (Object.prototype.hasOwnProperty.call(SAFE_CELL_ENUMS, trimmed)) {
          node.nodeValue = raw.replace(trimmed, SAFE_CELL_ENUMS[trimmed]);
        } else {
          const dtFixed = translateRelativeDatesAndDurations(raw);
          if (dtFixed !== raw) {
            node.nodeValue = dtFixed;
          }
        }
      }
    });

    // Translate buttons, submits, placeholders, and title tooltips
    root.querySelectorAll('input[type="submit"], input[type="button"], button').forEach((el) => {
      if (el.tagName === 'INPUT' && el.value) {
        const v = normalizeWs(el.value);
        if (Object.prototype.hasOwnProperty.call(EXACT_DICT, v)) {
          el.value = EXACT_DICT[v];
        }
      } else if (el.tagName === 'BUTTON' && el.textContent) {
        const v = normalizeWs(el.textContent);
        if (Object.prototype.hasOwnProperty.call(EXACT_DICT, v)) {
          el.textContent = EXACT_DICT[v];
        }
      }
    });

    root.querySelectorAll('[placeholder]').forEach((el) => {
      const ph = normalizeWs(el.getAttribute('placeholder') || '');
      if (Object.prototype.hasOwnProperty.call(EXACT_DICT, ph)) {
        el.setAttribute('placeholder', EXACT_DICT[ph]);
      }
    });

    root.querySelectorAll('[title]').forEach((el) => {
      const ti = normalizeWs(el.getAttribute('title') || '');
      if (Object.prototype.hasOwnProperty.call(EXACT_DICT, ti)) {
        el.setAttribute('title', EXACT_DICT[ti]);
      }
    });

    // Translate inline delete certificate confirm() dialogs
    root.querySelectorAll('[onclick*="Are you sure you want to delete this certificate"]').forEach((el) => {
      const attr = el.getAttribute('onclick');
      if (attr) {
        el.setAttribute(
          'onclick',
          attr.replace(
            'Are you sure you want to delete this certificate? It will delete the certificate at the station and then in database.',
            'Tem certeza que deseja excluir este certificado? Ele será removido da estação e do banco de dados.'
          )
        );
      }
    });

    // Localize country names in ISO alpha-2 country selectors using Intl.DisplayNames
    if (typeof Intl !== 'undefined' && typeof Intl.DisplayNames === 'function') {
      try {
        const regionNames = new Intl.DisplayNames(['pt-BR'], { type: 'region' });
        root.querySelectorAll('select[name$="country"] option').forEach((opt) => {
          if (opt.value && /^[A-Z]{2}$/.test(opt.value)) {
            const localized = regionNames.of(opt.value);
            if (localized && localized !== opt.value) {
              opt.textContent = localized;
            }
          }
        });
      } catch (_e) {
        // Ignore if browser does not support pt-BR region display names
      }
    }
  }

  function localizeJQueryDateTimePicker() {
    if (typeof window.jQuery === 'undefined') return;
    const $ = window.jQuery;
    if ($.datepicker) {
      $.datepicker.regional['pt-BR'] = {
        closeText: 'Fechar',
        prevText: 'Anterior',
        nextText: 'Próximo',
        currentText: 'Hoje',
        monthNames: ['Janeiro', 'Fevereiro', 'Março', 'Abril', 'Maio', 'Junho',
          'Julho', 'Agosto', 'Setembro', 'Outubro', 'Novembro', 'Dezembro'],
        monthNamesShort: ['Jan', 'Fev', 'Mar', 'Abr', 'Mai', 'Jun',
          'Jul', 'Ago', 'Set', 'Out', 'Nov', 'Dez'],
        dayNames: ['Domingo', 'Segunda-feira', 'Terça-feira', 'Quarta-feira', 'Quinta-feira', 'Sexta-feira', 'Sábado'],
        dayNamesShort: ['Dom', 'Seg', 'Ter', 'Qua', 'Qui', 'Sex', 'Sáb'],
        dayNamesMin: ['Dom', 'Seg', 'Ter', 'Qua', 'Qui', 'Sex', 'Sáb'],
        weekHeader: 'Sm',
        dateFormat: 'yy-mm-dd',
        firstDay: 0,
        isRTL: false,
        showMonthAfterYear: false,
        yearSuffix: ''
      };
      $.datepicker.setDefaults($.datepicker.regional['pt-BR']);
    }
    if ($.timepicker) {
      $.timepicker.regional['pt-BR'] = {
        timeOnlyTitle: 'Escolher Horário',
        timeText: 'Horário',
        hourText: 'Hora',
        minuteText: 'Minuto',
        secondText: 'Segundo',
        millisecText: 'Milissegundo',
        microsecText: 'Microssegundo',
        timezoneText: 'Fuso Horário',
        currentText: 'Agora',
        closeText: 'Concluído',
        timeFormat: 'HH:mm',
        amNames: ['AM', 'A'],
        pmNames: ['PM', 'P'],
        isRTL: false
      };
      $.timepicker.setDefaults($.timepicker.regional['pt-BR']);
    }
  }

  function init() {
    localizeJQueryDateTimePicker();
    translateRoot(document.body);
    // Keep dynamic EVSE toggle buttons localized on click
    document.addEventListener('click', (ev) => {
      const target = ev.target;
      if (target && target.tagName === 'INPUT' && target.type === 'button') {
        setTimeout(() => {
          const v = normalizeWs(target.value || '');
          if (Object.prototype.hasOwnProperty.call(EXACT_DICT, v)) {
            target.value = EXACT_DICT[v];
          }
        }, 0);
      }
    });
    if (typeof MutationObserver !== 'undefined') {
      const observer = new MutationObserver((mutations) => {
        for (const m of mutations) {
          m.addedNodes.forEach((node) => {
            if (node.nodeType === 1) translateRoot(node);
          });
        }
      });
      observer.observe(document.body, { childList: true, subtree: true });
    }
  }

  // Apply jQuery UI date/time picker localization immediately before inline $(document).ready handlers run
  localizeJQueryDateTimePicker();

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', init);
  } else {
    init();
  }
})();
