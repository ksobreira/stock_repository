(ns stock_portfolio.db)

(def transacoes (atom '()))

(defn listar [] @transacoes)

(defn registrar! [transacao]
    (swap! transacoes conj transacao)
    transacao
)