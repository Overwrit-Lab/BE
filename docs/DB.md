# DB 규칙

PostgreSQL 18 기준이다. 마이그레이션 파일을 다루는 방법은 [작업 규칙](CONVENTIONS.md) 7절에 있다.

## 1. 이름

| 대상 | 규칙 | 예 |
|---|---|---|
| 테이블 | snake_case 복수형. `tb_` 같은 머리말을 붙이지 않는다 | `posts` |
| 딸린 테이블 | 주인 테이블의 단수형을 앞에 붙인다 | `post_publications` |
| 컬럼 | snake_case. 줄임말을 쓰지 않는다 | `content_schema_version` |
| 기본 키 | `id`. 1:1로 딸린 테이블은 주인의 ID를 그대로 쓴다 | `posts.id`, `post_publications.post_id` |
| 다른 테이블의 ID | `<단수형>_id`. 역할이 분명하면 역할 이름을 쓴다 | `post_id`, `author_id` |
| 시각 | `<동작>_at` | `first_published_at` |
| 참·거짓 | `is_<상태>` | `is_public` |

제약과 인덱스에는 반드시 이름을 붙인다. 오류 메시지만 보고 어떤 규칙이 깨졌는지 알 수 있어야 한다.

| 종류 | 형식 | 예 |
|---|---|---|
| 기본 키 | `pk_<테이블>` | `pk_posts` |
| 외래 키 | `fk_<테이블>_<대상 테이블>` | `fk_post_publications_posts` |
| 유일 | `uq_<테이블>_<컬럼들>` | `uq_posts_author_id_slug` |
| 검사 | `ck_<테이블>_<컬럼이나 규칙>` | `ck_posts_status` |
| 인덱스 | `ix_<테이블>_<컬럼들>` | `ix_posts_author_id_edited_at_id` |

## 2. 타입

| 값 | 타입 | 이유 |
|---|---|---|
| ID | `uuid`, UUIDv7 | 저장하기 전에 도메인이 ID를 만들 수 있고, 주소에서 글 수를 짐작할 수 없다. 시간순이라 인덱스에도 무리가 적다 |
| 문자열 | `text` | 길이 제한이 필요하면 `CHECK` 로 건다. `varchar(n)` 과 성능 차이가 없다 |
| 정해진 값 | `text` + `CHECK`, 대문자 snake_case | 값을 추가하거나 뺄 때 PostgreSQL `enum` 보다 바꾸기 쉽다. 순번(숫자)으로 저장하지 않는다 |
| 시각 | `timestamptz` | UTC로 다룬다 |
| 블록 본문 | `jsonb` | 통째로 읽고 쓴다. 조건 검색에 쓰는 값은 컬럼으로 뺀다 |
| 단순한 문자열 목록 | `text[]` | 항목에 설명이나 ID 같은 속성이 생기면 테이블로 나눈다 |

- UUIDv7에는 만든 시각이 들어 있다. 시각이 드러나면 안 되는 값(인증 링크 주소 등)에는 쓰지 않는다.
- `jsonb` 는 `\u0000` 문자를 저장하지 못한다. 오류 기록을 붙여넣을 때 들어올 수 있으므로 도메인 검증에서 먼저 거부한다.

## 3. 제약

- **기본은 `NOT NULL` 이다.** `NULL` 은 '아직 없음'처럼 뜻이 분명할 때만 허용하고 설계 문서에 적는다.
- `DEFAULT` 를 쓰지 않는다. 값은 도메인이 정한다. 기존 행을 채우는 마이그레이션만 예외다.
- 규칙은 도메인이 검사하고, DB는 깨지면 안 되는 것만 한 번 더 막는다: 유일성, 정해진 값, 상태에 따라 꼭 있어야 하는 값.
- **외래 키는 같은 도메인 안에서만 건다.** 다른 도메인의 ID는 값만 저장하고 외래 키를 걸지 않는다(작업 규칙 4.1절). 대상이 있는지는 유스케이스가 확인한다.
- `ON DELETE CASCADE` 는 주인 없이는 뜻이 없는 딸린 테이블에만 쓴다.
- 트리거와 저장 프로시저를 쓰지 않는다.

## 4. 공통 컬럼

- 애그리거트의 주 테이블은 `created_at`, `updated_at` 을 갖는다.
- 여러 화면에서 동시에 고칠 수 있으면 `version bigint` 로 덮어쓰기를 막는다.
- 바꾸지 않는 기록(인증 본문 사본 등)에는 `updated_at` 과 `version` 을 두지 않는다.

## 5. 삭제

- **기본은 행을 실제로 지운다.**
- 되살리는 기능이 있는 테이블만 `deleted_at` 을 둔다. **보관 기간을 정하고, 기간이 지나면 실제로 지운다.** 지금은 `posts` 만 해당한다(30일, [글 도메인 설계](POST.md) 2.1절).
- 다른 도메인에 딸린 데이터가 있으면 완전히 지우는 유스케이스가 함께 정리한다.

## 6. 인덱스

- 실제 조회가 있을 때 만들고, PR에 그 조회를 적는다.
- 같은 도메인 안의 외래 키 컬럼에는 인덱스를 둔다. 기본 키나 유일 제약의 첫 컬럼이면 따로 만들지 않는다.
- 데이터가 있는 큰 테이블에는 `CREATE INDEX CONCURRENTLY` 를 쓴다. 이 구문은 트랜잭션 밖에서 돌려야 하므로 파일을 따로 나눈다.

## 7. 전체 테이블

**상세 설계는 도메인을 만들 때 한다.** '초안'은 이름과 관계만 잡아 둔 것이다.

| 도메인 | 테이블 | 담는 것 | 상태 |
|---|---|---|---|
| `post` | `posts` | 필자가 편집 중인 글과 상태 | [설계함](POST.md) |
| `post` | `post_publications` | 독자에게 보이는 공개본 | [설계함](POST.md) |
| `member` | `members` | 회원 | [설계함](MEMBER.md) |
| `member` | `member_identities` | 로그인 수단 | [설계함](MEMBER.md) |
| `member` | `spring_session`, `spring_session_attributes` | 로그인 세션. 이름과 모양은 Spring Session이 정한 대로 쓴다 | [설계함](MEMBER.md) |
| `blog` | `blogs` | 블로그 주소, 제목, 소개. 회원마다 하나 | [설계함](MEMBER.md) |
| `blog` | `series`, `series_posts` | 시리즈와 글 순서 | 초안 |
| `authorship` | `writing_records` | 작성 과정 요약 수치 | 초안 |
| `authorship` | `certificates` | 인증한 시점의 본문 사본과 시각 | 초안 |

```mermaid
erDiagram
    posts ||--o| post_publications : "공개본 (외래 키)"
    members ||..o{ posts : "author_id"
    members ||--o{ member_identities : ""
    members ||..o| blogs : "member_id"
    blogs ||--o{ series : ""
    series ||--o{ series_posts : ""
    posts ||..o{ series_posts : "post_id"
    posts ||..o| writing_records : "post_id"
    posts ||..o{ certificates : "post_id"
```

실선은 외래 키, 점선은 ID 값만 갖는 관계다.
