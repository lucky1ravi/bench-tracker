# The one-off task that creates the first users. A person starts it once in each
# environment; see docs in README.md here. Its passwords are put into the secret by
# hand, so that Terraform's notes never hold them.

variable "setup_image_tag" {
  description = "The released version (full commit) that the setup task runs."
  type        = string
  default     = "none"
}

resource "aws_secretsmanager_secret" "setup" {
  name                    = "${local.name}/setup-passwords"
  recovery_window_in_days = 0 # temporary passwords: gone as soon as they are deleted
}

resource "aws_iam_role_policy" "read_setup_secret" {
  name = "read-setup-passwords"
  role = aws_iam_role.execution.id
  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect   = "Allow"
      Action   = "secretsmanager:GetSecretValue"
      Resource = aws_secretsmanager_secret.setup.arn
    }]
  })
}

# The app's settings and secrets (see app.tf), with the argument "setup".
resource "aws_ecs_task_definition" "setup" {
  family                   = "${local.name}-setup"
  requires_compatibilities = ["FARGATE"]
  network_mode             = "awsvpc"
  cpu                      = var.task_cpu
  memory                   = var.task_memory
  execution_role_arn       = aws_iam_role.execution.arn
  task_role_arn            = aws_iam_role.app.arn
  container_definitions = jsonencode([{
    name      = "app"
    image     = "${aws_ecr_repository.app.repository_url}:${var.setup_image_tag}"
    essential = true
    user      = "10001"
    command   = ["setup"]
    environment = concat([for name, value in var.extra_environment : { name = name, value = value }], [
      { name = "DB_URL", value = "jdbc:postgresql://${aws_db_instance.main.address}:5432/product?sslmode=require" },
      { name = "DB_OWNER_USER", value = "dbowner" },
      { name = "DB_APP_USER", value = "app" },
      { name = "FIRST_COMPANY", value = var.first_company },
      { name = "JAVA_TOOL_OPTIONS", value = "-XX:MaxRAMPercentage=70" },
    ])
    secrets = concat(
      [for name, secret in aws_secretsmanager_secret.app : { name = name, valueFrom = secret.arn }],
      [for name, arn in var.extra_secrets : { name = name, valueFrom = arn }],
      [{ name = "SETUP_PASSWORDS", valueFrom = aws_secretsmanager_secret.setup.arn }],
    )
    logConfiguration = {
      logDriver = "awslogs"
      options = {
        "awslogs-group"         = aws_cloudwatch_log_group.app.name
        "awslogs-region"        = var.region
        "awslogs-stream-prefix" = "setup"
      }
    }
  }])
}
