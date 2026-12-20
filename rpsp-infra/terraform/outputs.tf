output "cluster_name"        { value = module.eks.cluster_name }
output "kms_alias"           { value = aws_kms_alias.app.name }
output "rpsp_db_endpoint"    { value = module.db["rpsp"].db_instance_address }
output "rpam_db_endpoint"    { value = module.db["rpam"].db_instance_address }
output "ccm_db_endpoint"     { value = module.db["ccm"].db_instance_address }
output "rpsp_db_master_secret_arn" { value = module.db["rpsp"].db_instance_master_user_secret_arn }
output "rpam_db_master_secret_arn" { value = module.db["rpam"].db_instance_master_user_secret_arn }
output "ecr_repositories"    { value = { for k, r in aws_ecr_repository.images : k => r.repository_url } }
output "irsa_role_arns"      { value = { for k, r in aws_iam_role.irsa : k => r.arn } }
