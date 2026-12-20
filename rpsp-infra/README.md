# RPSP-Infra

Terraform for the AWS side, one state per environment (dev, stage, prod):

| File | Creates |
|---|---|
| `network.tf` | VPC, 3 AZs, private / public / database subnets, NAT (one outside prod) |
| `eks.tf` | EKS cluster + managed node group, IRSA enabled |
| `data.tf` | RDS Postgres 16 for RPSP-SQL, RPAM-SQL and ccm-user-management (master password in Secrets Manager), KMS key, ECR repos |
| `iam.tf` | IRSA roles: RPSP to Bedrock (invoke only), External Secrets to SSM (read-only on its env path) |
| `bootstrap/install-cluster-addons.sh` | External Secrets Operator and AWS Load Balancer Controller on the cluster |

```bash
cd terraform
terraform init -backend-config=env/backend-dev.hcl
terraform plan  -var-file=env/dev.tfvars
terraform apply -var-file=env/dev.tfvars
../bootstrap/install-cluster-addons.sh dev
```
Before the first apply: create the S3 state bucket, and enable access to the Bedrock models you
want (chat model + Titan Text Embeddings v2) in the Bedrock console for your region.

The module versions were current when written but were not run here (no Terraform access in the
build sandbox). Run `terraform validate` and `plan` before any apply.
