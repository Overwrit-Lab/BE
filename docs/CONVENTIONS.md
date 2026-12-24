# Overwrit BE 작업 규칙

사람이든 AI 에이전트든 이 저장소에서 작업할 때는 이 문서를 따른다. FE 저장소의 규칙은 FE의 `docs/CONVENTIONS.md` 에 있다. **2절(작업 흐름)은 두 저장소가 같으므로, 바꿀 때는 양쪽을 함께 고친다.**

---

## 1. 문서

- 프로젝트 문서는 모두 `docs/` 에 둔다.
  - `docs/CONVENTIONS.md`: 이 문서
  - `docs/클린 AI 블로그 플랫폼 아이디어 검토.md`: 기획서. 제품 범위와 정책의 원본이다.
- 설계를 바꾸는 PR은 관련 문서도 같은 PR에서 고친다.
- API 문서는 손으로 쓰지 않는다. 코드에서 만든 OpenAPI가 원본이다(6절).

## 2. 작업 흐름

모든 작업은 **이슈 → 브랜치 → 커밋 → PR** 순서로 진행한다.

### 2.1 브랜치 전략

```
main  (배포·운영)  <-  dev  (개발기·검증)  <-  feat/, fix/, refactor/, docs/, chore/
  ^------------------- hotfix/ (운영 긴급 수정만)
```

| 브랜치 | 역할 | 들어오는 PR | 머지 방식 |
|---|---|---|---|
| `main` | 배포·운영 | `dev`, `hotfix/*` 만 | merge commit |
| `dev` | 개발기 배포·검증 | 작업 브랜치, `main`(핫픽스 되돌려 합치기) | 작업 브랜치는 squash, `main` 은 merge commit |
| 작업 브랜치 | 작은 기능 하나 | - | 머지 후 삭제 |

- `main` 과 `dev` 에 직접 커밋하지 않는다. 저장소를 만들 때의 첫 커밋만 예외다.
- **GitHub 기본 브랜치는 `dev` 로 둔다.** `Resolves #번호` 는 기본 브랜치에 머지될 때만 이슈를 닫는다.
- `dev` → `main` 은 squash하지 않는다. squash하면 두 브랜치의 이력이 갈라져 다음 배포 PR에서 충돌이 나기 쉽다.
- 작업 브랜치는 하루 이틀 안에 머지할 크기로 나눈다.

### 2.2 작업 유형

| 유형 | 언제 | 라벨 | 브랜치 접두어 | PR 대상 |
|---|---|---|---|---|
| FEAT | 새 기능 | `feature` | `feat/` | `dev` |
| FIX | 버그 수정 | `fix` | `fix/` | `dev` |
| REFACTOR | 동작을 바꾸지 않는 구조 개선 | `refactor` | `refactor/` | `dev` |
| DOCS | 문서만 수정 | `docs` | `docs/` | `dev` |
| CHORE | 설정·빌드·의존성·CI | `chore` | `chore/` | `dev` |
| HOTFIX | 운영 장애 긴급 수정 | `hotfix` | `hotfix/` | `main` |
| RELEASE | 검증이 끝난 `dev` 를 운영에 반영 | `release` | 없음(`dev` 에서 바로 PR) | `main` |

### 2.3 이슈

작업을 시작하기 **전에** 만든다. 제목은 `[<TYPE>] <제목>` 이고, 담당자와 라벨을 지정한다. RELEASE는 이슈 없이 PR만 만든다.

| 유형 | 본문 섹션 |
|---|---|
| FEAT | 개요 / 구현범위 / 체크리스트 |
| FIX, HOTFIX | 개요 / 재현·원인 / 수정범위 / 체크리스트 |
| REFACTOR | 개요 / 변경범위 / 체크리스트 |
| DOCS | 개요 / 작성범위 / 체크리스트 |
| CHORE | 개요 / 작업범위 / 체크리스트 |

- GitHub에서 유형별 템플릿(`.github/ISSUE_TEMPLATE/`)을 고르면 제목 머리말, 라벨, 섹션이 채워진다. `gh` 로 만들 때도 같은 섹션을 쓴다.
- 범위 섹션에는 포함하지 않는 것도 `범위 외:` 로 적는다.
- FE와 BE가 함께 바뀌는 기능은 저장소마다 이슈를 만들고, `Overwrit-Lab/FE#12` 처럼 서로 링크한다.

### 2.4 브랜치 이름

