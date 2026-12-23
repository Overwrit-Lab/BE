# Overwrit BE

코드와 논문을 직접 파고든 과정이 남는 블로그, Overwrit의 API 서버입니다. Kotlin, Spring Boot, PostgreSQL로 만듭니다.

작업 규칙과 코드 구조는 [docs/CONVENTIONS.md](docs/CONVENTIONS.md)에 있습니다.

## 실행

Docker만 있으면 됩니다.

```bash
cp .env.example .env
docker compose up --build
```

- 상태 확인: http://localhost:8080/actuator/health
- OpenAPI: http://localhost:8080/v3/api-docs

DB 접속:

```bash
docker compose exec postgres psql -U overwrit overwrit
```

## 테스트

PR 전에 돌립니다. CI도 같은 명령을 씁니다.

```bash
docker compose -p overwrit-be-test -f compose.yaml -f compose.test.yaml run --build --rm test
```

테스트 환경 정리:

```bash
docker compose -p overwrit-be-test -f compose.yaml -f compose.test.yaml down -v
```

린트 오류 자동 수정(로컬 JDK 17 이상 필요):

```bash
./gradlew ktlintFormat
```
