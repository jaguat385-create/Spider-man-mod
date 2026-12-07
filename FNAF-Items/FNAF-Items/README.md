# FNAF Items — Minecraft 1.20.1 Forge

Projeto Forge 1.20.1 / Java 17.

## Implementado nesta etapa
- Aba própria no Criativo com a lanterna como ícone.
- Blocos Alavanca e Porta, com estados persistentes ligado/desligado e aberto/fechado.
- Graveto vermelho: clique direito na alavanca e depois na porta para gravar a ligação no mundo.
- Alavanca ligada envia a ação à porta conectada.
- Lanterna alterna com clique direito, reproduz o som e muda a textura entre ligada/desligada.
- Feixe visual direcional em partículas, seguindo a direção da câmera.
- Feixe com brilho visual reduzido antes de 5 blocos, intensidade máxima entre 5 e 15 blocos e queda gradual até 22 blocos.
- Falha visual da lanterna a cada 6,5 segundos, durante 0,3 segundo.
- Cooldowns de interação ajustados aos arquivos de áudio medidos na build: alavanca 0,71 s, porta 2,25 s e lanterna 0,13 s.
- MP3 convertidos para OGG automaticamente no workflow.

## Ainda em desenvolvimento
- A luz atual é um feixe visual de partículas; ela ainda não altera a iluminação real dos blocos. Para luz dinâmica real no Forge é necessário implementar um sistema de iluminação dinâmica próprio ou integrar uma biblioteca compatível.
- Renderização do fio vermelho entre os blocos, somente enquanto o graveto estiver na mão.
- Conversão dos modelos Bedrock/mesh do Blockbench e reprodução das animações fornecidas no mundo. Os arquivos originais .bbmodel e animation.json continuam preservados no repositório.
- Testes no cliente Minecraft Forge 1.20.1.

## Build
O GitHub Actions compila o mod e publica o JAR como artifact quando a compilação terminar com sucesso.
