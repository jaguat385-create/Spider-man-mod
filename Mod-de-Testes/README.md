# Mod de Testes

Projeto independente para experimentar conteúdo de Minecraft antes de integrá-lo aos mods principais.

## Ambiente
- Minecraft Java 1.21.1
- NeoForge 21.1.268
- Java 21
- Mod ID: `moddetestes`

## Conteúdo
- **Bloco de Teste:** bloco sólido para validar modelo, textura, resistência e colisão.
- **Bloco sem Colisão:** bloco atravessável para testar propriedades e colisões.
- **Item de Teste:** item simples para testar registro e modelos de item.
- **Filtro de Barro:** bloco 3D com a geometria e textura enviadas no Blockbench. A hitbox foi configurada no código a partir do grupo Hitbox e esse grupo foi removido do modelo renderizado.
- **Baldes de Teste:** versões vazia e com água, usando o modelo 3D e as duas texturas enviadas.

Os conteúdos aparecem na aba **Utilidades** do inventário criativo. Não foi criada uma aba própria para o mod.

## Compilar
Abra esta pasta como projeto Gradle ou execute, com Java 21 instalado:

```bash
gradle --no-daemon build
```

O JAR será gerado em `build/libs/moddetestes-0.1.0.jar`.

Este projeto é separado de `A-Century-of-the-1800s/` e `FNAF-Items/`.
