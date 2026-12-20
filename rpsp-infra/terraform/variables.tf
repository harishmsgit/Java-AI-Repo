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

variable "vpc_cidr" {
  type = string
}

variable "eks_version" {
  type    = string
  default = "1.34" # pick a version EKS supports in standard support when you apply
}

variable "node_instance_types" {
  type    = list(string)
  default = ["t3.large"]
}

variable "node_min" {
  type = number
}

variable "node_max" {
  type = number
}

variable "db_instance_class" {
  type = string
}

variable "db_multi_az" {
  type = bool
}

locals {
  name = "retirement-plan-${var.env}"
  azs  = slice(data.aws_availability_zones.available.names, 0, 3)
  # Container images, one ECR repository each (every service is built and versioned on its own).
  images = ["drpp-plan-web", "drpp-plan-domain-service", "rpsp-plan-domain-service",
            "rpam-plan-service", "rpsp-sql", "rpam-sql", "ccm-user-management"]
}

data "aws_availability_zones" "available" {
  state = "available"
}

data "aws_caller_identity" "current" {}
