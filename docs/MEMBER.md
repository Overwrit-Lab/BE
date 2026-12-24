# 회원과 블로그 설계

`member`(회원, 로그인)와 `blog`(블로그 주소와 소개) 도메인의 규칙, 테이블, API다. 이름과 타입의 규칙은 [DB 규칙](DB.md), 글은 [글 도메인 설계](POST.md)를 따른다.

## 1. 정한 것

| 항목 | 결정 | 이유 |
|---|---|---|
| 로그인 | GitHub, Google 소셜 로그인만 | 비밀번호 보관, 재설정 메일, 이메일 인증을 만들지 않아도 된다. 첫 대상인 개발자는 대부분 둘 중 하나를 쓴다(추정) |
| 로그인 처리 | BE가 맡는다 | 회원과 세션을 한 곳에서 관리한다. FE는 로그인 주소로 보내기만 한다 |
| 로그인 유지 | 서버 세션. PostgreSQL에 저장 | 로그아웃과 탈퇴가 바로 적용된다. JWT는 발급한 뒤 취소하려면 결국 서버에 목록을 둬야 한다. Redis는 아직 필요 없다 |
| 이메일 | 받지 않는다 | 메일을 보내는 기능이 없다. 필요해지면 그때 동의를 받고 받는다 |
| 회원과 블로그 | 테이블과 도메인을 나눈다. 회원마다 블로그 하나 | 독자에게 보이는 것은 블로그뿐이다. 회원 ID와 로그인 수단은 공개하지 않는다 |
| 블로그 주소 | 만들 때 정하고 바꾸지 않는다 | 바꾸면 밖에 걸린 글 링크와 인증 링크가 모두 끊긴다. 옛 주소를 남이 가져가면 그 링크가 남의 글로 이어진다 |

## 2. 로그인

```mermaid
sequenceDiagram
    actor U as 브라우저
    participant W as FE
    participant A as BE
    participant P as GitHub 또는 Google
    U->>W: GET /api/v1/auth/login/github
    W->>A: 그대로 넘김
    A-->>U: 로그인 화면으로 이동
    U->>P: 로그인, 동의
    P-->>U: GET /api/v1/auth/callback/github?code=...
    U->>W: 콜백
    W->>A: 그대로 넘김
    A->>P: code를 사용자 정보로 교환
    A->>A: 회원을 찾거나 만들고 세션을 새로 시작
    A-->>U: 세션 쿠키와 함께 FE 화면으로 이동
```

브라우저는 FE 주소 하나만 본다. `/api` 는 FE 서버가 BE로 넘긴다(FE 작업 규칙). 그래서 CORS 설정이 없고 쿠키도 한 도메인에만 있다.

### 2.1 회원을 구분하는 값

