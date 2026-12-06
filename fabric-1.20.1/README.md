# Aracna Web Mod — Minecraft 1.20.1 Fabric

Projeto novo para Minecraft Java 1.20.1, Fabric e Java 17.

## O que já está nesta primeira base
- Itens registrados: Lançador de Teia e Luva de Teia.
- Modelos de item iniciais (temporários), com posições de mão configuradas.
- Teclas configuráveis no menu Controles.
- G: ativa/desativa o lançador quando ele está na mão.
- V: alterna entre os seis modos planejados.
- R: tecla reservada para disparo; nesta base informa que o sistema de disparo ainda será conectado.
- F8: esconde/mostra a interface vanilla do Minecraft.
- HUD no canto superior esquerdo com modo e teclas.

## Importante
Esta é a **base inicial**, não a versão completa das mecânicas. Ainda precisam ser implementados e testados:
- Web Swing com física de balanço real, sem puxar o jogador diretamente.
- Teia normal, caminho de teia e expiração de 30 segundos.
- Web Zip e teia rápida com recargas de 1,5 s e 0,7 s.
- Luva com 5 usos, expiração por 2 minutos sem uso e recarga de 1 min 30 s.
- Animações pré-criadas em primeira e terceira pessoa, escalada e pose de cabeça para baixo.
- Renderização customizada das mãos e dos dois lançadores.
- Modo F8 que mantenha as mãos visíveis; nesta base o F8 usa a opção vanilla de ocultar HUD, que normalmente mantém a mão em primeira pessoa.

Os modelos e texturas atuais são provisórios e serão substituídos por modelos 3D finais.

## Como gerar o JAR pelo GitHub (celular)
1. Crie um repositório novo no GitHub.
2. Envie **todos os arquivos e pastas deste projeto**, mantendo a estrutura.
3. Abra a aba **Actions**.
4. Se aparecer uma confirmação para habilitar workflows, confirme.
5. Execute `Build Aracna Web Mod` em **Run workflow**, ou faça um commit na branch `main`.
6. Quando terminar com sucesso, abra a execução e baixe o artefato `Aracna-WebMod-Minecraft-1.20.1-Fabric`.
7. Dentro dele estará o `.jar` para Minecraft 1.20.1 Fabric.

## Ambiente
- Minecraft 1.20.1
- Fabric Loader 0.15.11
- Fabric API 0.92.2+1.20.1
- Java 17
- Fabric Loom 1.5.8
