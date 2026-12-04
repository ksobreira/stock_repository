(ns stock_portfolio.brapi
    (:require
        [clj-http.client :as http-client]
        [cheshire.core :refer [parse-string]]
    ) 
)

(def api-key (System/getenv "BRAPI_TOKEN"))

(def api-url
    "https://brapi.dev/api/quote/"
)

(defn formatar-acao[acao]
    {
        :codigo (:symbol acao)
        :nome (:longName acao)
        :ultimo-preco (:regularMarketPrice acao)
        :valor-maximo (:regularMarketDayHigh acao)
        :valor-minimo (:regularMarketDayLow acao)
        :valor-abertura (:regularMarketOpen acao)
        :valor-fechamento (:regularMarketPreviousClose acao)
        :hora (:regularMarketTime acao)
    }
)

(defn obter-acao [ticker]
  (let [resposta (http-client/get (str api-url ticker)
                                  {:query-params {"token" api-key}
                                   :throw-exceptions false})]
    (when (= 200 (:status resposta))
      (some-> (parse-string (:body resposta) true)
              :results
              first
              formatar-acao))))