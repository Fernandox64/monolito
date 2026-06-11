Charts mínimos para deploy em Kubernetes. Exemplo de uso:

```bash
kubectl create namespace demo
helm install catalog ./helm/catalog --namespace demo
helm install orders  ./helm/orders  --namespace demo
helm install gateway ./helm/gateway --namespace demo
helm install ui      ./helm/ui      --namespace demo
```
Ajuste valores em `values.yaml` (imagens, envs, portas).
