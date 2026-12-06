# MediClinic MVP

MVP de uma clínica médica online, construído para o **Trabalho Final de Engenharia de Software**
(Uniube). O paciente se cadastra, agenda consulta escolhendo médico por especialidade e convênio,
recebe a confirmação e depois consulta o histórico de consultas com as receitas em PDF.

## O problema e a solução

- **Problema:** marcar consulta exige ligar para a clínica, sem ver horários livres, e o paciente não
  tem um lugar único para consultar o que já fez e baixar suas receitas.
- **Solução:** uma aplicação web em que o paciente vê só os horários livres de cada médico, agenda
  sozinho e acessa o próprio histórico.
- **Público-alvo:** pacientes da clínica (agendamento e histórico) e recepcionistas (cadastro).

## Funcionalidades do MVP

| # | User Story | O que o MVP faz |
|---|---|---|
| 1 | Cadastro de novo paciente (recepcionista) | Formulário com nome, CPF, nascimento, telefone, e-mail e convênio; valida o CPF (dígitos verificadores) e o e-mail; impede CPF duplicado |
| 2 | Agendamento de consulta online (paciente) | Filtra médicos por especialidade e convênio; mostra só horários livres; confirma com o CPF; envia confirmação (simulada) |
| 3 | Histórico de consultas e receitas (paciente) | Lista consultas realizadas (data, médico, especialidade), filtra por período e baixa a receita em PDF |
| 4 | Registro de prontuário eletrônico (médico) | **Não implementada** nesta versão (ver limitações) |

O detalhamento critério a critério está em [docs/user-stories.md](docs/user-stories.md).

## Protótipo das telas (Figma)

[**MediClinic MVP · Protótipo das telas**](https://www.figma.com/design/7qTFTN9ic7uxGYsyEPkbmS/MediClinic-MVP-%C2%B7-Prot%C3%B3tipo-das-telas?node-id=2-88):
7 telas (início, cadastro de paciente, erro de CPF duplicado, busca de médicos, horários e agendamento,
confirmação, histórico e receitas) montadas no Figma com auto-layout e componentes, ligadas entre si
como protótipo clicável (modo *Present*). O arquivo é de 06/12/2026 e foi montado a partir das telas
do MVP; qualquer pessoa com o link abre, sem login.

## Como executar

Pré-requisito: **JDK 17 ou superior** (testado com JDK 26). Não precisa instalar o Maven: o projeto traz o Maven Wrapper.

```powershell
cd "C:\Users\zeckz\Downloads\PDFS Faculdade\Eng software\mediclinic-mvp"
.\mvnw.cmd spring-boot:run
```

Abra <http://localhost:8080>. Se a porta 8080 estiver ocupada:

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--server.port=8081"
```

O banco é um H2 **em memória**: a cada execução ele é recriado e carregado com dados fictícios
(`DadosIniciais`): 4 especialidades, 3 convênios, 6 médicos e 2 pacientes com consultas já finalizadas.

| Para testar | CPF |
|---|---|
| Maria Silva (tem e-mail, histórico com 4 consultas e 3 receitas) | `529.982.247-25` |
| João Souza (sem e-mail: a confirmação vai por SMS) | `111.444.777-35` |

Roteiro completo da demonstração em [docs/roteiro-demo.md](docs/roteiro-demo.md).

## Testes

```powershell
.\mvnw.cmd test
```

88 testes (unitários com Mockito, validação de regras e um teste de ponta a ponta pelo HTTP).
O relatório de cobertura sai em `target\site\jacoco\index.html`. Detalhes em [docs/testes.md](docs/testes.md).

## Arquitetura

Arquitetura em camadas com MVC, em Java 17 + Spring Boot 3.5:

```
View (Thymeleaf)  ->  Controller  ->  Service  ->  Repository  ->  H2
                                         |
                                         +-> evento de domínio -> Listener -> EnviadorDeNotificacao
```

```
src/main/java/br/com/mediclinic
├── controller   Recebe HTTP, valida entrada, escolhe a view (sem regra de negócio)
├── service      Regras de negócio e transações
├── repository   Acesso a dados (Spring Data JPA)
├── model        Entidades JPA e regras próprias do domínio (ex.: PeriodoHistorico)
├── dto          Objetos de entrada/saída das telas (formulário, histórico)
├── event        Evento "consulta agendada" e o ouvinte que notifica
├── exception    Exceções de negócio
├── util         CPF (validação e formatação) e gerador do PDF
└── config       Relógio (Clock) e carga de dados de demonstração
```

Diagramas (casos de uso, classes, camadas e sequência), padrões de projeto e decisões técnicas em
[docs/arquitetura.md](docs/arquitetura.md).

## Limitações atuais e melhorias futuras

- **Sem login:** quem sabe o CPF vê o histórico. Em produção é obrigatório autenticar (Spring Security) e tratar os dados conforme a LGPD.
- **Notificações simuladas:** ficam registradas em `/notificacoes`. Trocar por e-mail/SMS real é criar outra implementação de `EnviadorDeNotificacao`.
- **Prontuário eletrônico e finalização da consulta** (User Story 4) não foram implementados: as consultas "realizadas" do histórico vêm da carga inicial.
- **Agenda única:** todos os médicos seguem a mesma grade (seg-sex, 08-12h e 14-17h, 1 hora por consulta). Evoluir para agenda individual por médico.
- **Sem cancelamento ou reagendamento** de consultas.
- **Banco em memória:** os dados somem ao reiniciar. Para persistir, trocar o H2 por PostgreSQL e adotar migrações (Flyway).
- **Receita em PDF** sem assinatura digital.

## Mapa do enunciado

Onde encontrar cada evidência pedida no trabalho: [docs/mapa-do-enunciado.md](docs/mapa-do-enunciado.md).
