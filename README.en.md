# spring-petclinic
[![Build Status](https://github.com/multicloud-failover/spring-petclinic/actions/workflows/ci.yml/badge.svg)](https://github.com/multicloud-failover/spring-petclinic/actions/workflows/ci.yml)

한국어 문서: [README.md](./README.md)

This repo is not presented as a newly built product application.  
Its purpose is to show how an existing Spring Boot service was shaped into a more platform-friendly workload and connected to a GitOps delivery path.  
The main signal here is not feature work. It is **containerization, health/readiness behavior, runtime configuration, GitOps-oriented CI/CD, and explicit operational boundaries**.

## Overview

```mermaid
flowchart LR
  DEV[Code Change] --> PR[PR Verify]
  PR --> MAIN[Main Branch]
  MAIN --> CI[GitHub Actions]
  CI --> REG[Amazon ECR / Google Artifact Registry]
  CI --> GITOPS[platform-gitops repo]
  GITOPS --> K8S[Kubernetes Deploy]
```

## What This Repo Demonstrates

- Treating the official Spring Petclinic app as a deployable operational workload
- Exposing a useful health contract for orchestration
- Reusing the same artifact across environments through externalized config
- Connecting image build, publish, and GitOps promotion with GitHub Actions
- Documenting PoC boundaries instead of pretending the repo is fully production-ready

## Delta From Upstream

Upstream: https://github.com/spring-projects/spring-petclinic

Meaningful changes in this repo:

- `build-test/`: Dockerfiles for JVM, jlink JVM, and native-image experiments
- `.github/workflows/`: PR validation, image publishing, and GitOps update flow
- `application.properties`: liveness/readiness, DB-aware readiness, shutdown contract
- `application-local.properties`: local/test-only enablement for demo endpoints
- `app.version`: deployed image version visibility
- README: explicit separation between upstream application value and workload-oriented changes in this repo

Not the main portfolio signal here:

- The Petclinic domain itself
- Most business logic and inherited tests
- Some UI and pagination changes
- DR switching logic or cluster-operations tooling

## Quick Start

Primary build path:

```bash
./mvnw -B verify
```

Default local run uses H2:

```bash
./mvnw spring-boot:run
```

MySQL profile:

```bash
docker compose up -d mysql
SPRING_PROFILES_ACTIVE=mysql ./mvnw spring-boot:run
```

PostgreSQL profile:

```bash
docker compose up -d postgres
SPRING_PROFILES_ACTIVE=postgres ./mvnw spring-boot:run
```

## Runtime Contract

### Profiles / Config

- Default profile: H2
- External DB profiles: `mysql`, `postgres`
- MySQL env: `MYSQL_URL`, `MYSQL_USER`, `MYSQL_PASS`
- PostgreSQL env: `POSTGRES_URL`, `POSTGRES_USER`, `POSTGRES_PASS`

### Health / Lifecycle

The application exposes:

- `/actuator/health`
- `/actuator/health/liveness`
- `/actuator/health/readiness`
- `/livez`
- `/readyz`

Readiness includes database health.  
That means the app does not report “ready” when the process is alive but the backing DB is unavailable.

Shutdown timing is also made explicit so the platform contract is more predictable.

### Demo Endpoint Policy

Sample/demo endpoints are disabled in the default artifact.

- Default: `app.demo-endpoints.enabled=false`
- Enable locally only when needed:

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

This keeps demo behavior out of the GitOps-deployed runtime by default.

## Container / Delivery

Key files:

- `build-test/Dockerfile.jvm`
- `build-test/Dockerfile.jvm-jlink`
- `build-test/Dockerfile.native-alpine`
- `.github/workflows/ci-pr.yml`
- `.github/workflows/ci.yml`

Current delivery flow:

1. PR runs `./mvnw -B verify`
2. PR builds the jlink image used by GitOps and performs a readiness smoke test
3. `main` publishes images to AWS and GCP registries
4. The workflow opens a PR in the separate `platform-gitops` repo with the new image tags

Tag format:

- AWS: `A-<version>-<short-sha>`
- GCP: `G-<version>-<short-sha>`

## Observability

Preferred direction: **Datadog**

This repo directly provides:

- health endpoints for Kubernetes probes
- application logs to stdout/stderr
- deployed version visibility through `app.version`

Handled at the platform layer:

- Datadog Agent
- Kubernetes monitoring setup
- Datadog admission-based Java instrumentation
- account-level items such as integrations and dashboards

Not fully implemented here yet:

- custom in-app tracing configuration
- advanced structured logging
- a full production-grade metrics and alerting contract

That is an intentional PoC boundary, not something this repo claims as complete.

## PoC Boundary

This repo should not be described as fully production-ready.  
A more accurate description is:

> a PoC that adapts a sample Spring Boot application into a more operationally credible workload and connects it to GitOps delivery

Intentional trade-offs:

- main-branch publishing is optimized to demonstrate CI/CD and GitOps flow, not to act as a complete release gate
- external DB initialization still favors reproducible PoC deployment over a formal migration system
- observability is Datadog-oriented, but in-app hardening is only partial

The value of this repo is not feature delivery. It is making the application behave like something a platform can operate more safely.

## Related Repos

- Platform / Infra: separate Terraform repo
- GitOps manifests: separate `platform-gitops` repo
