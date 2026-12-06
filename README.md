# Gerenciador de Carteira de Ações

Projeto AV3 de Programação Funcional (T300, UNIFOR), feito inteiramente em Clojure/ClojureScript.

Aplicação com **back-end** (API HTTP/JSON em Clojure) e **front-end** web (ClojureScript + Reagent) que permite consultar ações da B3, registrar compras e vendas, ver o extrato por período e acompanhar o total investido. Os preços vêm da API externa [Brapi](https://brapi.dev).

## Requisitos

- Java 11 ou superior
- [Leiningen](https://leiningen.org)
- [Node.js](https://nodejs.org) (LTS), necessário só para compilar o ClojureScript
- Um token gratuito da Brapi: https://brapi.dev

## Configuração do token

O token **não fica no código**: ele é lido da variável de ambiente `BRAPI_TOKEN`.

Windows (PowerShell):

```powershell
setx BRAPI_TOKEN "seu-token"
```

Depois feche e reabra o terminal. No Linux/macOS: `export BRAPI_TOKEN="seu-token"`.

## Como executar

São dois terminais, ambos com o `BRAPI_TOKEN` visível.

**1. API (porta 3000)**, na raiz do projeto:

```bash
lein run
```

**2. Front-end (porta 8280)**:

```bash
cd frontend
npm install
npx shadow-cljs watch app
```

Abra http://localhost:8280/index.html. O servidor de desenvolvimento do front repassa as chamadas da API para a porta 3000.

## Testes

```bash
lein test
```

Os testes cobrem as funções puras da lógica (`src/stock_portfolio/logic.clj`).

## Endpoints da API

| Método | Rota | Descrição |
|---|---|---|
| GET | `/acoes/:ticker` | Dados de uma ação: código, nome, último preço, máximo, mínimo, abertura, fechamento e hora |
| GET | `/mercado?limite=20` | Ações com maior valor de mercado (apoio à tela de negociação) |
| POST | `/compra` | Registra uma compra |
| POST | `/venda` | Registra uma venda |
| GET | `/extrato?inicio=AAAA-MM-DD&fim=AAAA-MM-DD` | Transações do período (os dois parâmetros são opcionais) |
| GET | `/saldo` | Total investido e posições por ação |

Corpo de `/compra` e `/venda`:

```json
{"data": "2026-12-06", "ticker": "PETR4", "quantidade": 10}
```

O preço é buscado pela própria API na Brapi. Erros devolvem JSON com a chave `erro` (404 para ação inexistente, 422 para quantidade inválida ou venda maior que a posição).

## Decisões de projeto

- **Saldo = valor líquido investido**: começa em zero, a compra soma e a venda subtrai.
- **Estado em memória**: as transações são mapas guardados numa lista dentro de um `atom`. Ao reiniciar o servidor, os dados são zerados.
- **Pureza**: a lógica (`logic.clj`) só transforma dados. Os efeitos colaterais ficam em `db.clj` (atom), `brapi.clj` (HTTP externo) e `handler.clj` (rotas).
- **Sem estruturas de repetição imperativas**: nada de `loop`, `while`, `for`, `doseq` ou `dotimes`; o código usa `map`, `filter`, `reduce` e afins.

## Estrutura

```
src/stock_portfolio/
  core.clj      ponto de entrada (sobe o servidor)
  handler.clj   rotas e respostas HTTP
  logic.clj     funções puras (saldo, extrato, validações)
  db.clj        estado em atom
  brapi.clj     cliente da API externa
test/stock_portfolio/
  logic_test.clj
frontend/
  src/app/core.cljs   telas em Reagent
  public/             HTML e CSS
```