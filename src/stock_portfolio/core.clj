(ns stock_portfolio.core
  (:require 
    [stock_portfolio.db :as db]
    [stock_portfolio.logic :as logic]
    [stock_portfolio.brapi :as brapi]
    [stock_portfolio.handler :as handler]
  )
)

(defn -main
  [& args]
  (println "Gerenciador de carteiras no ar!"))
