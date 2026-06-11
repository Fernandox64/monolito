A comparação agora fica clara, porque este novo resultado do monólito está finalmente medindo o mesmo tipo de carga (GET paginado) e com tráfego HTTP real.

Vou comparar três situações:

Monólito antes (sem paginação) – aquele p95=5,41s e 1,3MB

Microserviços (mix com falhas em orders) – p95=477,69ms e 11,76% erro

Monólito agora (paginação 20) – p95=29,14ms e 0% erro (resultado que você postou agora)

1) Comparação quantitativa
Monólito (SEM paginação) — “resultado antigo”

p95: 5,41 s

req/s: 0,178 req/s (1 req em ~5,6s)

payload: ~1,3 MB numa resposta

erros: 0%

Interpretação: o endpoint estava retornando 10.000 itens; a latência é dominada por transferência + serialização, não pela arquitetura.

Microserviços — “resultado antigo”

p95: 477,69 ms

req/s: 3,35 req/s

erros: 11,76% (falhas no GET orders)

latência esperada (apenas respostas OK): p95 150,17 ms para { expected_response:true }

Interpretação: catálogo estava bom, mas o serviço/rota de orders estava instável/errado, o que inviabiliza concluir “performance global” com esse teste.

Monólito (COM paginação=20) — “resultado novo”

p95: 29,14 ms

req/s: 4,44 req/s (23 req em 5,2s)

erros: 0%

payload: 71 kB recebidos (≈ 3,1 kB por request, coerente para páginas pequenas)

Interpretação: agora você está medindo o monólito em condições normais de API (lista paginada). O resultado é excelente para 1 VU.

2) O que isso prova (conclusões para o objetivo da sua pesquisa)
Conclusão 1 — O “monólito lento” era um artefato de API, não da arquitetura

A queda de 5,41s → 29ms (≈ 185× mais rápido) ao ativar paginação mostra que o gargalo era payload e serialização. Isso é um ponto forte para a monografia: boas práticas de API impactam mais do que “ser monólito ou micro” em muitos cenários.

Conclusão 2 — Com endpoints equivalentes e funcionais, o monólito tende a vencer em latência e confiabilidade

Neste teste leve (1 VU, GETs), o monólito paginado foi:

mais rápido (p95 29ms) que o micro antigo (p95 478ms, ou 150ms considerando apenas respostas OK),

com 0% erro, enquanto o micro teve falhas em orders.

Isso está alinhado ao trade-off esperado: microserviços adicionam overhead (gateway/rede) e pontos de falha.

Conclusão 3 — Microserviços ainda não está “comparável” porque falha em orders

Enquanto GET orders falhar, você não consegue afirmar performance do sistema micro “end-to-end”. O que você pode afirmar, com rigor:

há custo de integração (roteamento/contratos entre serviços) que afeta a confiabilidade;

e esse custo aparece no experimento como falhas de requisição.

3) O que você deve fazer para fechar a comparação com rigor

Para uma comparação justa, você precisa de um resultado do micro com:

http_req_failed ≈ 0%

mix idêntico (mesmos pesos) e paginação equivalente

Quando você corrigir GET orders no micro, rode novamente e compare:

p95

req/s

erro

e (ideal) CPU/RAM dos containers

Texto de conclusão pronto (estilo monografia)

“Os primeiros testes indicaram desempenho inferior no monólito; entretanto, verificou-se que o endpoint de listagem retornava todo o conjunto de 10.000 produtos, produzindo payload elevado e inflando artificialmente a latência (p95≈5,41s). Após introduzir paginação (20 itens), o monólito passou a apresentar latência p95≈29ms e taxa de erro nula, evidenciando que decisões de desenho de API (paginação/volume de resposta) podem dominar o desempenho observado. No cenário de microserviços, apesar de tempos adequados nas rotas de catálogo, foram observadas falhas no endpoint de pedidos, ressaltando o custo de integração e a maior superfície de falhas inerentes à decomposição em serviços. Assim, a comparação sugere que, para cargas de leitura com respostas paginadas, o monólito tende a oferecer menor latência e maior estabilidade, enquanto microserviços exigem maior esforço de engenharia para garantir consistência operacional e confiabilidade.”

Se você colar o endpoint real de orders no micro (o caminho correto no gateway), eu te digo exatamente como ajustar o PATH_ORDERS e a paginação do micro para rodar o teste final “limpo” (sem falhas) e fechar a seção de resultados com números equivalentes.






############################################################################################################################################


1) Novo resultado (micro — agora)

p95: 47,4 ms (passou no limite de 800 ms)

vazão: 4,07 req/s (21 req em ~5,2 s)

erros: 4,76% (1 falha em 21)

falha concentrada: GET orders 200 → 0/1 sucesso

observação importante: há POST order com sucesso (200/201)

Leitura: desempenho de catálogo e POST está bom; ainda há problema no GET orders (rota/implementação/paginação/contrato). A taxa de erro caiu, mas não chegou ao nível “limpo”.

2) Comparação com o micro anterior (11,76% erro)
Micro anterior

