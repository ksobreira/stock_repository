(ns stock_portfolio.core
  (:require [ring.adapter.jetty :refer [run-jetty]]
            [stock_portfolio.handler :refer [app]]))

(defn -main [& args]
  (run-jetty app {:port 3000}))