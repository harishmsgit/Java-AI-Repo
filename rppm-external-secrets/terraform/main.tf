# RPPM-External-Secrets: the config service.
# Creates the SSM parameters for one environment with placeholder values.
# Real values are written afterwards with scripts/put-parameter.sh (never committed).
terraform {
  required_version = ">= 1.9"
  required_providers {
    aws = { source = "hashicorp/aws", version = "~> 6.0" }
  }
  backend "s3" {} # configure with -backend-config=backend-<env>.hcl
}

provider "aws" {
  region = var.region
}

variable "region" {
  type    = string
  default = "us-east-1"
}

variable "env" {
  type = string
  validation {
    condition     = contains(["dev", "stage", "prod"], var.env)
    error_message = "env must be dev, stage or prod."
  }
}

variable "kms_key_id" {
  type        = string
  description = "KMS key for SecureString parameters (alias/retirement-plan-<env>, created in rpsp-infra)."
}

locals {
  parameters = {
    "okta/issuer" = { secure = false, owner = "drpp-plan-web" }
    "okta/spa-client-id" = { secure = false, owner = "drpp-plan-web" }
    "okta/audience" = { secure = false, owner = "drpp-plan-domain-service" }
    "rpsp-plan-domain-service/rpam-client-id" = { secure = true, owner = "rpsp-plan-domain-service" }
    "rpsp-plan-domain-service/rpam-client-secret" = { secure = true, owner = "rpsp-plan-domain-service" }
    "rpsp-plan-domain-service/db-url" = { secure = false, owner = "rpsp-plan-domain-service" }
    "rpsp-plan-domain-service/db-username" = { secure = false, owner = "rpsp-plan-domain-service" }
    "rpsp-plan-domain-service/db-password" = { secure = true, owner = "rpsp-plan-domain-service" }
    "rpsp-plan-domain-service/bedrock-chat-model-id" = { secure = false, owner = "rpsp-plan-domain-service" }
    "ccm-user-management/db-url" = { secure = false, owner = "ccm-user-management" }
    "ccm-user-management/db-username" = { secure = false, owner = "ccm-user-management" }
    "ccm-user-management/db-password" = { secure = true, owner = "ccm-user-management" }
    "rpam-plan-service/database-url" = { secure = true, owner = "rpam-plan-service" }
    "rpsp-sql/flyway-url" = { secure = false, owner = "rpsp-sql" }
    "rpsp-sql/flyway-user" = { secure = false, owner = "rpsp-sql" }
    "rpsp-sql/flyway-password" = { secure = true, owner = "rpsp-sql" }
    "rpsp-sql/app-user" = { secure = false, owner = "rpsp-sql" }
    "rpam-sql/flyway-url" = { secure = false, owner = "rpam-sql" }
    "rpam-sql/flyway-user" = { secure = false, owner = "rpam-sql" }
    "rpam-sql/flyway-password" = { secure = true, owner = "rpam-sql" }
    "rpam-sql/app-user" = { secure = false, owner = "rpam-sql" }
  }
}

resource "aws_ssm_parameter" "this" {
  for_each = local.parameters

  name   = "/retirement-plan/${var.env}/${each.key}"
  type   = each.value.secure ? "SecureString" : "String"
  key_id = each.value.secure ? var.kms_key_id : null
  value  = "REPLACE_ME"
  tags   = { owner = each.value.owner, env = var.env }

  lifecycle {
    ignore_changes = [value] # value is managed outside Terraform
  }
}

output "parameter_names" {
  value = [for p in aws_ssm_parameter.this : p.name]
}
