# A Century of the 1800s

Mod para Minecraft Java 1.21.1 com NeoForge, ambientado no Sertão Baiano durante o Brasil Império (1822–1889).

## Configuração
- Minecraft: 1.21.1
- Loader: NeoForge 21.1.x
- Java: 21
- Mod ID: `acentury1800s`
- Pacote: `com.acentury1800s`

## Conceito
O jogador chega por uma estrada de terra, a cavalo e com uma carroça, em um mundo personalizado inspirado no Sertão Baiano. O cenário terá Caatinga, povoados históricos parcialmente abandonados, fazendas, igrejas, casas de taipa, animais, agricultura, comércio, documentos e narrativa ambiental.

## Plano de desenvolvimento
1. **Fundação:** validar a compilação, inicialização e estrutura do mod.
2. **Ambiente:** terreno, bioma da Caatinga, solo, vegetação e rochas.
3. **Construções:** casas, fazendas, igrejas e povoados.
4. **Entidades:** animais, NPCs, cavalo e carroça.
5. **Jogabilidade:** agricultura, comércio, itens e documentos.
6. **Abertura cinematográfica:** chegada pela estrada a cavalo e com carroça.
7. **Testes:** corrigir erros e validar o conteúdo no jogo.

## Organização do projeto
- `src/main/java/com/acentury1800s/`: código Java.
- `src/main/resources/`: metadados e recursos do mod.
- `src/generated/resources/`: recursos gerados durante o desenvolvimento.

O projeto fica isolado nesta pasta e possui compilação própria pelo workflow `.github/workflows/build-century.yml`, sem alterar o projeto FNAF.


## Bancada artesanal
A bancada artesanal não abre uma interface. O jogador coloca um bloco de Terra Seca na bancada e usa um Cântaro com Água para preparar barro. O barro pronto pode ser recolhido diretamente. O cântaro com água é consumido no processo e devolve um Cântaro Vazio. Os blocos Mandacaru e Xique-xique foram adicionados como cactos sólidos da Caatinga.
