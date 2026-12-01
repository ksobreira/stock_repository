(ns stock_portfolio.logic)

(defn criar-transacao [tipo {:keys [data ticker quantidade]} preco]
  {
    :tipo tipo 
    :data data 
    :ticker ticker
    :quantidade quantidade 
    :preco preco
    :total (* quantidade preco)
  })

(defn quantidade-em-carteira [transacoes ticker]
  (->> transacoes
       (filter #(= ticker (:ticker %)))
       (map #(if (= :compra (:tipo %)) (:quantidade %) (- (:quantidade %))))
       (reduce + 0)))

(defn venda-valida? [transacoes ticker quantidade]
  (<= quantidade (quantidade-em-carteira transacoes ticker)))

(defn extrato-por-periodo [transacoes inicio fim]
  (filter #(and (>= (compare (:data %) inicio) 0)
                (<= (compare (:data %) fim) 0))
          transacoes))

(defn saldo [transacoes]
  (let [caixa  (reduce (fn [acc {:keys [tipo total]}]
                           (if (= :compra tipo) (- acc total) (+ acc total)))
                         0 transacoes)
        tickers  (distinct (map :ticker transacoes))
        posicoes (into {} (map (fn [t] [t (quantidade-em-carteira transacoes t)]) tickers))]
    {:saldo caixa :posicoes posicoes}))