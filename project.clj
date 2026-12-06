(defproject stock_portfolio "0.1.0-SNAPSHOT"
  :description "FIXME: write description"
  :url "https://example.com/FIXME"
  :license {:name "EPL-2.0 OR GPL-2.0-or-later WITH Classpath-exception-2.0"
            :url "https://www.eclipse.org/legal/epl-2.0/"}

  :dependencies [[org.clojure/clojure "1.11.1"]
                [clj-http "3.12.3"]                ; chama a API externa
                [cheshire "5.12.0"]                ; JSON
                [compojure "1.7.1"]                ; rotas
                [ring/ring-core "1.12.2"]
                [ring/ring-jetty-adapter "1.12.2"] ; servidor HTTP
                [ring/ring-json "0.5.1"]]          ; JSON de entrada e saída
  
  :main ^:skip-aot stock_portfolio.core

  :profiles {:dev {:dependencies [[midje "1.10.9"]
                                  [ring/ring-mock "0.4.0"]]
                   :plugins [[lein-midje "3.2.1"]]}
             :uberjar {:aot :all}}
)