- 형식: `<type>/#<이슈번호>/<이슈제목>`. 이슈제목은 `[TYPE]` 을 빼고 공백을 `-` 로 바꾼다.
- 셸에서 `#` 이 주석으로 해석되지 않도록 따옴표로 감싼다.

```bash
git switch dev && git pull
git switch -c "feat/#3/글-발행"
```

### 2.5 커밋

- **제목 한 줄만** 쓴다. 본문은 쓰지 않는다. 형식: `<type>: <제목>`. 예: `feat: 글 발행 규칙 추가`
- `<type>` 은 2.2절의 유형을 소문자로 쓴다(`feat`, `fix`, `refactor`, `docs`, `chore`, `hotfix`). 커밋 내용에 맞춰 고르며, 브랜치 유형과 달라도 된다.
- **`Co-Authored-By` 줄을 넣지 않는다.** AI 도구가 기본으로 붙이는 경우에도 지운다.

### 2.6 PR

- 제목: `[<TYPE>] <이슈제목>`. 연결된 이슈와 같은 라벨을 달고 담당자를 지정한다.
- CI가 통과해야 머지한다.
- 본문은 `.github/PULL_REQUEST_TEMPLATE.md` 양식을 쓴다: 요약 / 상세 설명 / PR 유형 / PR 체크리스트 / 기타.
- 연관 이슈는 `Resolves #<이슈번호>` 로 적는다. RELEASE PR은 이 줄을 지우고 포함된 PR을 적는다.

```bash
gh pr create --title "[FEAT] 글 발행" --body-file pr.md --base dev --assignee @me --label feature
```

### 2.7 배포와 핫픽스

- **배포:** 개발기에서 검증한 뒤 `dev` → `main` PR을 `[RELEASE] v0.1.0` 제목으로 만든다. 본문에는 포함된 PR, DB 마이그레이션 여부, 상대 저장소와의 배포 순서를 적는다. 머지한 뒤 `main` 에 같은 버전 태그를 붙인다.
- **핫픽스:** `main` 에서 분기해 `main` 으로 PR을 보낸다. 머지 직후 `main` → `dev` PR로 되돌려 합친다. HOTFIX 이슈는 자동으로 닫히지 않으므로, 이때 직접 닫는다.

## 3. 기술 스택

| 영역 | 선택 | 비고 |
|---|---|---|
| 언어 | Kotlin, JDK 25 | JDK는 Gradle toolchain으로 고정 |
| 프레임워크 | Spring Boot 4 (Web MVC) | Kotlin 버전은 Spring Boot가 관리하는 버전을 따른다 |
| 빌드 | Gradle Kotlin DSL | wrapper를 커밋하고, 버전은 version catalog에 모은다 |
| DB | PostgreSQL 18 | 이미지 태그를 고정한다. `latest` 금지 |
| DB 접근 | Spring Data JPA | `infrastructure` 에서만 쓴다 |
| 마이그레이션 | Flyway | |
| 로그인 | Spring Security OAuth2 Client, Spring Session JDBC | GitHub, Google. [회원과 블로그 설계](MEMBER.md) |
| API 문서 | springdoc-openapi | FE 타입의 원본 |
| 테스트 | JUnit, AssertJ, ArchUnit | |
| 린트 | ktlint | |
| 실행 환경 | Docker Compose | 로컬, 테스트, CI, 배포가 같은 구성을 쓴다 |

- Kafka, Redis, 검색 엔진 등은 필요가 확인될 때 넣는다.
- 큰 의존성을 추가하거나 스택을 바꾸는 PR은 이 표도 고친다.

## 4. 코드 구조 (DDD)

배포 단위는 하나로 두고, 안에서 도메인(바운디드 컨텍스트)별로 나눈다.

```
src/main/kotlin/com/overwrit/
  post/                글, 블록, 실행 근거 카드, 논문 카드, 태그, AI 사용 표시, 발행
    interfaces/
      controller/      REST 컨트롤러
    application/
      usecase/         유스케이스. 트랜잭션의 경계
      dto/             요청·응답 DTO
      port/            외부 연동과 조회 전용 쿼리의 인터페이스
    domain/
      entity/          애그리거트와 엔티티
      vo/              값 객체, ID, 블록 종류
      repository/      저장소 인터페이스
      service/         엔티티 하나에 담을 수 없는 도메인 규칙
    infrastructure/
      persistence/     JPA 엔티티, 저장소와 조회 쿼리 구현
      client/          외부 API 클라이언트
      config/          이 도메인의 Spring 설정
  blog/                내 블로그, 시리즈, 테마
  authorship/          작성 과정 요약, 인증 링크와 본문 사본
  member/              회원
  global/              공통 오류 처리, ID 등 모든 도메인이 함께 쓰는 것만
src/main/resources/db/migration/
```

