# Reino dos Saltos

Jogo de plataforma 2D para Android TV / Fire TV / Mi TV Stick e celular, com controle (estilo PlayStation),
controle remoto da TV ou toque na tela. Personagens, fases, músicas e arte são originais.

## O jogo
- Escolha entre **Léo** (herói) e **Aurora** (princesa): mesma força, mesmos poderes.
- **1 ou 2 jogadores** na mesma tela: o 2º controle entra apertando X no mapa.
- **8 fases** num mapa: Campo Florido, Colinas Ventosas, Caverna de Cristal, Ponte das Nuvens,
  Floresta das Abelhas, Pântano Sombrio, Torre de Gelo (subida vertical) e Castelo do Rei Corvo (chefe).
- Poderes: **maçã dourada** (fica grande), **flor de faísca** (atira faíscas), **pena** (plana no ar),
  coração (+1 vida).
- Blocos ?, tijolos que quebram quando grande, molas, plataformas móveis, bandeira do meio da fase,
  3 estrelas escondidas por fase (24 no total), moedas (100 = 1 vida).
- Inimigos: bolota, caracol (vira casco que pode ser chutado), abelha, espinhudo, morcego e o chefe Rei Corvo.
- Progresso salvo automaticamente.

## Controles
| Ação | Controle | Controle remoto | Toque |
|---|---|---|---|
| Andar | analógico esquerdo / direcional | setas | botões ◀ ▶ |
| Pular (segure = mais alto) | X ou bolinha | OK | botão de pulo |
| Correr / soltar faísca | quadrado, triângulo, L1, R1 | Play/Pause | botão de correr |
| Pausa | Options / Start | Menu | botão no canto |

## Compilar
Precisa de: `aapt android-sdk-platform-23 dalvik-exchange apksigner zipalign openjdk-17-jdk`.

    ./build.sh     # gera build/reino-dos-saltos.apk

A chave de assinatura fica em `chave/` e **não** vai para o repositório. Guarde o arquivo
`chave/reino-dos-saltos.jks`: sem ele, uma versão nova não instala por cima da antiga.

## Testes (no PC, sem aparelho)
`desktop/br/reino/desk/Harness.java` roda o jogo com OpenGL sem tela (LWJGL + Mesa) e verifica menus,
mecânicas, dupla, as 8 fases, o chefe, toque e áudio, salvando capturas de tela.
