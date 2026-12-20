# KMS key for SSM SecureString parameters and RDS storage.
resource "aws_kms_key" "app" {
  description         = "${local.name} application secrets"
  enable_key_rotation = true
}

resource "aws_kms_alias" "app" {
  name          = "alias/${local.name}"
  target_key_id = aws_kms_key.app.key_id
}

resource "aws_security_group" "db" {
  name   = "${local.name}-db"
  vpc_id = module.vpc.vpc_id

  ingress {
    description     = "Postgres from EKS nodes only"
    from_port       = 5432
    to_port         = 5432
    protocol        = "tcp"
    security_groups = [module.eks.node_security_group_id]
  }
}

# RPSP-SQL, RPAM-SQL and the ccm-user-management database: separate RDS Postgres 16 instances
# (each service owns its data).
# pgvector is available on RDS Postgres 16 as the "vector" extension (rpsp-sql V1 enables it).
module "db" {
  source   = "terraform-aws-modules/rds/aws"
  version  = "~> 6.12"
  for_each = toset(["rpsp", "rpam", "ccm"])

  identifier           = "${local.name}-${each.key}"
  engine               = "postgres"
  engine_version       = "16"
  family               = "postgres16"
  major_engine_version = "16"
  instance_class       = var.db_instance_class
  allocated_storage    = 20
  max_allocated_storage = 100
  storage_encrypted    = true
  kms_key_id           = aws_kms_key.app.arn

  db_name  = each.key
  username = "${each.key}_owner"
  port     = 5432
  manage_master_user_password = true # master password lives in AWS Secrets Manager, never in code

  multi_az               = var.db_multi_az
  db_subnet_group_name   = module.vpc.database_subnet_group_name
  vpc_security_group_ids = [aws_security_group.db.id]

  backup_retention_period = var.env == "prod" ? 14 : 1
  deletion_protection     = var.env == "prod"
  skip_final_snapshot     = var.env != "prod"
  performance_insights_enabled = true
}

resource "aws_ecr_repository" "images" {
  for_each             = toset(local.images)
  name                 = each.key
  image_tag_mutability = "IMMUTABLE"
  image_scanning_configuration { scan_on_push = true }
}
