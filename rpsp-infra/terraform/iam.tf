# IRSA roles: pods get AWS permissions through their Kubernetes service account. No access keys anywhere.
locals {
  oidc = module.eks.oidc_provider
  irsa = {
    # RPSP calls Amazon Bedrock (chat + embeddings).
    "rpsp-plan-domain-service" = { namespace = "retirement-plan-${var.env}", sa = "rpsp-plan-domain-service" }
    # External Secrets Operator reads SSM for RPPM-External-Secrets.
    "external-secrets" = { namespace = "external-secrets", sa = "external-secrets" }
  }
}

data "aws_iam_policy_document" "trust" {
  for_each = local.irsa
  statement {
    actions = ["sts:AssumeRoleWithWebIdentity"]
    principals {
      type        = "Federated"
      identifiers = [module.eks.oidc_provider_arn]
    }
    condition {
      test     = "StringEquals"
      variable = "${local.oidc}:sub"
      values   = ["system:serviceaccount:${each.value.namespace}:${each.value.sa}"]
    }
    condition {
      test     = "StringEquals"
      variable = "${local.oidc}:aud"
      values   = ["sts.amazonaws.com"]
    }
  }
}

resource "aws_iam_role" "irsa" {
  for_each           = local.irsa
  name               = "${local.name}-${each.key}"
  assume_role_policy = data.aws_iam_policy_document.trust[each.key].json
}

data "aws_iam_policy_document" "bedrock" {
  statement {
    actions = ["bedrock:InvokeModel", "bedrock:InvokeModelWithResponseStream"]
    resources = [
      "arn:aws:bedrock:*::foundation-model/*",
      "arn:aws:bedrock:*:${data.aws_caller_identity.current.account_id}:inference-profile/*",
    ]
  }
}

resource "aws_iam_role_policy" "bedrock" {
  name   = "bedrock-invoke"
  role   = aws_iam_role.irsa["rpsp-plan-domain-service"].id
  policy = data.aws_iam_policy_document.bedrock.json
}

data "aws_iam_policy_document" "ssm_read" {
  statement {
    actions   = ["ssm:GetParameter", "ssm:GetParameters", "ssm:GetParametersByPath", "ssm:DescribeParameters"]
    resources = ["arn:aws:ssm:${var.region}:${data.aws_caller_identity.current.account_id}:parameter/retirement-plan/${var.env}/*"]
  }
  statement {
    actions   = ["kms:Decrypt"]
    resources = [aws_kms_key.app.arn]
  }
}

resource "aws_iam_role_policy" "ssm_read" {
  name   = "ssm-read-retirement-plan"
  role   = aws_iam_role.irsa["external-secrets"].id
  policy = data.aws_iam_policy_document.ssm_read.json
}
