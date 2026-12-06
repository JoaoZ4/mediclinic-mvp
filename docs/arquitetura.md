# Arquitetura, modelagem e decisões técnicas

Os diagramas abaixo estão em Mermaid: o GitHub os desenha automaticamente. Para os slides,
cole o código em <https://mermaid.live> e exporte como imagem.

## 1. Diagrama de casos de uso

```mermaid
flowchart LR
    Rec([Recepcionista])
    Pac([Paciente])
    Med([Médico])

    subgraph MediClinic
        UC1(Cadastrar paciente)
        UC2(Agendar consulta)
        UC3(Consultar histórico)
        UC4(Baixar receita em PDF)
        UC5(Receber confirmação)
        UC6(Registrar prontuário)
    end

    Rec --> UC1
    Pac --> UC2
    Pac --> UC3
    UC3 -. extend .-> UC4
    UC2 -. include .-> UC5
    UC2 -. exige cadastro .-> UC1
    Med --> UC6
```

O caso "Registrar prontuário" (traço do médico) pertence à US-04, ainda **não implementada**.

## 2. Diagrama de classes (domínio)

```mermaid
classDiagram
    class Paciente {
        Long id
        String nome
        String cpf
        LocalDate dataNascimento
        String telefone
        String email
    }
    class Convenio {
        Long id
        String nome
    }
    class Especialidade {
        Long id
        String nome
    }
    class Medico {
        Long id
        String nome
        String crm
    }
    class Consulta {
        Long id
        LocalDateTime dataHora
        StatusConsulta status
    }
    class Receita {
        Long id
        String conteudo
        LocalDateTime emitidaEm
    }
    class Notificacao {
        Long id
        String canal
        String destinatario
        String assunto
        String mensagem
    }
    class StatusConsulta {
        <<enumeration>>
        AGENDADA
        FINALIZADA
    }
    class PeriodoHistorico {
        <<enumeration>>
        UM_MES
        TRES_MESES
        SEIS_MESES
        UM_ANO
        TODOS
        dataDeCorte(agora)
    }

    Paciente "0..*" --> "0..1" Convenio : possui
    Medico "0..*" --> "1" Especialidade : atua em
    Medico "0..*" -- "0..*" Convenio : atende
    Consulta "0..*" --> "1" Paciente
    Consulta "0..*" --> "1" Medico
    Consulta --> StatusConsulta
    Receita "0..1" --> "1" Consulta : emitida em
```

## 3. Arquitetura em camadas (MVC)

```mermaid
flowchart TB
    V["View<br/>templates Thymeleaf + CSS"]
    C["Controller<br/>PacienteController · AgendamentoController · HistoricoController · HomeController"]
    S["Service<br/>PacienteService · AgendamentoService · HistoricoService"]
    R["Repository<br/>Spring Data JPA"]
    DB[("H2 em memória")]
    E["Evento ConsultaAgendada<br/>→ NotificacaoListener"]
    N["EnviadorDeNotificacao<br/>(EnviadorSimulado)"]

    V <--> C
    C --> S
    S --> R
    R --> DB
    S -. publica .-> E
    E --> N
    N --> R
```

| Camada | Responsabilidade | Regra de ouro adotada |
|---|---|---|
| View | Mostrar dados e coletar entrada | Não consulta o banco (`open-in-view=false`) |
| Controller | HTTP: receber, validar formato, redirecionar | Sem regra de negócio |
| Service | Regras de negócio e transações | Não conhece HTTP nem Thymeleaf |
| Repository | Consultas ao banco | Queries com `join fetch` para evitar N+1 e `LazyInitializationException` |
| Model | Entidades e regras do próprio domínio | Sem dependência de camadas acima |

## 4. Sequência: agendar uma consulta

```mermaid
sequenceDiagram
    actor P as Paciente
    participant C as AgendamentoController
    participant S as AgendamentoService
    participant R as Repositórios
    participant L as NotificacaoListener
    participant E as EnviadorSimulado

    P->>C: POST /agendamento (cpf, médico, horário)
    C->>S: agendar(cpf, medicoId, dataHora)
    S->>S: valida CPF, horário (futuro, na grade, na janela)
    S->>R: busca paciente e médico
    S->>R: horário já ocupado?
    S->>R: saveAndFlush(Consulta AGENDADA)
    S-->>L: publica ConsultaAgendadaEvent
    S-->>C: Consulta
    C-->>P: redireciona para a confirmação
    Note over L,E: depois do commit da transação
    L->>E: enviar(canal, destinatário, assunto, mensagem)
    E->>R: grava Notificacao
```

## 5. Padrões de projeto e boas práticas

| Padrão / prática | Onde está | Para que serve |
|---|---|---|
| **MVC** | controllers + templates + modelo | Separa tela, entrada e domínio |
| **Repository** | pacote `repository` (Spring Data) | Esconde o acesso ao banco atrás de interfaces |
| **Observer** (evento de domínio) | `ConsultaAgendadaEvent` + `NotificacaoListener` | O agendamento não sabe nada sobre notificação; a confirmação só sai após o commit (`AFTER_COMMIT`) |
| **Strategy / inversão de dependência** | `EnviadorDeNotificacao` (interface) + `EnviadorSimulado` | Trocar por e-mail/SMS real sem tocar no serviço |
| **Injeção de dependência** | construtores em todos os serviços e controllers | Baixo acoplamento e testes com mocks |
| **DTO** | `PacienteForm`, `NovoPacienteRequest`, `HistoricoConsultaDTO` | A tela não depende das entidades |
| **Enum com comportamento** | `PeriodoHistorico.dataDeCorte` | Elimina `switch` espalhado pelo serviço |
| **Política isolada** | `AgendaMedica` | A grade de horários pode evoluir sem mexer no agendamento |
| **Relógio injetável** | `Clock` em `ClockConfig` | Testes determinísticos (não dependem da hora real) |
| **Tratamento central de erros** | `GlobalExceptionHandler` | Páginas de erro amigáveis, com o status HTTP correto |
| **Bean Validation** | `PacienteForm`, `@CpfValido` | Validação declarativa e reutilizável |
| **Restrições no banco** | CPF único; (médico + horário) único | Última defesa contra cadastros/agendamentos simultâneos |

## 6. Decisões técnicas e justificativas

| Decisão | Justificativa | Custo / alternativa |
|---|---|---|
| Java 17 + Spring Boot 3.5 | Mesma stack do repositório do grupo; Spring entrega MVC, JPA e validação com pouca configuração | Mais verboso que Node/Python |
| Thymeleaf (renderização no servidor) | MVC "de verdade" sem pipeline de front-end; ideal para MVP | UI menos dinâmica que SPA; uma API REST + React seria o passo seguinte |
| H2 em memória | Zero instalação; demonstração sempre começa do mesmo estado | Dados não persistem; produção pede PostgreSQL + Flyway |
| Maven Wrapper | Qualquer integrante roda sem instalar o Maven | Primeira execução baixa dependências |
| PDFBox para a receita | Biblioteca madura, sem dependência de serviço externo | PDF simples, sem assinatura digital |
| Eventos em vez de chamar o notificador direto | Desacopla e evita notificar agendamento que falhou | Um pouco mais de indireção |
| Agenda por política fixa | Atende o MVP e é fácil de trocar | Não há agenda individual por médico |
