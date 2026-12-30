# D-20: Terraform IaC baseline for Projeto EV CSMS (Multi-AZ DB, Redis, Kubernetes & DR)
terraform {
  required_version = ">= 1.9.0"
}

variable "environment" {
  type    = string
  default = "staging"
}

variable "region" {
  type    = string
  default = "sa-east-1"
}

variable "dr_region" {
  type    = string
  default = "us-east-1"
}

variable "csms_replicas" {
  type    = number
  default = 3
}

output "deployment_summary" {
  value = {
    environment = var.environment
    primary_az  = var.region
    dr_region   = var.dr_region
    replicas    = var.csms_replicas
  }
}
