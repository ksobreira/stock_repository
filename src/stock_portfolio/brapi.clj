(ns stock_portfolio.brapi
  (:require [clj-http.client :as http-client]
            [cheshire.core :refer [parse-string]]))

(def api-key (System/getenv "BRAPI_TOKEN"))

(def api-url "https://brapi.dev/api/quote/")

;; --- Funções puras: transformam o JSON da Brapi nos nossos mapas ---

(defn formatar-acao [acao]
  {:codigo          (:symbol acao)
   :nome            (:longName acao)
   :ultimo-preco    (:regularMarketPrice acao)
   :valor-maximo    (:regularMarketDayHigh acao)
   :valor-minimo    (:regularMarketDayLow acao)
   :valor-abertura  (:regularMarketOpen acao)
   :valor-fechamento (:regularMarketPreviousClose acao)
   :hora            (:regularMarketTime acao)})

(defn formatar-resumo [{:keys [stock close change market_cap sector] nome :name}]
  {:codigo stock
   :nome nome
   :preco close
   :variacao change
   :valor-mercado market_cap
   :setor sector})

(defn fracionario? [{:keys [codigo]}]
  (boolean (re-find #"F$" codigo)))

;; --- Funções impuras: falam com a API externa ---

(defn obter-acao [ticker]
  (let [resposta (http-client/get (str api-url ticker)
                                  {:query-params {"token" api-key}
                                   :throw-exceptions false})]
    (when (= 200 (:status resposta))
      (some-> (parse-string (:body resposta) true)
              :results
              first
              formatar-acao))))

(defn listar-mercado [limite]
  (let [resposta (http-client/get "https://brapi.dev/api/quote/list"
                                  {:query-params {"token" api-key
                                                  "limit" limite
                                                  "sortBy" "market_cap_basic"
                                                  "sortOrder" "desc"
                                                  "type" "stock"}
                                   :throw-exceptions false})]
    (when (= 200 (:status resposta))
      (->> (parse-string (:body resposta) true)
           :stocks
           (map formatar-resumo)
           (remove fracionario?)))))