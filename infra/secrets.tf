resource "random_bytes" "app_key" {
  length = 32
}

# The admin's first password. Read it once from Secrets Manager; it has to be changed
# at the first sign-in.
resource "random_password" "first_admin" {
  length  = 24
  special = false
}

locals {
  secrets = {
    DB_OWNER_PASSWORD    = random_password.owner.result
    DB_APP_PASSWORD      = random_password.app.result
    APP_SECRET_KEY       = random_bytes.app_key.base64
    FIRST_ADMIN_PASSWORD = random_password.first_admin.result
  }
}

resource "aws_secretsmanager_secret" "app" {
  for_each                = local.secrets
  name                    = "${local.name}/${each.key}"
  recovery_window_in_days = var.environment == "production" ? 30 : 0
}

resource "aws_secretsmanager_secret_version" "app" {
  for_each      = local.secrets
  secret_id     = aws_secretsmanager_secret.app[each.key].id
  secret_string = each.value
}

# The key that this app sends to Room Booking. Terraform only fills in "not-set", which
# counts as no key; a person puts the real value in by hand. It is write-only, so it never
# reaches Terraform's state. Never raise the version: that would overwrite the real key.
resource "aws_secretsmanager_secret" "roombooking_key" {
  name = "${local.name}-roombooking-key"
}

resource "aws_secretsmanager_secret_version" "roombooking_key" {
  secret_id                = aws_secretsmanager_secret.roombooking_key.id
  secret_string_wo         = "not-set"
  secret_string_wo_version = 1
}