- `interface` 는 Kotlin 예약어라서 폴더와 패키지 이름은 `interfaces` 로 쓴다.

도메인 구분은 기획서로 정한 시작점이다. 폴더는 기능을 만들 때 만들고, 빈 폴더를 미리 만들지 않는다. 피드, 운영자 검토, 탐지 API 연동은 기획서 4단계 전에는 넣지 않는다.

### 4.1 의존 방향

`interfaces → application → domain ← infrastructure`

- **`domain` 은 순수 Kotlin이다.** Spring, JPA, Jackson을 import하지 않는다. 현재 시각은 인자로 받는다.
- `infrastructure` 는 `domain/repository` 와 `application/port` 의 인터페이스를 구현한다.
- 컨트롤러는 유스케이스만 부른다. 저장소와 도메인 객체를 직접 쓰지 않는다.
- 다른 도메인의 `domain` 과 `infrastructure` 를 직접 쓰지 않는다. 상대의 유스케이스를 부르거나 ID 값만 가진다.
- 의존 방향은 ArchUnit 테스트로 검사한다.

### 4.2 계층별 작성 규칙

**application**

- 유스케이스는 클래스 하나에 하나씩 두고, 공개 함수는 `execute` 하나로 한다(`PublishPostUseCase`). 구현이 하나뿐이므로 인터페이스와 `Impl` 로 나누지 않는다.
- `@Transactional` 은 유스케이스에만 붙인다. 유스케이스는 순서를 조립하고, 규칙 판단은 `domain` 에 맡긴다.
- DTO는 `data class` 로 만들고 이름 끝에 `Request`, `Response` 를 붙인다. 컨트롤러도 이 DTO를 그대로 쓰고, 같은 모양의 DTO를 `interfaces` 에 또 만들지 않는다.
- 로그인한 회원 ID는 요청 DTO에 넣지 않고 유스케이스에 인자로 따로 넘긴다.
- 변환은 매퍼 클래스 대신 확장 함수로 쓴다(`fun Post.toResponse()`).

**domain**

- 규칙은 먼저 엔티티와 값 객체에 둔다. `service` 는 여러 엔티티에 걸친 규칙에만 쓰고, `@Service` 없이 `infrastructure/config` 에서 빈으로 등록한다.
- 엔티티는 일반 `class` 로 만들고 ID로 비교한다. 값 객체는 `data class` 나 `value class` 로 만들고, 잘못된 값은 `init` 에서 막는다.
- 상태는 애그리거트의 메서드로만 바꾼다. `post.publish(now)` 처럼 도메인 용어를 쓰고, 속성은 `private set` 으로 둔다.
- 트랜잭션 하나는 애그리거트 하나만 바꾸는 것을 기본으로 한다.
- 저장소는 애그리거트마다 하나만 둔다. 목록 화면용 조회는 `application/port` 의 조회 전용 쿼리로 응답 DTO를 바로 만들어도 된다.
- 섞이면 안 되는 ID는 `value class` 로 구분한다(`PostId`, `MemberId`).

**infrastructure**

- JPA 엔티티는 도메인 엔티티와 따로 두고, 이름 끝에 `JpaEntity` 를 붙인다. `data class` 로 만들지 않는다.

**공통**

- 도메인 이벤트, CQRS, 이벤트 소싱은 필요가 생기기 전에는 넣지 않는다.

### 4.3 이 서비스에서 지킬 규칙

기획서의 정책을 코드로 옮긴 것이다. 바꾸려면 기획서를 먼저 고친다.

- **인증 본문 사본은 바꾸지 않는다.** 인증한 시점의 본문과 시각을 따로 저장하고, 글을 고쳐도 사본은 그대로 둔다.
- **가져온 글에는 작성 과정 인증을 붙이지 않는다.**
- **작성 과정은 요약 수치와 붙여넣은 출처에 대한 필자의 설명만 저장한다.** 누른 키의 순서, 화면 녹화, 에디터 밖의 활동은 받지도 저장하지도 않는다.
- 작성 과정 요약은 기본이 비공개이고, 필자가 켠 경우에만 공개 API 응답에 넣는다.
- AI 탐지 점수만으로 글을 제재하거나 추천에서 빼지 않는다.

### 4.4 블록 본문

