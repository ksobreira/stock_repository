(ns app.core
  (:require [reagent.core :as r]
            [reagent.dom :as rdom]
            [clojure.string :as string]))


;; Estado
(defn hoje []
  (.toLocaleDateString (js/Date.) "sv-SE"))   ; AAAA-MM-DD no fuso local

(defonce estado
  (r/atom {:tela :inicio
           :saldo nil
           :transacoes []
           :extrato nil
           :mercado nil
           :mercado-aberto? false
           :erro nil
           :mensagem nil}))

(defonce form
  (r/atom {:tipo "compra" :data (hoje) :ticker "" :quantidade ""}))

(defonce filtro
  (r/atom {:inicio "" :fim (hoje)}))


;; API (efeitos colaterais)
(defn buscar-json [caminho]
  (-> (js/fetch caminho)
      (.then #(.json %))
      (.then #(js->clj % :keywordize-keys true))))

(defn enviar-json [caminho corpo]
  (-> (js/fetch caminho
                #js {:method "POST"
                     :headers #js {"Content-Type" "application/json"}
                     :body (js/JSON.stringify (clj->js corpo))})
      (.then (fn [resposta]
               (-> (.json resposta)
                   (.then (fn [dados]
                            {:ok (.-ok resposta)
                             :dados (js->clj dados :keywordize-keys true)})))))))

(defn carregar! []
  (-> (js/Promise.all #js [(buscar-json "/saldo") (buscar-json "/extrato")])
      (.then (fn [[saldo extrato]]
               (swap! estado assoc :saldo saldo :transacoes extrato :erro nil)))
      (.catch (fn [_]
                (swap! estado assoc :erro "Não foi possível falar com a API")))))

(defn buscar-extrato! []
  (let [consulta (->> {"inicio" (:inicio @filtro) "fim" (:fim @filtro)}
                      (remove (fn [[_ valor]] (empty? valor)))
                      (map (fn [[chave valor]]
                             (str chave "=" (js/encodeURIComponent valor))))
                      (string/join "&"))]
    (-> (buscar-json (str "/extrato?" consulta))
        (.then (fn [dados]
                 (swap! estado assoc :extrato (if (sequential? dados) dados []))))
        (.catch (fn [_] (swap! estado assoc :extrato []))))))

(defn carregar-mercado! []
  (when (nil? (:mercado @estado))
    (-> (buscar-json "/mercado?limite=30")
        (.then (fn [acoes]
                 (swap! estado assoc :mercado (if (sequential? acoes) acoes []))))
        (.catch (fn [_] (swap! estado assoc :mercado []))))))

(defn alternar-mercado! []
  (carregar-mercado!)
  (swap! estado update :mercado-aberto? not))

(defonce consulta (r/atom {:ticker ""}))

(defn consultar! []
  (swap! estado assoc :acao :carregando)
  (-> (buscar-json (str "/acoes/" (js/encodeURIComponent (.toUpperCase (:ticker @consulta)))))
      (.then (fn [dados] (swap! estado assoc :acao dados)))
      (.catch (fn [_] (swap! estado assoc :acao {:erro "Não foi possível falar com a API"})))))


(defn ir-para! [tela]
  (swap! estado assoc :tela tela :mensagem nil)
  (when (= tela :extrato) (buscar-extrato!)))

(defn negociar! []
  (let [{:keys [tipo data ticker quantidade]} @form
        caminho (if (= tipo "compra") "/compra" "/venda")]
    (-> (enviar-json caminho {:data data
                              :ticker (.toUpperCase ticker)
                              :quantidade (js/parseInt quantidade 10)})
        (.then (fn [{:keys [ok dados]}]
                 (if ok
                   (do (swap! estado assoc :mensagem {:tipo :ok :texto "Transação registrada!"})
                       (swap! form assoc :ticker "" :quantidade "")
                       (carregar!))
                   (swap! estado assoc :mensagem
                          {:tipo :erro :texto (or (:erro dados) "Não foi possível registrar")}))))
        (.catch (fn [_]
                  (swap! estado assoc :mensagem
                         {:tipo :erro :texto "Não foi possível falar com a API"}))))))


;; Funções puras

(defn moeda [n]
  (.toLocaleString (or n 0) "pt-BR" #js {:style "currency" :currency "BRL"}))

(defn valor-compacto [n]
  (.toLocaleString (or n 0) "pt-BR"
                   #js {:style "currency" :currency "BRL" :notation "compact"}))

(defn formulario-valido? [{:keys [data ticker quantidade]}]
  (boolean (and (seq data) (seq ticker) (pos? (js/parseInt quantidade 10)))))

(defn totais-periodo [transacoes]
  (reduce (fn [acc {:keys [tipo total]}]
            (case tipo
              "compra" (update acc :compras + total)
              "venda"  (update acc :vendas + total)
              acc))
          {:compras 0 :vendas 0}
          transacoes))

(def cores ["#8b5cf6" "#34d399" "#f59e0b" "#38bdf8" "#f472b6" "#a3e635"])
(def circunferencia (* 2 js/Math.PI 40))

(defn investido-por-ticker [transacoes]
  (reduce (fn [acc {:keys [tipo ticker total]}]
            (update acc ticker (fnil (if (= "compra" tipo) + -) 0) total))
          {}
          (filter :ticker transacoes)))

(defn fatias [investido]
  (let [total   (reduce + (map val investido))
        fracoes (map (fn [[ticker valor]] [ticker (/ valor total)]) investido)
        inicios (reductions + 0 (map second fracoes))]
    (map (fn [[ticker fracao] inicio cor]
           {:ticker ticker :fracao fracao :inicio inicio :cor cor})
         fracoes inicios (cycle cores))))


;; Componentes: início


(defn cartao-saldo []
  (let [saldo (:saldo @estado)]
    [:div.cartao
     
     [:span.rotulo "Total investido"]
     [:h2.valor (moeda (:saldo saldo))]
     [:div
      (map (fn [[ticker qtd]]
             ^{:key ticker} [:span.chip (str (name ticker) " · " qtd)])
           (:posicoes saldo))]]))

(defn saldo-compacto []
  [:p.saldo-compacto "Investido: " [:strong (moeda (get-in @estado [:saldo :saldo]))]])

(defn atalhos []
  [:div.atalhos
   [:button {:on-click #(do (swap! form assoc :tipo "compra") (ir-para! :negociar))}
    "Comprar"]
   [:button {:on-click #(do (swap! form assoc :tipo "venda") (ir-para! :negociar))}
    "Vender"]
   [:button {:on-click #(ir-para! :consultar)} "Consultar"]])

(defn item-transacao [{:keys [tipo data ticker total]}]
  (let [compra? (= "compra" tipo)]
    [:li.item {:class (if compra? "compra" "venda")}
     [:div
      [:strong ticker]
      [:small (str (if compra? "Compra" "Venda") " · " data)]]
     [:div.total (str (if compra? "+ " "- ") (moeda total))]]))

(defn lista-transacoes []
  (let [transacoes (:transacoes @estado)]
    [:section
     [:h3 "Últimas transações"]
     (if (empty? transacoes)
       [:p.vazio "Nenhuma transação ainda."]
       [:ul.lista
        (map-indexed (fn [i t] ^{:key i} [item-transacao t])
                     (take 5 transacoes))])]))

;; Componentes: negociar
(defn campo [rotulo chave atributos]
  [:label.campo
   [:span rotulo]
   [:input (merge {:value (get @form chave)
                   :on-change #(swap! form assoc chave (.. % -target -value))}
                  atributos)]])

(defn lista-mercado []
  (let [acoes (:mercado @estado)]
    [:ul.lista.mercado
     (cond
       (nil? acoes)   [:li.vazio "Carregando..."]
       (empty? acoes) [:li.vazio "Nenhuma ação encontrada."]
       :else (map (fn [{:keys [codigo nome preco valor-mercado]}]
                    ^{:key codigo}
                    [:li.item.clicavel
                     {:on-click #(do (swap! form assoc :ticker codigo)
                                     (swap! estado assoc :mercado-aberto? false))}
                     [:div [:strong codigo] [:small nome]]
                     [:div.direita
                      [:div (moeda preco)]
                      [:small (valor-compacto valor-mercado)]]])
                  acoes))]))

(defn tela-negociar []
  (let [tipo (:tipo @form)
        mensagem (:mensagem @estado)]
    [:section
     [:h3 "Negociar"]
     [:div.segmento
      (map (fn [[valor rotulo]]
             ^{:key valor}
             [:button {:class (when (= valor tipo) "ativo")
                       :on-click #(swap! form assoc :tipo valor)}
              rotulo])
           [["compra" "Comprar"] ["venda" "Vender"]])]
     [campo "Data" :data {:type "date"}]
     [:button.link {:on-click #(alternar-mercado!)}
      (if (:mercado-aberto? @estado) "Ocultar ações" "Ver ações disponíveis")]
     (when (:mercado-aberto? @estado) [lista-mercado])
     [campo "Código da ação" :ticker {:placeholder "PETR4"}]
     [campo "Quantidade" :quantidade {:type "number" :min 1 :placeholder "10"}]
     (when mensagem
       [:p {:class (if (= :ok (:tipo mensagem)) "ok" "erro")} (:texto mensagem)])
     [:button.principal {:disabled (not (formulario-valido? @form))
                         :on-click negociar!}
      (if (= tipo "compra") "Confirmar compra" "Confirmar venda")]]))


;; Componentes: extrato
(defn campo-data [rotulo chave]
  [:label.campo
   [:span rotulo]
   [:input {:type "date"
            :value (get @filtro chave)
            :on-change #(swap! filtro assoc chave (.. % -target -value))}]])

(defn tela-extrato []
  (let [extrato (:extrato @estado)
        {:keys [compras vendas]} (totais-periodo extrato)]
    [:section
     [:h3 "Extrato"]
     [:div.filtro
      [campo-data "De" :inicio]
      [campo-data "Até" :fim]]
     [:button.principal {:on-click buscar-extrato!} "Filtrar"]
     (cond
       (nil? extrato)   [:p.vazio "Carregando..."]
       (empty? extrato) [:p.vazio "Nenhuma transação no período."]
       :else [:div
              [:div.totais
               [:span.chip.compra-chip (str "Compras " (moeda compras))]
               [:span.chip.venda-chip (str "Vendas " (moeda vendas))]]
              [:ul.lista
               (map-indexed (fn [i t] ^{:key i} [item-transacao t]) extrato)]])]))


;; Componentes: resumo
(defn rosca [partes]
  [:svg.rosca {:viewBox "0 0 100 100"}
   [:circle {:cx 50 :cy 50 :r 40 :fill "none" :stroke "#2a2342" :stroke-width 14}]
   (map (fn [{:keys [ticker fracao inicio cor]}]
          ^{:key ticker}
          [:circle {:cx 50 :cy 50 :r 40 :fill "none" :stroke cor :stroke-width 14
                    :stroke-dasharray (str (* fracao circunferencia) " " circunferencia)
                    :stroke-dashoffset (- (* inicio circunferencia))
                    :transform "rotate(-90 50 50)"}])
        partes)])

(defn tela-resumo []
  (let [transacoes (:transacoes @estado)
        posicoes   (get-in @estado [:saldo :posicoes])
        investido  (->> (investido-por-ticker transacoes)
                        (filter (fn [[_ valor]] (pos? valor)))
                        (sort-by (fn [[_ valor]] (- valor))))
        total      (reduce + (map val investido))
        partes     (fatias investido)
        {:keys [compras vendas]} (totais-periodo transacoes)]
    [:section
     [:h3 "Resumo"]
     (if (empty? investido)
       [:p.vazio "Registre uma compra para ver o resumo."]
       [:div
        [:div.cartoes
         [:div.mini [:span "Investido"] [:strong (moeda total)]]
         [:div.mini [:span "Transações"] [:strong (count transacoes)]]
         [:div.mini [:span "Maior posição"] [:strong (ffirst investido)]]]
        [:div.grafico
         [rosca partes]
         [:ul.legenda
          (map (fn [{:keys [ticker fracao cor]}]
                 ^{:key ticker}
                 [:li [:span.bolinha {:style {:background cor}}]
                  (str ticker " · " (.toFixed (* 100 fracao) 1) "%")])
               partes)]]
        [:h3 "Posições"]
        [:table.tabela
         [:thead [:tr [:th "Ação"] [:th "Qtd"] [:th "Investido"]]]
         [:tbody
          (map (fn [[ticker valor]]
                 ^{:key ticker}
                 [:tr [:td ticker]
                  [:td (get posicoes (keyword ticker) 0)]
                  [:td (moeda valor)]])
               investido)]]
        [:div.totais
         [:span.chip.compra-chip (str "Compras " (moeda compras))]
         [:span.chip.venda-chip (str "Vendas " (moeda vendas))]]])]))

;; ---------------------------------------------------------------
;; App
;; ---------------------------------------------------------------

(defn linha-dado [rotulo valor]
  [:div.linha [:span rotulo] [:strong valor]])

(defn dados-acao [{:keys [codigo nome ultimo-preco valor-maximo valor-minimo
                          valor-abertura valor-fechamento hora]}]
  [:div.cartao-acao
   [:h2 codigo]
   [:p.nome nome]
   [linha-dado "Último preço" (moeda ultimo-preco)]
   [linha-dado "Máximo do dia" (moeda valor-maximo)]
   [linha-dado "Mínimo do dia" (moeda valor-minimo)]
   [linha-dado "Abertura" (moeda valor-abertura)]
   [linha-dado "Fechamento anterior" (moeda valor-fechamento)]
   [linha-dado "Hora" (.toLocaleString (js/Date. hora) "pt-BR")]])

(defn tela-consultar []
  (let [acao (:acao @estado)]
    [:section
     [:h3 "Consultar ação"]
     [:label.campo
      [:span "Código da ação"]
      [:input {:value (:ticker @consulta)
               :placeholder "PETR4"
               :on-change #(swap! consulta assoc :ticker (.. % -target -value))}]]
     [:button.principal {:disabled (empty? (:ticker @consulta))
                         :on-click consultar!}
      "Consultar"]
     (cond
       (nil? acao)          nil
       (= :carregando acao) [:p.vazio "Carregando..."]
       (:erro acao)         [:p.erro (:erro acao)]
       :else                [dados-acao acao])]))

(defn barra-abas []
  (let [atual (:tela @estado)]
    [:nav.abas
     (map (fn [[tela rotulo]]
            ^{:key tela}
            [:button {:class (when (= tela atual) "ativa")
                      :on-click #(ir-para! tela)}
             rotulo])
          [[:inicio "Início"] [:negociar "Negociar"]
           [:extrato "Extrato"] [:resumo "Resumo"]])]))

(defn app []
  [:div.tela
   [:header
    [:p.ola "Olá"]
    [:h1 "Minha Carteira"]]
   (when-let [erro (:erro @estado)]
     [:p.erro erro])
   (case (:tela @estado)
     :inicio   [:div [cartao-saldo] [atalhos] [lista-transacoes]]
     :negociar [:div [saldo-compacto] [tela-negociar]]
     :extrato  [:div [saldo-compacto] [tela-extrato]]
     :resumo   [:div [saldo-compacto] [tela-resumo]]
     :consultar [:div [saldo-compacto] [tela-consultar]])
   [barra-abas]])

(defn ^:dev/after-load init []
  (carregar!)
  (rdom/render [app] (.getElementById js/document "app")))