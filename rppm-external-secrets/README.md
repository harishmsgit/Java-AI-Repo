# RPPM-External-Secrets (config service)

Keeps every client id, client secret, database URL and password in **AWS SSM Parameter Store**
and syncs them into Kubernetes secrets with the External Secrets Operator. No secret is in any repo,
image or Helm values file.

```
AWS SSM  /retirement-plan/<env>/...  --(ESO, IRSA read-only)-->  Kubernetes Secret  --envFrom-->  pod env vars
```

| Folder | What |
|---|---|
| `terraform/` | Declares all SSM parameters per env (placeholder values, `ignore_changes` on value) |
| `scripts/put-parameter.sh` | Sets a real value from your terminal (not saved in shell history or Terraform state) |
| `k8s/<env>/cluster-secret-store.yaml` | Connects ESO to SSM for that env |
| `k8s/<env>/external-secrets.yaml` | One ExternalSecret per service: which SSM keys become which env vars |

Parameter naming: `/retirement-plan/<env>/okta/issuer`, `/retirement-plan/<env>/<service>/<key>`.
SecureString for secrets (KMS key `alias/retirement-plan-<env>` from rpsp-infra), String for non-secret config.

```bash
cd terraform
terraform init -backend-config=env/backend-dev.hcl
terraform apply -var-file=env/dev.tfvars
../scripts/put-parameter.sh dev rpsp-plan-domain-service/rpam-client-secret
kubectl apply -f ../k8s/dev/
```
To rotate a secret: put the new value, wait for the refresh (1h) or `kubectl annotate externalsecret <name> force-sync=$(date +%s) --overwrite`, then restart the deployment.
