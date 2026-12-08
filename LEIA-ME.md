# Minimal Launcher para Fire TV

Todos os arquivos estão soltos nesta pasta (sem subpastas).

## 1. Subir no GitHub
1. Crie um repositório e envie todos os arquivos desta pasta, **exceto** `build.yml`.
2. No GitHub: **Add file → Create new file**, digite o nome
   `.github/workflows/build.yml` (as barras criam as pastas) e cole o conteúdo de `build.yml`.
   O GitHub só executa workflows dentro dessa pasta.
3. Aba **Actions** → "Build APK" → o APK fica em **Artifacts** (MinimalLauncher-apk).

## 2. Instalar na Fire TV (ADB)
Fire TV: Configurações → Minha Fire TV → Opções do desenvolvedor → Depuração ADB e Apps de fontes desconhecidas.

    adb connect IP_DA_FIRE_TV:5555
    adb install -r MinimalLauncher-release.apk

O app aparece na lista de apps. Para ele responder ao botão Home:

    adb shell pm disable-user --user 0 com.amazon.tv.launcher

Reverter (volta ao launcher da Amazon):

    adb shell pm enable com.amazon.tv.launcher

Instale o launcher ANTES de desativar o da Amazon. Em atualizações do Fire OS o launcher original pode reativar sozinho.

## Controle remoto
- OK: abrir app | segurar OK ou botão Menu: fixar, mover, info, ocultar, desinstalar
- Barra inferior: Configurações, Wi-Fi, Bluetooth, Som, Tela, Aplicativos, Espelhamento, Busca, Armazenamento, Data e hora, Idioma, Acessibilidade, Sobre/Reiniciar, Ocultos

## Diferenças entre versões
- Fire OS 5/6 (API 22-25), 7 (API 28), 8 (API 30): FireTvSystemHelper.kt tenta cada tela em ordem e cai nas Configurações se a tela direta não existir.
- "Recentes" e "Reiniciar" direto não são permitidos a apps comuns; Sobre / Reiniciar abre a tela do aparelho.