- 본문은 블록 JSON을 `jsonb` 로 저장하고, 스키마 버전을 함께 저장한다.
- 블록은 기획서의 11종만 받는다. 종류와 속성은 `BlockRules.kt` 의 표 하나에 두고, 모르는 종류나 속성은 거부한다. 블록마다 클래스를 만들지 않는다.
- 블록이나 속성을 바꾸면 FE의 `docs/BLOCKS.md` 를 함께 고치고, FE 에디터가 저장한 JSON으로 `editor-content.json` 을 다시 만든다.
- HTML과 스크립트 블록은 받지 않는다. 링크, 이미지, 카드의 주소는 저장할 때 위험한 프로토콜(`javascript`, `data` 등)을 거부하고, 발행할 때 `http`, `https`, `mailto` 만 받는다.
- HTML·마크다운 변환은 FE가 맡는다. BE에 변환기를 따로 만들지 않는다.

### 4.5 그 밖의 코드 규칙

- 의존성은 생성자로 주입받고 `val` 로 둔다.
- `!!` 를 쓰지 않는다.
- `utils`, `helpers`, `common` 같은 이름의 파일이나 패키지를 만들지 않는다.

## 5. 실행과 테스트 환경

로컬, 테스트, CI가 같은 Dockerfile과 Compose 구성을 쓴다. 나중에 CD도 이 구성을 바탕으로 만든다. **H2 같은 대체 DB는 쓰지 않는다.**

| 파일 | 역할 |
|---|---|
| `Dockerfile` | 빌드 단계(JDK)와 실행 단계(JRE)를 나눈다. 테스트는 빌드 단계, 배포는 실행 단계를 쓴다 |
| `compose.yaml` | `api`, `postgres`. 모든 환경의 공통 구성 |
| `compose.test.yaml` | 테스트 실행용 `test` 서비스와 테스트 DB 설정만 덧붙인다 |
| `.env.example` | 필요한 환경 변수의 설명과 로컬·CI 전용 값. `.env` 로 복사해서 쓴다 |

앱 실행:

```bash
cp .env.example .env
docker compose up --build
```

테스트. PR 전에 반드시 돌리고, CI도 같은 명령을 쓴다:

```bash
docker compose -p overwrit-be-test -f compose.yaml -f compose.test.yaml run --build --rm test
```

테스트 환경 정리:

```bash
docker compose -p overwrit-be-test -f compose.yaml -f compose.test.yaml down -v
```

- `test` 서비스는 `./gradlew check`(컴파일, 린트, 테스트)를 돌린다.
- 테스트는 프로젝트 이름(`-p`)을 나눠 개발용 DB와 섞이지 않게 한다. 테스트 DB는 호스트 포트를 열지 않는다.
- `postgres` 에 healthcheck를 두고, `api` 와 `test` 는 준비가 끝난 뒤 시작한다.
- 개발 중 도메인 테스트는 `./gradlew test --tests "..."` 로 로컬에서 바로 돌려도 된다. 최종 확인은 Docker로 한다.
- 환경별 차이는 환경 변수로만 준다. 이미지 안에 환경별 설정을 넣지 않는다.
- 줄바꿈은 LF로 통일한다(`.gitattributes`). CRLF가 섞인 `gradlew` 는 컨테이너에서 실행되지 않는다.

## 6. API 계약

- **원본은 BE 코드에서 만든 OpenAPI다.** FE는 여기서 타입을 생성한다.
- 경로는 `/api/v1/` 아래에 두고, 복수 명사를 쓴다(`/api/v1/posts/{postId}`).
- 도메인 객체를 응답으로 바로 내보내지 않는다. `application/dto` 의 DTO로 바꾼다.
- 오류는 RFC 9457 Problem Details 형식에 `code` 를 더해 보낸다. `code` 는 대문자 snake_case(`POST_NOT_FOUND`)이고, FE는 `code` 로 분기한다.
- **오류 응답은 `global` 의 `ApiExceptionHandler` 한 곳에서 만든다.** 도메인마다 처리기를 만들지 않는다. 도메인의 예외는 `DomainException` 을 상속해 종류, `code`, 메시지만 정하고, 그 도메인 안에 둔다.
- 시각은 UTC 기준 ISO 8601로 주고받는다.
- 호환되지 않는 변경은 FE 이슈를 먼저 만들고, FE가 옮겨 간 뒤에 옛 필드를 지운다.

## 7. DB

