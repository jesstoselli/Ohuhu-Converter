# Roadmap

O Ohuhu Converter continuará sendo um aplicativo comunitário, offline e compartilhado entre Android e iOS. Este roadmap registra direções já discutidas, sem representar compromisso com datas ou ordem rígida de lançamento.

## MVP — concluído

- Conversão e busca por código Ohuhu atual, código antigo, referência Copic ou nome;
- detalhes da cor com valores digitais, referências e participação em sets;
- navegação pelas cores dos 15 sets cadastrados;
- interface em português e inglês conforme o idioma do aparelho;
- tema claro, identidade visual Ohuhu, splash screen e ícone do app;
- catálogo e funcionalidades totalmente offline.

## Palette — concluída

Adicionar uma segunda área ao app por meio de uma barra de navegação inferior com as abas **Converter** e **Palette**.

A aba Palette permite:

- gerar paletas aleatórias usando apenas marcadores presentes no catálogo;
- permitir escolher a quantidade de cores;
- restringir o sorteio a um set específico;
- filtrar por estilo de cor: Pastel, Cold, Warm, Summer, Spring, Winter, Fall, Vintage, Neon, Blue, Red/Pink, Yellow/Orange, Green e Purple;
- classificar cores a partir dos valores RGB/HEX derivados para um espaço perceptual, com categorias que podem se sobrepor;
- tratar Summer, Spring, Winter e Fall como atmosferas visuais sazonais, não como análise de coloração pessoal;
- evitar a repetição da mesma caneta dentro da paleta;
- oferecer um cadeado por posição para preservar cores enquanto apenas as demais são sorteadas novamente;
- limpar a paleta e todos os cadeados quando quantidade, set ou estilo forem alterados.

A geração aleatória permanece como comportamento padrão dentro dos filtros escolhidos.

## Paletas favoritas — concluído

- salvar paletas completas como favoritas no próprio aparelho;
- nomear opcionalmente e impedir duplicatas;
- visualizar, reutilizar e remover paletas salvas;
- restaurar filtros e cores bloqueadas na aba Palette;
- manter todo o armazenamento offline em Android e iOS.

## Melhoria de navegação — sets — concluída

- adicionar uma aba **Sets** à navegação inferior;
- manter no **Converter** a busca por código ou nome e a busca pela cor HEX mais próxima;
- concentrar na aba Sets a navegação pelas cores de cada conjunto;
- Tornar as pills de sets da tela de detalhes clicáveis;
- ao selecionar uma pill, abrir diretamente o conjunto correspondente na aba Sets.

## Busca por proximidade — concluída

- receber uma cor HEX e encontrar os cinco marcadores Ohuhu digitalmente mais próximos;
- comparar as cores no espaço perceptual CIE Lab usando CIEDE2000;
- exibir código atual, código antigo, referências direcionais Copic e distância ΔE;
- funcionar totalmente offline em Android e iOS;
- deixar explícito que a proximidade digital não garante o mesmo resultado da tinta no papel.

## Minha Coleção e paleta em progresso — concluída

Minha Coleção representa os marcadores que a pessoa possui e permanece separada das paletas favoritas.

- marcar ou desmarcar marcadores individuais e sets inteiros como pertencentes à coleção;
- manter a coleção armazenada localmente e disponível offline em Android e iOS;
- filtrar a navegação pelos sets e a geração de paletas para usar apenas marcadores da coleção;
- adicionar um marcador a uma paleta em progresso diretamente pela tela de detalhes;
- manter a paleta em progresso enquanto a pessoa navega, pesquisa códigos ou procura uma cor por HEX;
- limitar a montagem manual a oito marcadores e impedir cores duplicadas;
- permitir remover cores ou limpar toda a paleta em progresso;
- salvar a composição final como uma paleta favorita.

## Exportação e compartilhamento de paletas — concluída

- exportar paletas de uma a oito cores como PNG vertical de 1080 × 1350;
- incluir identidade visual Ohuhu, título, amostras, nomes, códigos e aviso sobre diferenças no papel;
- salvar diretamente em Fotos/Galeria e compartilhar pelos recursos nativos de Android e iOS;
- funcionar tanto para paletas favoritas quanto para a paleta em progresso;
- manter a geração e o compartilhamento totalmente offline, com interface em português e inglês.

## Harmonias opcionais — concluída

- manter a geração aleatória como padrão, com paletas de três a oito cores;
- oferecer harmonias análoga, complementar e monocromática com três a seis cores;
- usar a primeira cor travada como base da harmonia;
- respeitar todos os cadeados e os filtros de set, estilo e Minha Coleção;
- usar variações tonais quando a cor-base for neutra.

## Cores dominantes de fotos — concluída

- escolher uma imagem da Galeria/Fotos ou tirar uma foto em Android e iOS;
- extrair offline até oito cores dominantes da imagem completa usando median cut;
- encontrar para cada cor o marcador distinto mais próximo com a comparação CIEDE2000 já existente;
- comparar lado a lado a cor da foto e a cor digital do marcador e abrir seus detalhes;
- descartar marcadores duplicados sem completar artificialmente o resultado;
- manter foto, pixels e resultados somente em memória, sem percentuais ou persistência.

### Evoluções futuras

As próximas evoluções serão priorizadas na ordem abaixo.

## Outras evoluções

- adicionar um seletor visual de cor à busca por proximidade;
- permitir recortar uma região da foto ou selecionar manualmente um ponto antes da análise;
- adaptar a interface ao iPadOS com largura máxima de conteúdo, navegação responsiva, grades e layouts em múltiplas colunas, incluindo Split View e Stage Manager;
- restringir os resultados de proximidade a um set específico ou aos marcadores de Minha Coleção;
- comparar sets, destacando cores repetidas, exclusivas e quantos novos marcadores cada set adicionaria à coleção;
- manter um histórico temporário das últimas paletas geradas sem salvá-las automaticamente como favoritas.
