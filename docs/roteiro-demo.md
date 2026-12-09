# Roteiro da demonstração (5 a 7 minutos)

## Antes de apresentar

- [ ] `.\mvnw.cmd spring-boot:run` rodando e <http://localhost:8080> abrindo (suba **antes**: a 1ª execução baixa dependências)
- [ ] Navegador na página inicial, zoom em ~125% para a sala enxergar
- [ ] Uma aba do terminal com `.\mvnw.cmd test` já executado, para mostrar `Tests run: 88, Failures: 0`
- [ ] Plano B: gravar um vídeo curto deste mesmo roteiro, caso a internet/computador falhe

## Passo a passo

| # | Ação | O que mostrar / dizer | Requisito |
|---|---|---|---|
| 1 | Abrir `/` | Visão geral: 3 fluxos (cadastro, agendamento, histórico) | Contexto |
| 2 | **Cadastrar paciente**: tentar enviar o formulário vazio | Erros de campos obrigatórios | US-01 |
| 3 | Digitar CPF `111.111.111-11` | "CPF inválido" (validação dos dígitos, não só do formato) | US-01 |
| 4 | Cadastrar um paciente novo com CPF válido (ex.: `390.533.447-05`) | Aparece na lista de pacientes | US-01 |
| 5 | Cadastrar **de novo** o mesmo CPF | "Já existe um paciente cadastrado com este CPF" | US-01 |
| 6 | **Agendar**: filtrar Cardiologia + convênio Amil | Só o Dr. Marcos Tavares aparece (filtro por especialidade e convênio) | US-02 |
| 7 | "Ver horários livres" | Só horários futuros e livres; sem fins de semana | US-02 |
| 8 | Escolher um horário, digitar o CPF do paciente novo e confirmar | Tela de confirmação com protocolo | US-02 |
| 9 | Abrir **Notificações** | Confirmação registrada (e-mail; para João Souza seria SMS) | US-02 |
| 10 | Voltar ao mesmo médico e data | O horário agendado sumiu da lista | US-02 |
| 11 | **Meu histórico** com `529.982.247-25` (Maria Silva) | Consultas realizadas; trocar o filtro de período (1 mês x 6 meses x todos) | US-03 |
| 12 | Clicar em **Baixar PDF** | Receita em PDF com paciente, médico e prescrição; uma consulta mostra "Sem receita" | US-03 |
| 13 | Mostrar o terminal com os testes | 88 testes, 0 falhas, ~97% de cobertura | Qualidade |

## Avisos que não aparecem mais na tela (diga em voz alta durante a demonstração)

A aplicação está com cara de produção: não há textos de ajuda nem avisos de teste nas telas. O que antes estava
escrito na interface agora fica aqui, para vocês falarem quando for o momento.

| Onde | O que dizer |
|---|---|
| Página inicial | Os dados são fictícios e carregados ao subir o sistema: 4 especialidades, 3 convênios, 6 médicos e 2 pacientes. Para o histórico, usem a **Maria Silva, CPF 529.982.247-25** (4 consultas e 3 receitas); o **João Souza, CPF 111.444.777-35**, não tem e-mail, então a confirmação dele vai por SMS. |
| Cadastro de paciente | O CPF é validado pelos dígitos verificadores (não só pelo formato) e **não pode se repetir**: existe a checagem no serviço e uma restrição única no banco. |
| Lista de pacientes | É a visão da recepção: CPF, contato e convênio de quem já foi cadastrado. |
| Confirmação e Notificações | O envio de e-mail e SMS é **simulado**: a confirmação fica registrada na tela Notificações (e-mail, ou SMS quando o paciente não tem e-mail). Trocar por envio real é criar outra implementação de `EnviadorDeNotificacao`. |
| Receita em PDF | Gerada na hora a partir da consulta, sem assinatura digital. Só o paciente dono da consulta consegue baixar. |
| Rodapé / geral | Banco em memória: ao reiniciar, os dados voltam ao estado inicial. |

## Perguntas que o professor pode fazer (e respostas curtas)

- **Por que Observer para a notificação?** O agendamento não deve saber como nem se alguém é notificado; e a confirmação só sai depois do commit, então agendamento que falha não notifica.
- **Como impede dois agendamentos no mesmo horário?** Verificação no serviço e restrição única (médico + horário) no banco, que cobre o caso de duas requisições simultâneas.
- **Por que `Clock` injetado?** Para os testes fixarem "agora" e não dependerem do dia em que rodam.
- **O que falta?** Login e perfis, prontuário do médico (US-04), notificação real, agenda por médico, banco persistente. Está em "Limitações" no README.
