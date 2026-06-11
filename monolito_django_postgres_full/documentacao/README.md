# Documentacao - Execucao Rapida

## 1) Subir ambiente Docker

```bash
docker compose up -d --build web
```

## 2) Rodar testes automatizados (apps catalog e orders)

```bash
docker compose exec -T web sh -lc "python app/manage.py test catalog orders -v 2"
```

Resultado esperado atual: `Ran 4 tests ... OK`.

## 3) Gerar PDF da documentacao em LaTeX

```bash
pdflatex -interaction=nonstopmode -output-directory=documentacao documentacao\\melhorias_monografia.tex
pdflatex -interaction=nonstopmode -output-directory=documentacao documentacao\\melhorias_monografia.tex
```

A segunda execucao garante sumario/links atualizados.

## 4) Arquivos principais

- Fonte LaTeX: `documentacao/melhorias_monografia.tex`
- PDF gerado: `documentacao/melhorias_monografia.pdf`
- Painel HTML de resultados: `/results/`
- API JSON do painel: `/api/results/`
- Snapshot de dados comparativos: `app/app/data/results_snapshot.json`

## 5) Atualizar dados para comparar com microservicos

1. Abra `app/app/data/results_snapshot.json`.
2. Preencha os campos `microservices` nas tabelas e no bloco `summary`.
3. Adicione um novo item em `runs` com o identificador da execucao.
4. Recarregue `/results/` no navegador.

## 6) Encerrar ambiente (opcional)

```bash
docker compose down
```