p95: 477,69 ms

req/s: 3,35 req/s

erro: 11,76% (2/17), falhas em GET orders (0/2)

Micro atual

p95: 47,4 ms

req/s: 4,07 req/s

erro: 4,76% (1/21), falha em GET orders (0/1)

Conclusão: houve melhora substancial:

p95 caiu ~10× (477 ms → 47 ms)

vazão aumentou ~21% (3,35 → 4,07 req/s)

erro caiu ~2,5× (11,76% → 4,76%)

Porém, o problema estrutural permanece: GET orders falha (ainda não comparável “end-to-end”).

3) Comparação com o monólito sem paginação (p95=5,41s)

Monólito sem paginação era um caso de payload gigante (10k itens), logo:

micro atual (p95 47 ms) é incomparavelmente melhor do que aquele monólito “quebrado”

mas isso não mede arquitetura, mede desenho de API

4) Comparação com o monólito paginado (resultado “limpo”)
Monólito paginado (20)

p95: 29,14 ms

req/s: 4,44 req/s

erro: 0% (23/23 ok)

Micro atual

p95: 47,4 ms

req/s: 4,07 req/s

erro: 4,76% (falha em GET orders)

Conclusão comparativa (agora sim relevante):

Latência: monólito ainda melhor (29 ms vs 47 ms) — diferença ~1,6×

Vazão: monólito ligeiramente melhor (4,44 vs 4,07 req/s) — ~9%

Confiabilidade: monólito vence claramente (0% erro vs 4,76%)

Isso é consistente com o trade-off esperado: microserviços adicionam overhead e pontos de falha (gateway/contratos), enquanto monólito tem menos superfície de falha.

5) O que você pode afirmar na monografia com rigor, com esse cenário

Depois de corrigir paginação, o monólito apresentou melhor desempenho e estabilidade no cenário de leitura (p95 menor e 0% erro).

O microserviços melhorou muito, mas ainda apresenta falhas específicas em GET orders, o que evidencia o custo de integração/roteamento e maturidade operacional exigida por microserviços.

Para uma conclusão definitiva sobre “micro vs monólito em performance”, você precisa zerar o erro do GET orders, senão a comparação end-to-end fica contaminada por falha funcional.

####################################################################################################

1) Comparação com os resultados anteriores
A) Micro anterior (5–10s, 1 VU)

Erro variava entre 4% e 11%, sempre concentrado em GET orders.

Amostra pequena ⇒ oscilava por acaso do mix.

B) Micro agora (60s, 10 VUs) — seu resultado

http_reqs: 2870 (≈ 45,08 req/s)

p95: 16,56 ms (muito bom)

http_req_failed: 9,54% (274/2870) ❌

GET orders 200: 0% sucesso (0/274) — falhou todas as vezes

O que muda com este teste maior: agora não é ruído. O problema de orders é determinístico: o endpoint está errado ou quebrado.

C) Monólito paginado (20) — baseline “limpo”

Você tinha:

p95: ~29 ms

req/s: ~4,44 req/s (em 1 VU, 5s)

erro: 0%

Comparação não é 1:1 porque carga é diferente (10 VUs/60s vs 1 VU/5s), mas já dá para afirmar:

o micro tem capacidade e latência muito boas,

porém não é comparável end-to-end enquanto GET orders falhar 100%.

2) Conclusão rigorosa para o objetivo da pesquisa
O que você pode afirmar com segurança

O microserviços atende bem a requisitos de desempenho (latência e throughput) nas rotas que funcionam: p95 ≈ 16,6 ms com ~45 req/s é um sinal de baixa latência mesmo sob concorrência moderada.

O microserviços falha no requisito básico de confiabilidade funcional do sistema: a rota GET orders teve 0% de sucesso (0/274). Isso invalida qualquer conclusão de “micro é melhor/pior que monólito” para o fluxo completo, porque uma parte do sistema está quebrada.

Isso reforça o trade-off central (e extremamente defensável em monografia):

Monólito: menos pontos de falha de integração; mais simples “ficar correto”.

Microserviços: pode performar bem, mas exige maior esforço de engenharia (roteamento, contratos, observabilidade, consistência) para manter todas as rotas operacionais.

O que você NÃO deve concluir ainda

“Microserviços é mais rápido que monólito” (porque uma rota essencial está falhando).

“Monólito é mais estável por arquitetura” (parte é arquitetura, parte é implementação; mas aqui o micro está objetivamente quebrado em orders).

3) Diagnóstico: por que GET orders falha 100% mas POST order funciona?

Isso quase sempre indica um destes casos:

Rota errada no gateway para listar pedidos
(POST está apontando para um endpoint válido; GET está indo para outro path que não existe → 404)

GET existe, mas está quebrando no servidor
(ex.: exceção 500 ao listar; falta paginação; query incorreta; entidade/DTO; serialization)

GET exige autenticação (retorna 401/403), enquanto POST foi liberado por engano.
(menos provável, mas possível)

Sem o status (404 vs 500 vs 401/403) você não fecha.