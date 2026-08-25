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

A geração permanece realmente aleatória dentro dos filtros escolhidos, sem algoritmo adicional de harmonia.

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

### Evoluções futuras

- adicionar um seletor visual de cor;
- permitir restringir os resultados a um set específico.
