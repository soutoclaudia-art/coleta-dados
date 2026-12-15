# Terra de Blocos

Jogo de blocos em 3D (construir, minerar, sobreviver) para Fire TV Stick 4K e Mi TV Stick 4K.
Dois modos: **Criativo** (blocos infinitos, voo, sem dano) e **Sobrevivência** (vida, fome,
criação de ferramentas, Capivaras de dia e Sombras à noite). Música e efeitos sonoros são
gerados pelo próprio jogo, sem arquivos de áudio.

## Instalar na TV (sideload)

1. Na TV: **Configurações > Minha Fire TV (ou Preferências do dispositivo) > Opções do
   desenvolvedor > Apps de fontes desconhecidas** e permita o app que fará a instalação.
2. Copie `terra-de-blocos.apk` para a TV por um destes caminhos:
   - **ADB** (PC ou celular na mesma rede, com depuração ADB ligada na TV):
     `adb connect IP_DA_TV` e depois `adb install -r terra-de-blocos.apk`
   - App **Send Files to TV** (celular → TV) e abrir o arquivo com um gerenciador de arquivos.
   - App **Downloader**, se o APK estiver em um link público.
3. O jogo aparece na lista de apps como **Terra de Blocos**.

Atualizações precisam ser assinadas com a mesma chave (`chave/terra-de-blocos.jks`). Sem ela,
é preciso desinstalar a versão anterior, o que apaga os mundos salvos.

## Controles

**Controle estilo PlayStation:** analógico esquerdo anda, direito olha; X pula; Bola desce
(no voo); R2 quebra/ataca; L2 coloca/come; L1/R1 trocam o item; Quadrado abre a mochila;
Triângulo liga o voo (Criativo); Options pausa. Se os botões vierem trocados, use
**Configurar controle** no menu.

**Controle remoto da TV:** ▲▼ anda, ◀▶ vira, OK entra no modo mira; na mira, OK coloca
(toque) ou quebra (segure). Voltar abre o menu rápido.

## Compilar

```
sudo apt-get install aapt android-sdk-platform-23 dalvik-exchange apksigner zipalign openjdk-17-jdk
./build.sh            # gera build/terra-de-blocos.apk
```

## Estrutura

- `src/core` — jogo em Java puro: mundo, física, regras, renderizador OpenGL ES 2.0, interface, áudio.
- `src/android` — Activity, ponte OpenGL, desenho da interface em Canvas, entrada e áudio do Android.
- `desktop` — teste automatizado no PC: roda o mesmo renderizador via Mesa (sem tela), simula
  controle remoto e gamepad e salva capturas.
