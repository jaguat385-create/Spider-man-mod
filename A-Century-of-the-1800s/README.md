# A Century of the 1800s

Mod para Minecraft Java 1.21.1 com NeoForge, ambientado no Sertão Baiano do século XIX.

## Configuração inicial
- Minecraft: 1.21.1
- Loader: NeoForge 21.1.x
- Java: 21
- Mod ID: acentury1800s
- Pacote: com.acentury1800s

## Conceito
O jogador chega por uma estrada de terra, a cavalo e com uma carroça, em um mundo personalizado inspirado no Sertão Baiano. O cenário terá Caatinga, povoados históricos parcialmente abandonados, fazendas, igrejas, casas de taipa, animais, agricultura, comércio, documentos e narrativa ambiental.

## Estrutura de desenvolvimento
- `world/`: biomas, terreno e geração do mundo
- `block/`: blocos e materiais
- `item/`: itens e ferramentas
- `entity/`: animais, NPCs e carroça
- `structure/`: casas, igrejas, fazendas e povoados
- `cinematic/`: cena inicial de chegada
- `data/` e `assets/`: dados e recursos do Minecraft

## Build
O workflow `.github/workflows/build-century.yml` compila este projeto separadamente do mod FNAF que já existe na raiz do repositório.