- 스키마는 Flyway로만 바꾼다. JPA의 `ddl-auto` 는 `validate` 로 둔다.
- `dev` 에 머지된 마이그레이션 파일은 고치지 않고 새 파일을 추가한다.
- 파일 이름은 `V<yyyyMMddHHmm>__<설명>.sql` 로 써서 브랜치끼리 번호가 겹치지 않게 한다. 머지 전에 `dev` 의 마지막 파일보다 뒤인지 확인한다.
- 컬럼 삭제·이름 변경은 한 번에 하지 않는다. 추가 → 코드 이전 → 삭제로 배포를 나눈다.
- 이름, 타입, 제약, 삭제 규칙은 [DB 규칙](DB.md)을 따른다. 테이블을 추가하면 그 문서의 전체 테이블 표도 고친다.

## 8. 테스트

**핵심 규칙은 TDD로 만들고, 나머지는 테스트를 늘리지 않는다.** 커버리지 목표는 두지 않는다.

| 대상 | 방법 | 양 |
|---|---|---|
| 도메인 규칙(발행, 인증, 블록 검증, 공개 범위) | 테스트를 먼저 쓴다. Spring과 DB 없이 돌린다 | 규칙마다 정상 하나와 중요한 실패·경계 |
| 핵심 유스케이스(글 저장·발행, 인증 링크 생성·조회) | API부터 실제 PostgreSQL까지 통합 테스트 | 유스케이스마다 한두 개 |
| 권한(남의 글 수정, 비공개 정보 노출) | 통합 테스트 | 각각 하나씩 |
| 의존 방향 | ArchUnit | 4.1절 규칙만 |
| 버그 수정 | 재현 테스트를 먼저 쓴다 | 버그마다 하나 |

쓰지 않는 테스트:

- getter, DTO 변환, 단순 조회, 프레임워크가 보장하는 동작
- mock이 호출됐는지만 확인하는 테스트
- 같은 규칙을 여러 계층에서 반복하는 테스트

외부 API는 가짜 구현으로 바꾸고, 테스트는 외부 키 없이 통과해야 한다. 테스트 이름에는 상황과 기대 결과를 쓴다(`인증한 뒤 글을 고쳐도 인증 본문은 바뀌지 않는다`).

## 9. CI

GitHub Actions를 쓴다(`.github/workflows/ci.yml`). `dev`·`main` 으로 가는 PR과 두 브랜치의 푸시마다 돌린다.

| 작업 | 하는 일 |
|---|---|
| `check` | 5절의 Docker 테스트 명령을 그대로 실행 |
| `image` | 실행용 이미지를 빌드하고, Compose로 띄워 `/actuator/health` 가 정상인지 확인 |
| `branch` | `main` 으로 가는 PR이 `dev` 나 `hotfix/*` 에서 왔는지 확인 |

- `dev` 와 `main` 의 브랜치 보호 규칙에서 `check` 와 `image` 를 필수로 지정한다. `branch` 는 `main` 에만 지정한다.
- 작업은 병렬로 돌리고, 같은 PR에 새 커밋이 올라오면 이전 실행을 취소한다.
- CI는 외부 API 키 없이 통과해야 한다.
- 이미지 저장소 업로드와 서버 배포(CD)는 인프라를 정할 때 추가한다. `dev` 는 개발기로, `main` 은 운영으로 배포한다.

## 10. 시크릿과 개인정보

- 시크릿은 환경 변수로만 받는다. `.env` 는 커밋하지 않고, `.env.example` 에는 이름과 로컬·CI 전용 값만 적는다. 서버의 실제 값은 적지 않는다.
- 시크릿을 코드, 로그, 이슈, PR, 커밋, 테스트 데이터, Docker 이미지에 넣지 않는다. 들어간 것을 발견하면 지우는 데서 끝내지 않고 폐기한 뒤 새로 발급한다.
- 글 초안, 작성 과정 기록, 이메일을 로그에 남기지 않는다.
- 이용자의 글과 작성 기록을 모델 학습에 쓰려면 가입 약관과 별도로 동의를 먼저 받는다.
- 테스트 데이터는 지어낸 것만 쓴다.

## 11. 처음 한 번 할 일

- [x] `main` 에 첫 커밋을 올리고 `dev` 를 만들어 기본 브랜치로 지정
- [x] 2.2절의 라벨 생성
- [x] Spring Boot 뼈대, `Dockerfile`, Compose 파일, `.gitattributes`, `.env.example`
- [x] `ci.yml` 추가
- [x] 브랜치 보호 규칙 설정(9절)
- [x] README에 실행 절차를 쓰고 이 문서를 링크
