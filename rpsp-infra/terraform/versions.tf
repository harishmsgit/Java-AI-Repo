terraform {
  required_version = ">= 1.9"
  required_providers {
    aws = { source = "hashicorp/aws", version = "~> 6.0" }
  }
  backend "s3" {} # terraform init -backend-config=env/backend-<env>.hcl
}

provider "aws" {
  region = var.region
  default_tags {
    tags = { project = "retirement-plan", env = var.env, managed_by = "terraform" }
  }
}
