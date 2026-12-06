(ns stock_portfolio.core
  (:require [ring.adapter.jetty :refer [run-jetty]]
            [stock_portfolio.handler :refer [app]])
  (:gen-class))

;; Em produção a plataforma (Render) define a porta pela variável PORT.
;; Localmente, sem PORT, usa a 3000.
(defn -main [& args]
  (let [porta (Integer/parseInt (or (System/getenv "PORT") "3000"))]
    (println (str "Servidor no ar na porta " porta))
    (run-jetty app {:port porta})))