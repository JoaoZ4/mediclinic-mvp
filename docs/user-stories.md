# User Stories e rastreabilidade

As histórias abaixo são as definidas pelo grupo no repositório original (com os critérios de aceitação
escritos lá). A coluna **Status** diz, de forma objetiva, o que este MVP entrega de cada critério e
**onde está o teste** que comprova.

## US-01 — Cadastro de novo paciente (recepcionista) · Prioridade Alta

> Como recepcionista, quero cadastrar novos pacientes no sistema preenchendo seus dados pessoais e de
> convênio, para que eles possam realizar consultas e manter o prontuário atualizado.

| Critério de aceitação | Status | Onde |
|---|---|---|
| Validar o formato do CPF e do e-mail | Implementado | `CpfUtil`, `@CpfValido`, `PacienteForm`; testes `CpfUtilTest`, `FluxoMvpIntegrationTest.rejeitaCadastroInvalido` |
| Impedir CPF duplicado, exibindo alerta | Implementado (verificação no serviço + restrição única no banco) | `PacienteService`; `PacienteServiceTest`, `FluxoMvpIntegrationTest.cadastraPacienteEImpedeCpfDuplicado` |
| Campos obrigatórios (Nome, Nascimento, Telefone, CPF) validados antes de salvar | Implementado | `PacienteForm` (Bean Validation) |

## US-02 — Agendamento de consulta online (paciente) · Prioridade Alta · 3 pontos

> Como paciente, quero poder agendar uma consulta médica pela plataforma, para que eu possa escolher o
> profissional, dia e horário sem precisar ligar para a clínica.

| Critério de aceitação | Status | Onde |
|---|---|---|
| Nome obrigatório | Implementado no cadastro (pré-requisito do agendamento: o paciente precisa estar cadastrado) | `PacienteForm` |
| CPF válido | Implementado no cadastro e reconferido no agendamento | `AgendamentoService.agendar` |
| Impedir CPF duplicado | Implementado no cadastro | `PacienteService` |
| Filtrar médicos por especialidade e convênio aceito | Implementado | `MedicoRepository.buscarPorFiltros`; `FluxoMvpIntegrationTest.filtraMedicosPorEspecialidadeEConvenio` |
| Exibir apenas horários livres da agenda do profissional | Implementado (remove horários passados e ocupados; janela de 14 dias; sem fim de semana) | `AgendamentoService.horariosLivres`; `AgendamentoServiceTest` |
| Enviar e-mail/notificação de confirmação | Implementado de forma **simulada** (registrada em `/notificacoes`; e-mail, ou SMS se não houver e-mail) | `NotificacaoListener`, `EnviadorSimulado`; `NotificacaoListenerTest` |

Regras extras que o MVP impõe: não agenda no passado, fora da grade de horários nem além de 14 dias;
dois pacientes não conseguem reservar o mesmo horário (checagem no serviço + restrição única no banco).

## US-03 — Histórico de consultas e receitas (paciente) · Prioridade Média

> Como paciente, quero visualizar o meu histórico de consultas passadas e receitas médicas digitais,
> para que eu possa consultar orientações médicas e comprar remédios com facilidade.

| Critério de aceitação | Status | Onde |
|---|---|---|
| Listagem exibe data, médico e especialidade de cada consulta realizada | Implementado | `HistoricoService`, `historico/lista.html`; `HistoricoServiceTest` |
| Botão de download da receita em PDF quando houver | Implementado (sem receita, a tela mostra "Sem receita") | `HistoricoController`, `PdfReceitaGenerator`; `PdfReceitaGeneratorTest` |
| Filtrar o histórico por período (ex.: últimos 6 meses) | Implementado (1m, 3m, 6m, 1a, todos) | `PeriodoHistorico`; `PeriodoHistoricoTest`, `FluxoMvpIntegrationTest.historicoFiltraPorPeriodo` |

Regra de segurança de negócio: a receita só é entregue ao paciente dono da consulta (outro paciente recebe 404).

## US-04 — Registro de prontuário eletrônico (médico) · Prioridade Alta

> Como médico, quero registrar as anotações da consulta, sintomas, diagnóstico e prescrições no
> prontuário eletrônico, para que o histórico clínico do paciente fique seguro e centralizado.

| Critério de aceitação | Status |
|---|---|
| Rascunhos automáticos a cada 30 segundos | **Não implementado** |
| Campos obrigatórios de Anamnese, Diagnóstico e Prescrição | **Não implementado** |
| Finalizar e assinar digitalmente pelo médico logado | **Não implementado** (exige autenticação) |

Fica como próxima etapa: ela depende de login e perfis (paciente, recepção, médico). Hoje as consultas
"realizadas" e suas receitas vêm da carga inicial de dados.
