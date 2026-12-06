# Qualidade e testes

## Estratégia

| Nível | Ferramentas | O que cobre | Onde |
|---|---|---|---|
| Unitário | JUnit 5 + Mockito + AssertJ | Regras de negócio isoladas (repositórios simulados com mocks, relógio fixo) | `service`, `util`, `model` em `src/test` |
| Parametrizado | `@ParameterizedTest` | Várias entradas para a mesma regra (CPFs, períodos, horários) | `CpfUtilTest`, `PeriodoHistoricoTest`, `HistoricoServiceTest` |
| Integração / ponta a ponta | `@SpringBootTest` + MockMvc + H2 | Fluxo completo pelo HTTP: controller → serviço → JPA → Thymeleaf | `FluxoMvpIntegrationTest` |
| Cobertura | JaCoCo | Quanto do código os testes exercitam | `target/site/jacoco/index.html` |

Boas práticas aplicadas nos testes:

- **Determinismo:** os testes de serviço usam um `Clock` fixo (por exemplo, quarta-feira, 09/12/2026, 09:30), então não quebram conforme o dia em que rodam. O teste de ponta a ponta usa a data real e escolhe sempre o primeiro horário livre.
- **Mocks estritos** (Mockito strict stubs): stub sem uso faz o teste falhar.
- **Nomes e `@DisplayName` em português** descrevendo a regra, não o método.
- **Casos de borda:** fim de semana, horário passado, além da janela de 14 dias, CPF repetido (`111.111.111-11`), período inválido, condição de corrida no banco.
- **Regra de segurança de negócio testada:** paciente A não baixa a receita do paciente B.

## Resultados (execução de 06/12/2026, JDK 26)

```
Tests run: 88, Failures: 0, Errors: 0, Skipped: 0     BUILD SUCCESS
```

| Classe de teste | Testes | Foco |
|---|---:|---|
| `FluxoMvpIntegrationTest` | 12 | Cadastro, duplicidade de CPF, filtro de médicos, agendamento + notificação, duplo agendamento, histórico por período, PDF |
| `HistoricoServiceTest` | 17 | Mapeamento para DTO, períodos, lista vazia, ordem, PDF, receita inexistente |
| `AgendamentoServiceTest` | 16 | Horários livres, agendar com sucesso, horário ocupado, corrida no banco, validações |
| `CpfUtilTest` | 15 | Validação, normalização e formatação de CPF |
| `PeriodoHistoricoTest` | 12 | Data de corte e códigos inválidos |
| `PacienteServiceTest` | 7 | Cadastro, duplicidade, CPF inválido, convênio inexistente, corrida |
| `AgendaMedicaTest` | 3 | Grade de horários e fins de semana |
| `NotificacaoListenerTest` | 2 | Canal e-mail x SMS |
| `PdfReceitaGeneratorTest` | 2 | PDF válido com os dados e quebra de linhas |
| `CpfValidatorTest` | 2 | Integração com Bean Validation |

**Cobertura (JaCoCo):** 97,0% das linhas (510 de 526) e 97,6% das instruções.
Parte relevante vem do teste de ponta a ponta, que exercita controllers e templates.

| Pacote | Linhas cobertas |
|---|---:|
| `service` | 99,3% |
| `model` | 98,2% |
| `config` | 97,6% |
| `util` | 97,5% |
| `controller` | 93,3% |
| `dto` | 91,3% |
| `event`, `exception` | 100% |

Cobertura alta não prova ausência de bugs: ela mostra que o código foi executado pelos testes, não que
todas as regras estão certas. As regras de negócio foram testadas explicitamente caso a caso.

## O que os testes não cobrem

- Aparência e usabilidade das telas (verificadas manualmente no navegador, sem teste automatizado de interface).
- Concorrência real com muitos usuários (a defesa contra horário duplicado existe e é testada com simulação, não com carga).
- Envio real de e-mail/SMS (o envio é simulado no MVP).

## Por que testar importa neste projeto

- **Confiabilidade:** regras como "não marcar dois pacientes no mesmo horário" e "não entregar receita de outro paciente" são críticas; o teste as protege.
- **Manutenção:** o `Clock` injetável e os serviços sem dependência de HTTP deixam mudar a regra sem medo de quebrar o resto.
- **Evolução:** quando entrarem login e prontuário (US-04), a suíte atual avisa na hora se algo existente foi afetado.

## Como rodar

```powershell
.\mvnw.cmd test
```

Relatório de cobertura: abrir `target\site\jacoco\index.html` no navegador.
