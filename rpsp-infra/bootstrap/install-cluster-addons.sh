#!/usr/bin/env bash
# One time per cluster, after `terraform apply`. Installs the two cluster add-ons the services need.
#   ./bootstrap/install-cluster-addons.sh dev
set -euo pipefail
ENV="$1"
CLUSTER="retirement-plan-${ENV}"
REGION="${AWS_REGION:-us-east-1}"
ACCOUNT_ID="$(aws sts get-caller-identity --query Account --output text)"

aws eks update-kubeconfig --name "$CLUSTER" --region "$REGION"

# 1) External Secrets Operator (used by RPPM-External-Secrets to sync SSM -> Kubernetes secrets)
helm repo add external-secrets https://charts.external-secrets.io
helm upgrade --install external-secrets external-secrets/external-secrets \
  --namespace external-secrets --create-namespace \
  --set installCRDs=true \
  --set serviceAccount.name=external-secrets \
  --set "serviceAccount.annotations.eks\.amazonaws\.com/role-arn=arn:aws:iam::${ACCOUNT_ID}:role/${CLUSTER}-external-secrets"

# 2) AWS Load Balancer Controller (turns the web and BFF Ingress into an ALB).
#    Follow the AWS guide to create its IAM role first, then:
helm repo add eks https://aws.github.io/eks-charts
helm upgrade --install aws-load-balancer-controller eks/aws-load-balancer-controller \
  --namespace kube-system --set clusterName="$CLUSTER" \
  --set serviceAccount.create=true --set serviceAccount.name=aws-load-balancer-controller \
  --set "serviceAccount.annotations.eks\.amazonaws\.com/role-arn=arn:aws:iam::${ACCOUNT_ID}:role/${CLUSTER}-aws-load-balancer-controller"

echo "Add-ons installed on ${CLUSTER}"
