(ns stock_portfolio.logic-test
  (:require [clojure.test :refer [deftest is testing]]
            [stock_portfolio.logic :as logic]))

(def transacoes
  [{:tipo :compra :ticker "PETR4" :quantidade 10 :total 100.0 :data "2026-11-01"}
   {:tipo :venda  :ticker "PETR4" :quantidade 4  :total 40.0  :data "2026-11-10"}
   {:tipo :compra :ticker "VALE3" :quantidade 5  :total 250.0 :data "2026-11-20"}])

(deftest quantidade-valida-test
  (testing "aceita inteiros positivos"
    (is (logic/quantidade-valida? 3)))
  (testing "recusa zero, negativos, decimais e nulo"
    (is (not (logic/quantidade-valida? 0)))
    (is (not (logic/quantidade-valida? -2)))
    (is (not (logic/quantidade-valida? 1.5)))
    (is (not (logic/quantidade-valida? nil)))))

(deftest criar-transacao-test
  (let [t (logic/criar-transacao :compra
                                 {:data "2026-12-01" :ticker "PETR4" :quantidade 10}
                                 42.5)]
    (is (= :compra (:tipo t)))
    (is (= "PETR4" (:ticker t)))
    (is (= 425.0 (:total t)))))

(deftest quantidade-em-carteira-test
  (is (= 6 (logic/quantidade-em-carteira transacoes "PETR4")))
  (is (= 5 (logic/quantidade-em-carteira transacoes "VALE3")))
  (is (= 0 (logic/quantidade-em-carteira transacoes "ITUB4"))))

(deftest venda-valida-test
  (is (logic/venda-valida? transacoes "PETR4" 6))
  (is (not (logic/venda-valida? transacoes "PETR4" 7)))
  (is (not (logic/venda-valida? transacoes "ITUB4" 1))))

(deftest extrato-por-periodo-test
  (testing "filtra pelo intervalo"
    (is (= 1 (count (logic/extrato-por-periodo transacoes "2026-11-05" "2026-11-15")))))
  (testing "os limites são inclusivos"
    (is (= 1 (count (logic/extrato-por-periodo transacoes "2026-11-10" "2026-11-10")))))
  (testing "período amplo traz tudo"
    (is (= 3 (count (logic/extrato-por-periodo transacoes "0000-01-01" "9999-12-31")))))
  (testing "período sem transações"
    (is (empty? (logic/extrato-por-periodo transacoes "2027-01-01" "2027-12-31")))))

(deftest investido-test
  (is (= 310.0 (logic/investido transacoes)))
  (is (= 0 (logic/investido []))))

(deftest saldo-test
  (is (= {:saldo 310.0 :posicoes {"PETR4" 6 "VALE3" 5}}
         (logic/saldo transacoes)))
  (is (= {:saldo 0 :posicoes {}} (logic/saldo []))))