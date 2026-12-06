# Sabores d'Avó · Avaliação (Android)

App de avaliação em modo quiosque para tablet Android (Android 8 a 17).

## Compilar e instalar
1. Abra esta pasta no **Android Studio** (File › Open). Deixe-o sincronizar; se sugerir atualizar o AGP/SDK, aceite.
2. Ligue o tablet por USB com a *Depuração USB* ativa e carregue em **Run ▶**,
   ou use **Build › Generate APKs** e copie o `app-debug.apk` para o tablet.

## Utilização
- Os clientes tocam num dos 4 emojis. Em "Razoável" e "Precisa Melhorar" é perguntado (opcionalmente) o que melhorar.
- **Área reservada:** mantenha o dedo 3 segundos no canto superior esquerdo › PIN (inicial **1234**).
  Lá vê os resultados (hoje / 7 dias / 30 dias / tudo), exporta CSV para Transferências, muda o PIN e apaga dados.
- **Bloquear o tablet na app:** na área reservada toque em "Bloquear tablet". O Android pede confirmação
  (afixação de ecrã). Ative antes em Definições › Segurança › *Afixação de apps*.
- **Abrir sozinha ao ligar:** carregue no botão Início e escolha esta app como ecrã inicial "Sempre".

Os dados ficam guardados só no tablet. Desinstalar a app apaga-os, por isso exporte o CSV antes.

O ecrã está em `app/src/main/assets/index.html`. Para mudar textos ou cores, edite esse ficheiro.
