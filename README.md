# Separação de Pedidos — app mobile (PWA)

App mobile para despacho, separação, pendências, conferência, finalizados e cancelados.
Usa o Supabase (projeto basediaria, schema `staging`, funções `fn_pick_*`) com login do portal.

Publicado via GitHub Pages: https://wagnermjs-collab.github.io/separacao-mobile/

## App Android (Kotlin)

Código nativo em `android/` (Jetpack Compose + Supabase, mesmas funções `fn_pick_*`).
Cada push em `android/` gera o APK pelo GitHub Actions e publica em
https://github.com/wagnermjs-collab/separacao-mobile/releases/download/apk-latest/Separacao.apk

## Expedição

Planejamento de cargas, carregamento com leitura dos volumes e romaneio, em `expedicao/`
(mesmo login; funções `fn_exp_*` no schema `staging`).

Publicado em https://wagnermjs-collab.github.io/separacao-mobile/expedicao/

A etiqueta térmica traz o código de barras CODE128 `LOJA-DAV-VOLUME` (ex.: `90-34766-1`),
lido no carregamento da Expedição.

## App Entregas (motorista)

App Android nativo do motorista, em `android-entregas/`: cargas do motorista, iniciar rota,
rastreio só durante a rota e o expediente (notificação fixa), baixa com foto do canhoto e/ou
assinatura, e encerramento da rota. O mapa da frota fica na aba **Rastreio** da Expedição.

APK: https://github.com/wagnermjs-collab/separacao-mobile/releases/download/entregas-apk-latest/Entregas.apk
