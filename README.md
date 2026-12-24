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

`.env.example` 에 새 항목이 생기면 `.env` 에도 추가합니다.

## 로그인 키

`.env.example` 의 가짜 값으로도 앱은 뜨지만 로그인은 되지 않습니다. 실제로 로그인하려면 키를 발급받아 `.env` 에 넣습니다. 키는 환경마다 따로 만들고 커밋하지 않습니다.

| 서비스 | 만드는 곳 | 콜백 주소 |
|---|---|---|
| GitHub | [OAuth Apps](https://github.com/settings/developers) | `<WEB_ORIGIN>/api/v1/auth/callback/github` |
| Google | [Google Cloud 콘솔](https://console.cloud.google.com/apis/credentials)의 OAuth 클라이언트 ID(웹 애플리케이션) | `<WEB_ORIGIN>/api/v1/auth/callback/google` |

FE 없이 확인할 때는 `WEB_ORIGIN=http://localhost:8080` 으로 두고, 콜백 주소도 그에 맞춥니다.

1. 브라우저에서 http://localhost:8080/api/v1/auth/login/github 를 엽니다.
2. 로그인하면 `/login/complete` 로 돌아옵니다. FE 화면이라 BE만 띄웠을 때는 404가 나오는 것이 정상입니다.
3. http://localhost:8080/api/v1/members/me 에 이름이 나오면 로그인된 것입니다.

## DB 접속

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
