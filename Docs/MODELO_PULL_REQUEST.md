# Modelo de Pull Request — Via Media API

> Copie o conteúdo a partir de **"Título do PR"** para a descrição do pull request e preencha todas as
> seções. Seções que não se aplicam devem ficar com **"Não se aplica"** e o motivo, nunca apagadas.
> As regras completas estão em [`NORMAS_DE_DESENVOLVIMENTO.md`](NORMAS_DE_DESENVOLVIMENTO.md).

---

## Padrões obrigatórios

### Nome da branch

```
<TIPO>_<RESUMO_DA_IMPLEMENTACAO_EM_4_PALAVRAS>
```

- `TIPO` em maiúsculas, conforme o **Conventional Commits**.
- Resumo com **exatamente 4 palavras**, em **MAIÚSCULAS**, **sem acentos**, separadas por **underline**.

| Tipo | Uso | Exemplo |
|---|---|---|
| `FEAT` | Funcionalidade nova | `FEAT_CRIANDO_TELA_LOGIN_USUARIO` |
| `FIX` | Correção de bug | `FIX_CORRIGINDO_CALCULO_VALOR_REPASSE` |
| `REFACTOR` | Reestruturação sem mudar comportamento | `REFACTOR_REORGANIZANDO_PACOTES_MODULO_FROTA` |
| `PERF` | Desempenho | `PERF_OTIMIZANDO_CONSULTA_LISTAGEM_USUARIOS` |
| `TEST` | Somente testes | `TEST_COBRINDO_REGRAS_SEGUNDO_FATOR` |
| `DOCS` | Somente documentação | `DOCS_ATUALIZANDO_NORMAS_DESENVOLVIMENTO_PROJETO` |
| `STYLE` | Formatação | `STYLE_PADRONIZANDO_FORMATACAO_CLASSES_IDENTITY` |
| `BUILD` | Build, dependências, Docker | `BUILD_ATUALIZANDO_VERSAO_SPRING_BOOT` |
| `CI` | Pipeline | `CI_ADICIONANDO_ETAPA_TESTES_PIPELINE` |
| `CHORE` | Manutenção geral | `CHORE_REMOVENDO_ARQUIVOS_NAO_UTILIZADOS` |
| `REVERT` | Reversão | `REVERT_DESFAZENDO_ALTERACAO_FLUXO_LOGIN` |

### Título do PR e commits

Formato **Conventional Commits** — `<tipo>(<escopo>): <descrição no imperativo>`:

```
feat(identity): adiciona ativacao opcional do segundo fator
```

O escopo é o módulo afetado (`identity`, `security`, `organization`, `fleet`, `campaign`, `payment`...).

---

<!-- ======================= COPIE A PARTIR DAQUI ======================= -->

## Título do PR

`<tipo>(<escopo>): <descrição>`

## Branch

| Campo | Valor |
|---|---|
| Branch de origem | `<TIPO>_<PALAVRA>_<PALAVRA>_<PALAVRA>_<PALAVRA>` |
| Branch de destino | `main` / `develop` |
| Tipo da mudança | `FEAT` / `FIX` / `REFACTOR` / `PERF` / `TEST` / `DOCS` / `STYLE` / `BUILD` / `CI` / `CHORE` / `REVERT` |
| Módulo(s) afetado(s) | ex.: `identity`, `security` |
| Tarefa / issue | link ou código da tarefa |

## Objetivo

_O que deve ser entregue e por quê. Descreva o problema de negócio ou técnico que este PR resolve, em 2 a
5 linhas._

## O que foi alterado na branch

_Liste as mudanças de forma objetiva, agrupadas por camada. Remova as linhas que não se aplicam._

| Camada | Arquivo / componente | Alteração |
|---|---|---|
| Migration | `V<n>__<descricao>.sql` | |
| Entity | | |
| VO | | |
| Enum | | |
| DTO | | |
| Repository (`XRepository` / `XCustomRepository` / `XRepositoryImpl`) | | |
| Service | | |
| Controller / endpoint | | |
| Segurança | | |
| Configuração (`application*.yml`, `.env.example`, `compose.yaml`) | | |
| Testes | | |
| Documentação | | |

## Endpoints novos ou alterados

_Não se aplica / preencha:_

| Método | Rota | Acesso exigido | Request | Response | Status de erro |
|---|---|---|---|---|---|
| `GET` | `/api/v1/...` | ex.: `PLATFORM_ADMIN` + MFA | | | `401`, `403`, `404`, `422` |

## Banco de dados

- [ ] Não altera o banco.
- [ ] Nova migration: `V<n>__<descricao>.sql`
- [ ] Índices novos declarados também no `@Table` da entidade, com o mesmo nome.
- [ ] Novos valores de enum incluídos no `CHECK` da coluna.
- [ ] A migration é segura com dados existentes (colunas `not null` com `default`, sem bloquear tabelas grandes).

_Descreva o impacto (tabelas, colunas, índices, volume de dados):_

## Segurança

- [ ] Sem impacto de segurança.
- [ ] Endpoints novos exigem autenticação e papel correto (`@PreAuthorize` / regra global).
- [ ] Identificadores do próprio usuário/organização vêm da sessão, não do request.
- [ ] Nenhum segredo, token, senha ou dado pessoal em código, logs, mensagens de erro ou neste PR.
- [ ] Testes de acesso negado (sem token, papel errado, sem MFA, conta bloqueada/suspensa) incluídos.

_Descreva riscos e decisões de segurança:_

## Como testar

1. _Pré-requisitos (ex.: `docker compose up -d`, variáveis no `.env`)._
2. _Passos para reproduzir / validar._
3. _Resultado esperado._

```powershell
./mvnw test
```

## Evidências

_Saída dos testes, prints, exemplos de request/response (sem dados reais nem tokens)._

## Checklist de normas

- [ ] Branch no padrão `<TIPO>_<4_PALAVRAS>` e título/commits no padrão Conventional Commits.
- [ ] Toda classe nova com o Javadoc único (`@author kauaferr0412`, `@version`, `@since dd/MM/yyyy`) e
      nenhum outro comentário.
- [ ] Sem `else`, sem operador ternário, sem setters no domínio (métodos de domínio).
- [ ] Pacotes do módulo no padrão (`entity`, `vo`, `enums`, `dto`, `repository`, `service`, `controller`),
      sem `.domain`.
- [ ] Repositories: valores fixos em variáveis com nome explícito, `MapSqlParameterSource params`, SQL em
      text block com aliases sem `AS`, `BeanPropertyRowMapper` para o DTO.
- [ ] Enums implementam `DomainEnum` (e `LifecycleEnum` quando têm estados).
- [ ] Mensagens de domínio em português europeu.
- [ ] Chamadas externas fora de transação de banco, em ordem segura em caso de falha.
- [ ] Erros no formato RFC 9457 com `code`.
- [ ] `./mvnw test` passando localmente.
- [ ] README / `Docs` atualizados quando o comportamento mudou.

## Pontos de atenção para o revisor

_Decisões que merecem discussão, alternativas descartadas, dívidas técnicas criadas, próximos passos._

## Breaking changes

- [ ] Não há.
- [ ] Há — descreva o que quebra, quem é afetado e como migrar:

<!-- ======================== ATÉ AQUI ======================== -->
