(ns stock_portfolio.core
  (:require

    [clojure.tools.cli :refer [parse-opts]]
    [chesire.core :refer [parse-string]]
    [clj-http.client :as http-client]

    [stock_portfolio.db :as db]
    [stock_portfolio.logic :as logic]
    [stock_portfolio.brapi :as brapi]
    [stock_portfolio.handler :as handler]
  )
)

(defn -main
  [& args]
  (println "Gerenciador de carteiras no ar!"))
