(ns stock_portfolio.db)

;; Banco em memória: uma lista de mapas (transações) dentro de um atom.
(def transacoes (atom '()))

(defn listar []
  @transacoes)

(defn registrar! [transacao]
  (swap! transacoes conj transacao)
  transacao)