#!/usr/bin/env bash
# Set one real value in SSM. The value is read from your terminal, so it never lands in shell history.
#   ./scripts/put-parameter.sh dev rpsp-plan-domain-service/rpam-client-secret
set -euo pipefail
ENV="$1"; KEY="$2"
NAME="/retirement-plan/${ENV}/${KEY}"
read -r -s -p "Value for ${NAME}: " VALUE; echo
aws ssm put-parameter --name "$NAME" --value "$VALUE" --overwrite >/dev/null
echo "Updated ${NAME}"
