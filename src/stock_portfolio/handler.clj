(ns stock_portfolio.handler
  (:require [compojure.core :refer [defroutes GET]]
            [compojure.route :as route]
            [ring.middleware.json :refer [wrap-json-response]]
            [stock_portfolio.brapi :as brapi]))

(defroutes app-routes
  (GET "/acoes/:ticker" [ticker]
    {:status 200
     :body (brapi/obter-acao ticker)})
  (route/not-found "Rota não encontrada"))

(def app
  (wrap-json-response app-routes))