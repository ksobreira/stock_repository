(ns stock_portfolio.handler
  (:require [compojure.core :refer [defroutes GET POST]]
            [compojure.route :as route]
            [ring.middleware.json :refer [wrap-json-body wrap-json-response]]
            [ring.util.response :as resp]
            [stock_portfolio.brapi :as brapi]
            [stock_portfolio.db :as db]
            [stock_portfolio.logic :as logic]))

(defn consultar [ticker]
  (if-let [acao (brapi/obter-acao ticker)]
    {:status 200 :body acao}
    {:status 404 :body {:erro "Ação não encontrada"}}))

(defn mercado [limite]
  (if-let [acoes (brapi/listar-mercado limite)]
    {:status 200 :body acoes}
    {:status 502 :body {:erro "Não foi possível obter o mercado"}}))

;; Compra e venda passam pelo mesmo caminho: valida a quantidade, busca o
;; preço na Brapi, aplica a regra da venda (posição) e só então registra.
(defn negociar [tipo corpo]
  (let [quantidade (:quantidade corpo)]
    (if-not (logic/quantidade-valida? quantidade)
      {:status 422 :body {:erro "Informe uma quantidade inteira maior que zero"}}
      (if-let [acao (brapi/obter-acao (:ticker corpo))]
        (let [codigo    (:codigo acao)
              transacao (logic/criar-transacao tipo
                                               (assoc corpo :ticker codigo)
                                               (:ultimo-preco acao))]
          (if (and (= :venda tipo)
                   (not (logic/venda-valida? (db/listar) codigo quantidade)))
            {:status 422 :body {:erro "Quantidade insuficiente na carteira"}}
            {:status 201 :body (db/registrar! transacao)}))
        {:status 404 :body {:erro "Ação não encontrada"}}))))

;; Página inicial do front (só existe depois do build do ClojureScript).
;; some-> devolve nil se o arquivo não existir, e aí cai no not-found.
(defn pagina-inicial []
  (some-> (resp/resource-response "index.html" {:root "public"})
          (resp/content-type "text/html; charset=utf-8")))

(defroutes app-routes
  (GET "/acoes/:ticker" [ticker] (consultar ticker))
  (GET "/mercado" [limite] (mercado (or limite "20")))
  (POST "/compra" {corpo :body} (negociar :compra corpo))
  (POST "/venda" {corpo :body} (negociar :venda corpo))
  (GET "/extrato" [inicio fim]
    {:status 200
     :body (logic/extrato-por-periodo (db/listar)
                                      (or inicio "0000-01-01")
                                      (or fim "9999-12-31"))})
  (GET "/saldo" []
    {:status 200 :body (logic/saldo (db/listar))})
  (GET "/" [] (pagina-inicial))
  (route/resources "/")
  (route/not-found "Rota não encontrada"))

(def app
  (-> app-routes
      (wrap-json-body {:keywords? true})
      wrap-json-response))