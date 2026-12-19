# EmojiTube Kids

App Android (Kotlin + Jetpack Compose) para buscar vídeos do YouTube usando emojis.

## Como abrir e rodar
1. Android Studio (Ladybug ou mais novo) → **Open** → pasta `EmojiTubeKids`.
2. Aguarde o *Gradle Sync* (precisa de internet na primeira vez). JDK 17+ (o do Android Studio serve).
3. Conecte o aparelho (depuração USB) e clique em **Run**, ou gere o APK em
   **Build > Build APK(s)** e instale no Poco/Pad.
   Para um APK de release instalável direto: **Build > Generate Signed App Bundle / APK**
   (o `release` já está configurado para assinar com a chave de debug).

Compatível com Android 8.0+ (API 26), celulares e tablets (Poco C85, Poco C75, Xiaomi Pad 2 e outros).

## Recursos
- Teclado com ~1.900 emojis (todas as categorias + bandeiras), só os que o aparelho consegue desenhar.
- Aba ⭐ **Mais usados** abre primeiro (completa com emojis comuns até o uso gerar dados).
- Segure um emoji com variações de tom de pele para escolher o tom.
- **Cada toque fala o nome do emoji em português** (voz do Android, pt-BR).
- Histórico de buscas (toque para repetir).
- Resultados em grade de miniaturas grandes; o vídeo toca **dentro do app** (nunca abre o app do YouTube).
- Com ou sem conta Google.
- PIN numérico (4–6 dígitos) protege as configurações; 5 erros bloqueiam por 60 s.

## Chave de API do YouTube (recomendado)
Sem chave o app usa um modo alternativo experimental (pode quebrar se o YouTube mudar o site).
Com chave a busca é oficial, com busca segura e só vídeos que podem ser exibidos no app:
1. console.cloud.google.com → criar projeto → ativar **YouTube Data API v3**.
2. Credenciais → **Criar chave de API**.
3. No app: engrenagem ⚙️ → PIN → cole a chave. (Cota gratuita: ~100 buscas/dia.)

## Pontos de atenção
- **Voz**: precisa do motor "Serviços de fala do Google" com voz em português instalada
  (Config. do Android → Idioma → Saída de texto para fala).
- **Login Google** dentro de apps às vezes é bloqueado pelo Google; o app funciona sem conta.
- **Player**: se algum vídeo mostrar erro, ative "Modo compatibilidade" nas configurações.
- **Fixar tela**: ative a fixação de tela no Android e use o botão nas configurações para a criança não sair do app.
- Esqueceu o PIN? Limpe os dados do app (Config. do Android → Apps → EmojiTube Kids).

## Ideias para evoluir
Falar a busca inteira, tempo limite de uso, vídeos favoritos, lista de canais permitidos,
modo offline com vídeos baixados, painel de estatísticas para pais.

## Versão 1.1
- Tela de boas-vindas na primeira abertura depois de instalar, com as instruções principais.
- O mesmo conteúdo fica em **Configurações > Sobre o aplicativo**. Enquanto não houver PIN, aparece também um ícone de informação na tela inicial.
