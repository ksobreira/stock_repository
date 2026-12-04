(ns stock_portfolio.handler
  (:require [compojure.core :refer [defroutes GET POST]]
            [compojure.route :as route]
            [ring.middleware.json :refer [wrap-json-body wrap-json-response]]
            [stock_portfolio.brapi :as brapi]
            [stock_portfolio.db :as db]
            [stock_portfolio.logic :as logic]))

(defn consultar [ticker]
  (if-let [acao (brapi/obter-acao ticker)]
    {:status 200 :body acao}
    {:status 404 :body {:erro "Ação não encontrada"}}))

(defn registrar [tipo corpo]
  (if-let [acao (brapi/obter-acao (:ticker corpo))]
    (let [transacao (logic/criar-transacao tipo corpo (:ultimo-preco acao))]
      {:status 201 :body (db/registrar! transacao)})
    {:status 404 :body {:erro "Ação não encontrada"}}))

(defn registrar-venda [corpo]
  (if (logic/venda-valida? (db/listar) (:ticker corpo) (:quantidade corpo))
    (registrar :venda corpo)
    {:status 422 :body {:erro "Quantidade insuficiente na carteira"}}))

(defroutes app-routes
  (GET "/acoes/:ticker" [ticker]
    {:status 200 :body (brapi/obter-acao ticker)})
  (POST "/compra" {corpo :body} (registrar :compra corpo))
  (POST "/venda" {corpo :body} (registrar-venda corpo))
  (GET "/extrato" [inicio fim]
    {:status 200
     :body (logic/extrato-por-periodo (db/listar)
                                      (or inicio "0000-01-01")
                                      (or fim "9999-12-31"))})
  (GET "/saldo" []
    {:status 200 :body (logic/saldo (db/listar))})
  (route/not-found "Rota não encontrada"))

(def app
  (-> app-routes
      (wrap-json-body {:keywords? true})
      wrap-json-response))