- **서비스가 주는 바뀌지 않는 ID로만 구분한다.** GitHub는 `id`, Google은 `sub` 다.
- GitHub 아이디(`login`)와 이메일로 구분하지 않는다. 둘 다 바뀔 수 있고, 버린 GitHub 아이디는 다른 사람이 가져갈 수 있다. ([GitHub](https://docs.github.com/en/apps/oauth-apps/building-oauth-apps/best-practices-for-creating-an-oauth-app), [Google](https://developers.google.com/identity/openid-connect/openid-connect))
- **이메일이 같아도 두 로그인을 자동으로 합치지 않는다.** GitHub로 가입한 사람이 Google로 로그인하면 새 회원이 된다. 로그인한 상태에서 다른 로그인 수단을 연결하는 기능은 나중에 만들며, 테이블은 이미 그 모양이다.
- 권한은 최소로 요청한다. GitHub는 scope 없이, Google은 `openid profile` 만 쓴다. Spring의 GitHub 기본 설정은 `read:user` 를 요청하므로 쓰지 않고 직접 등록한다.
- 서비스가 준 토큰은 사용자 정보를 읽는 데만 쓰고 버린다. Spring은 기본으로 메모리에 보관하므로, 아무것도 보관하지 않는 구현으로 바꾼다.

### 2.2 세션

- Spring Session JDBC를 쓴다. **세션에는 회원 ID만 담는다.** Spring은 기본으로 서비스가 준 프로필 전체를 담으므로, 로그인에 성공하면 회원 ID만 있는 인증 정보로 바꿔 저장한다. 세션의 주인 이름(`principal_name`)도 회원 ID로 두어, 탈퇴할 때 그 회원의 세션을 모두 찾을 수 있게 한다.
- 로그인하면 세션 ID를 새로 만든다.
- 세션의 기본 수명은 30분이고(로그인 도중 상태), 로그인에 성공하면 마지막 요청부터 30일로 늘린다. 언제 끝나는지는 서버가 정한다. 쿠키 수명은 그보다 길게 두어, 계속 쓰는 사람이 30일 만에 로그아웃되지 않게 한다.
- 공개 글을 읽거나 401로 거부된 요청은 세션을 만들지 않는다.
- 세션 쿠키는 `HttpOnly`, `Secure`, `SameSite=Lax` 로 둔다. BE는 FE 서버 뒤에 있어 HTTPS인지 스스로 알 수 없으므로 `Secure` 를 직접 지정한다. 로컬에서만 환경 변수로 끈다.
- 내용을 바꾸는 요청은 CSRF 토큰을 확인한다. Spring Security의 `csrf.spa()` 를 쓴다. FE는 쿠키 `XSRF-TOKEN` 의 값을 헤더 `X-XSRF-TOKEN` 으로 보낸다. 이 쿠키는 FE가 읽어야 하므로 `HttpOnly` 가 아니고, `Secure` 는 세션 쿠키와 같다. 로그인하거나 로그아웃하면 토큰이 바뀐다.
- **API는 기본이 로그인 필요다.** 누구나 볼 수 있는 경로만 따로 적어 연다. 로그인하지 않은 요청은 401 `LOGIN_REQUIRED`, CSRF 토큰이 틀린 요청은 403 `CSRF_INVALID` 로 답한다. 보안 필터에서 생긴 오류도 `ApiExceptionHandler` 로 넘겨 한 곳에서 만든다.

### 2.3 주소와 키

- 콜백 주소와 로그인 뒤에 돌아갈 주소는 환경 변수 `WEB_ORIGIN` 으로 만든다. 요청 헤더의 호스트 이름을 믿지 않는다.
- 로그인에 성공하면 `/login/complete`, 실패하거나 취소하면 `/login?error=failed` 로 보낸다. 돌아갈 주소를 요청에서 받지 않는다. 로그인 전에 보던 화면은 FE가 기억한다.
- 키는 환경마다 따로 발급한다. 로컬과 CI는 `.env.example` 의 가짜 값으로도 앱이 뜨고, 실제 로그인만 되지 않는다.

| 환경 변수 | 뜻 |
|---|---|
| `WEB_ORIGIN` | 브라우저가 보는 주소. 로컬은 `http://localhost:3000` |
| `COOKIE_SECURE` | 쿠키의 `Secure`. 기본값은 `true`, 로컬만 `false` |
| `GITHUB_CLIENT_ID`, `GITHUB_CLIENT_SECRET` | GitHub OAuth App |
| `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET` | Google OAuth 클라이언트 |

## 3. 규칙

TDD로 만들 대상이다.

1. 같은 로그인 수단으로 다시 로그인하면 같은 회원이다. 첫 로그인이 동시에 두 번 들어와도 회원은 하나만 생긴다.
2. 이름은 첫 로그인 때 서비스의 이름으로 채운다. 없으면 GitHub 아이디, 그것도 없으면 `새 회원` 이다. 그 뒤로는 로그인해도 덮어쓰지 않는다.
3. **블로그를 만들기 전에는 아무것도 공개되지 않는다.** Google의 이름은 실명일 때가 많으므로, FE는 블로그를 만드는 화면에서 이름을 보여주고 고치게 한다.
4. 블로그는 회원마다 하나다. 두 번째는 `BLOG_ALREADY_EXISTS` 로 거부한다.
5. 주소는 영문 소문자와 숫자를 `-` 로 이어 3~30자로 쓴다. 대문자는 소문자로 바꾼다. 이미 있으면 `BLOG_ADDRESS_TAKEN`, 운영자로 오해할 수 있는 주소(`admin`, `official`, `overwrit` 등)는 `BLOG_INVALID` 로 거부한다.
6. 글을 발행하려면 블로그가 있어야 한다. 없으면 `BLOG_REQUIRED` 로 거부한다. 초안은 블로그 없이도 쓴다.
7. 이름, 블로그 제목과 소개는 본인만 고친다.
8. 회원 ID와 블로그 ID는 공개 API에 넣지 않는다. ID에 만든 시각이 들어 있어 가입한 때가 드러난다.

주소에 한글을 받지 않는 이유: 비슷하게 생긴 글자로 남을 흉내 내기 어렵고, 나중에 `dane.도메인` 같은 하위 도메인으로도 그대로 쓸 수 있다.

### 제한

| 대상 | 제한 | 막는 곳 |
|---|---|---|
| 이름 | 1~30자 | 도메인, DB |
| 블로그 주소 | 3~30자, 위 형식 | 도메인, DB |
| 블로그 제목 | 1~50자 | 도메인, DB |
| 블로그 소개 | 200자. 비워도 된다 | 도메인, DB |

이름과 제목은 앞뒤 공백을 지우고 NFC로 맞춘다. 서비스가 준 이름은 먼저 이렇게 맞춘 뒤, 비어 있으면 규칙 2의 다음 값을 쓰고, 30자를 넘으면 자른다. 글자 수는 이모지도 하나로 세며, 이모지 중간에서 자르지 않는다.

## 4. 테이블

아래 초안은 PostgreSQL 18.7에서 확인했다. 기능을 만들 때 마이그레이션으로 옮기고 여기서 지운다.

```sql
CREATE TABLE members (
    id         uuid        NOT NULL,
    name       text        NOT NULL,
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    CONSTRAINT pk_members PRIMARY KEY (id),
    CONSTRAINT ck_members_name CHECK (char_length(name) BETWEEN 1 AND 30)
);

CREATE TABLE member_identities (
    id               uuid        NOT NULL,
    member_id        uuid        NOT NULL,
    provider         text        NOT NULL,
    provider_user_id text        NOT NULL,
    created_at       timestamptz NOT NULL,
    CONSTRAINT pk_member_identities PRIMARY KEY (id),
    CONSTRAINT fk_member_identities_members FOREIGN KEY (member_id) REFERENCES members (id) ON DELETE CASCADE,
    CONSTRAINT uq_member_identities_provider_provider_user_id UNIQUE (provider, provider_user_id),
    CONSTRAINT uq_member_identities_member_id_provider UNIQUE (member_id, provider),
    CONSTRAINT ck_member_identities_provider CHECK (provider IN ('GITHUB', 'GOOGLE'))
);

CREATE TABLE blogs (
    id          uuid        NOT NULL,
    member_id   uuid        NOT NULL,
    address     text        NOT NULL,
    title       text        NOT NULL,
    description text        NOT NULL,
    created_at  timestamptz NOT NULL,
    updated_at  timestamptz NOT NULL,
    CONSTRAINT pk_blogs PRIMARY KEY (id),
    CONSTRAINT uq_blogs_member_id UNIQUE (member_id),
    CONSTRAINT uq_blogs_address UNIQUE (address),
    CONSTRAINT ck_blogs_address CHECK (
        char_length(address) BETWEEN 3 AND 30 AND address ~ '^[a-z0-9]+(-[a-z0-9]+)*$'
    ),
    CONSTRAINT ck_blogs_title CHECK (char_length(title) BETWEEN 1 AND 50),
    CONSTRAINT ck_blogs_description CHECK (char_length(description) <= 200)
);
```

- `blogs.member_id` 에는 외래 키를 걸지 않는다. 다른 도메인이다.
- 소개를 쓰지 않으면 `NULL` 이 아니라 빈 문자열이다.
- 세션 테이블(`spring_session`, `spring_session_attributes`)은 Spring Session이 정한 이름과 모양을 그대로 쓴다. 만드는 일은 다른 테이블처럼 Flyway가 한다.
- 로그인, 내 블로그, 주소로 블로그 찾기는 모두 유일 제약의 인덱스를 쓴다. 따로 만들 인덱스는 없다.

## 5. API

| 메서드와 경로 | 하는 일 | 누가 |
|---|---|---|
| `GET /api/v1/auth/login/{provider}` | 로그인 시작. `github`, `google` | 누구나 |
| `GET /api/v1/auth/callback/{provider}` | 로그인 마무리. 서비스가 부른다 | 누구나 |
| `POST /api/v1/auth/logout` | 로그아웃 | 회원 |
| `GET /api/v1/members/me` | 내 정보 | 회원 |
| `PUT /api/v1/members/me` | 이름 고치기 | 회원 |
| `POST /api/v1/members/me/blog` | 블로그 만들기 | 회원 |
| `GET /api/v1/members/me/blog` | 내 블로그. 없으면 `BLOG_NOT_FOUND` | 회원 |
| `PUT /api/v1/members/me/blog` | 제목과 소개 고치기 | 회원 |
| `GET /api/v1/blogs/{address}` | 블로그 정보와 필자 이름 | 누구나 |
| `GET /api/v1/blogs/{address}/posts` | 공개 글 목록 | 누구나 |
| `GET /api/v1/blogs/{address}/posts/{slug}` | 공개 글 읽기 | 누구나 |
| `GET /api/v1/blogs/{address}/tags` | 태그와 태그별 공개 글 수 | 누구나 |

- 아래 세 개는 지금의 `/api/v1/members/{memberId}/...` 를 대신한다. FE가 아직 쓰지 않으므로 옛 경로는 바로 지운다.
- FE의 블로그 화면 주소는 `/@{address}` 다.
- 도메인끼리는 `post` → `blog` → `member` 방향으로만 상대의 유스케이스를 부른다.

## 6. 만드는 순서

작은 PR로 나눈다.

1. 로그인, 로그아웃, 내 정보 조회와 이름 고치기. `FIXED_MEMBER_ID` 를 없앤다
2. 블로그 만들기와 고치기, 발행할 때 블로그 확인
3. 공개 조회 경로를 블로그 주소로 바꾸기

그다음 [글 도메인](POST.md)의 휴지통을 만들고, 이어서 회원 탈퇴를 만든다.

## 7. 나중에 정할 것

- **회원 탈퇴:** 글, 블로그, 로그인 수단, 세션을 함께 지워야 해서 휴지통 다음에 설계한다. 탈퇴한 회원의 블로그 주소를 남이 다시 쓰지 못하게 하는 방법도 그때 정한다.
- **실제 이용자를 받기 전:** 이용약관과 개인정보 처리방침, 동의한 기록이 필요하다.
- **프로필 사진:** 이미지 올리기를 만든 뒤에 넣는다. GitHub나 Google의 사진 주소를 그대로 쓰지 않는다.
