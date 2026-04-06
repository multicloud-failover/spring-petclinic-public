# spring-petclinic
[![Build Status](https://github.com/multicloud-failover/spring-petclinic/actions/workflows/ci.yml/badge.svg)](https://github.com/multicloud-failover/spring-petclinic/actions/workflows/ci.yml)

English version: [README.en.md](./README.en.md)

이 repo는 Spring Petclinic을 새로 개발한 서비스처럼 보여주기 위한 프로젝트가 아닙니다.  
목적은 **기존 Spring Boot 애플리케이션을 플랫폼에서 운영 가능한 workload 형태로 다듬고 전달 경로를 연결한 결과**를 보여주는 데 있습니다.  
핵심은 기능 개발이 아니라 **containerization, health/readiness, runtime configuration, GitOps 기반 CI/CD, 운영 경계 문서화**입니다.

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

## 이 repo가 보여주려는 것

- 공식 Spring Petclinic을 기반으로 **운영 가능한 Spring workload**를 구성할 수 있는지
- 애플리케이션이 플랫폼 관점에서 필요한 **health contract**를 제공하는지
- 동일한 artifact를 환경별 설정만 바꿔 재사용할 수 있는지
- GitHub Actions와 GitOps 흐름으로 **image build/publish/promote**를 연결할 수 있는지
- PoC 범위와 production 경계를 숨기지 않고 설명하는지

## Upstream 대비 변경 사항

Upstream: https://github.com/spring-projects/spring-petclinic

이 repo에서 의미 있는 변경은 아래 영역에 집중되어 있습니다.

- `build-test/`: JVM, jlink JVM, native-image 실험용 Dockerfile 추가
- `.github/workflows/`: PR 검증, image publish, GitOps 반영 자동화
- `application.properties`: liveness/readiness, DB-aware readiness, shutdown contract 구성
- `application-local.properties`: demo endpoint를 local/test 전용으로 분리
- `app.version`: 배포된 image version 표시
- README: upstream 코드와 실제 workload 개선 범위를 분리해 설명

반대로 아래 항목은 이 repo의 핵심 포트폴리오 포인트가 아닙니다.

- Petclinic 도메인 자체
- 대부분의 비즈니스 로직과 테스트
- 일부 UI/pagination 변경
- DR 전환 로직이나 cluster 운영 도구

## Quick Start

기본 빌드 경로는 Maven입니다.

```bash
./mvnw -B verify
```

기본 실행 환경은 H2입니다.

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

- 기본 profile: H2
- 외부 DB profile: `mysql`, `postgres`
- MySQL env: `MYSQL_URL`, `MYSQL_USER`, `MYSQL_PASS`
- PostgreSQL env: `POSTGRES_URL`, `POSTGRES_USER`, `POSTGRES_PASS`

### Health / Lifecycle

애플리케이션은 아래 endpoint를 제공합니다.

- `/actuator/health`
- `/actuator/health/liveness`
- `/actuator/health/readiness`
- `/livez`
- `/readyz`

`readiness`에는 DB health가 포함됩니다.  
즉, 프로세스만 살아 있고 DB 연결이 불가능한 상태를 readiness success로 보지 않습니다.

또한 shutdown phase timeout을 명시해 플랫폼 관점에서 종료 동작을 예측 가능하게 했습니다.

### Demo Endpoint Policy

샘플/테스트용 endpoint는 **기본 artifact에서는 비활성화**되어 있습니다.

- 기본값: `app.demo-endpoints.enabled=false`
- local에서만 필요할 경우:

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

이 설정으로 GitOps로 배포되는 기본 이미지에 demo성 endpoint가 실수로 포함되지 않도록 했습니다.

## Container / Delivery

주요 파일:

- `build-test/Dockerfile.jvm`
- `build-test/Dockerfile.jvm-jlink`
- `build-test/Dockerfile.native-alpine`
- `.github/workflows/ci-pr.yml`
- `.github/workflows/ci.yml`

현재 delivery 흐름:

1. PR에서 `./mvnw -B verify` 실행
2. PR에서 GitOps에 사용하는 jlink 이미지 build + readiness smoke test 수행
3. `main`에서 AWS/GCP registry로 image publish
4. 별도 `platform-gitops` repo에 image tag 변경 PR 생성

Image tag 예시:

- AWS: `A-<version>-<short-sha>`
- GCP: `G-<version>-<short-sha>`

## Observability

이 프로젝트의 observability 방향은 **Datadog**입니다.

이 repo가 직접 제공하는 요소:

- Kubernetes probe용 health endpoint
- stdout/stderr 기반 application log
- `app.version` 기반 배포 버전 식별

플랫폼 레이어에서 처리하는 요소:

- Datadog Agent
- Kubernetes 모니터링 구성
- Datadog admission 기반 Java instrumentation
- dashboard / integration 같은 계정 레벨 설정

아직 이 repo에서 완전히 구현하지 않은 영역:

- 애플리케이션 내부 custom tracing 설정
- 고급 structured logging
- production-grade metrics/alerting contract

이 부분은 누락이라기보다 **PoC 범위를 고려해 의도적으로 축소한 영역**입니다.

## PoC Boundary

이 repo는 production-ready를 주장하기 위한 예제가 아닙니다.  
보다 정확한 표현은 아래와 같습니다.

> 기존 샘플 애플리케이션을 플랫폼에서 운영 가능한 수준의 workload로 다듬고 GitOps delivery에 연결한 PoC

의도적으로 남겨둔 trade-off:

- `main` branch publish는 release gate보다 **CI/CD 흐름 검증**에 더 초점이 맞춰져 있음
- external DB init은 migration 체계보다 **PoC 재현성 확보**에 더 초점이 맞춰져 있음
- observability는 Datadog 방향으로 연결했지만 in-app hardening은 일부만 반영됨

즉, 이 repo의 가치는 기능 개발보다 **플랫폼에서 다루기 쉬운 애플리케이션 계약**을 만드는 데 있습니다.

## Related Repos

- Platform / Infra: 별도 Terraform repo
- GitOps manifests: 별도 `platform-gitops` repo
