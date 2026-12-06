(ns stock_portfolio.core
  (:require [ring.adapter.jetty :refer [run-jetty]]
            [stock_portfolio.handler :refer [app]]))

(defn -main [& args]
  (println "Servidor no ar em http://localhost:3000")
  (run-jetty app {:port 3000}))