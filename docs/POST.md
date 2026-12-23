# 글 도메인 설계

`post` 도메인의 상태, 규칙, 테이블, API다. 이름과 타입의 규칙은 [DB 규칙](DB.md), 본문 JSON은 FE의 [블록 형식](https://github.com/Overwrit-Lab/FE/blob/dev/docs/BLOCKS.md)을 따른다.

## 1. 편집본과 공개본을 나눈다

발행한 글을 고치는 동안에도 자동 저장이 돈다. 본문을 한 곳에만 두면 **고치다 만 내용이 독자에게 바로 보인다.** 그래서 테이블을 둘로 나눈다.

| 테이블 | 누가 보나 | 언제 바뀌나 |
|---|---|---|
| `posts` | 필자만 | 자동 저장할 때마다 |
| `post_publications` | 독자 | 필자가 발행을 누를 때만 |

독자용 조회는 본문과 제목을 `post_publications` 에서만 읽는다. 인증 본문 사본은 이와 별개로 `authorship` 도메인이 보관한다.

## 2. 상태

```mermaid
stateDiagram-v2
    [*] --> DRAFT : 새 글
    DRAFT --> PUBLISHED : 발행
    PUBLISHED --> PUBLISHED : 다시 발행
    PUBLISHED --> PRIVATE : 비공개로 전환
    PRIVATE --> PUBLISHED : 발행
```

삭제는 상태가 아니라 `deleted_at` 으로 나타낸다(2.1절).

| 상태 | 뜻 | 공개본 | 독자 |
|---|---|---|---|
| `DRAFT` | 한 번도 발행하지 않음 | 없음 | 볼 수 없음 |
| `PUBLISHED` | 공개 중 | 있음 | 볼 수 있음 |
| `PRIVATE` | 발행했다가 내림 | 있음 | 볼 수 없음 |

- 모든 상태에서 편집하고 휴지통으로 보낼 수 있다.
- 한 번 발행한 글은 `DRAFT` 로 돌아가지 않는다.
- 비공개 글을 다시 발행하면 그때의 편집본으로 공개본을 바꾼다.

### 2.1 휴지통

- 글을 삭제하면 휴지통으로 가고, **30일 뒤 완전히 지운다.** 필자는 그 전에 되살리거나 바로 완전히 지울 수 있다.
- **공개 중인 글은 휴지통으로 가면서 `PRIVATE` 가 된다.** 그래서 `PUBLISHED` 인 글은 언제나 휴지통 밖에 있고, 공개 조회에서 휴지통 조건을 빠뜨려도 지운 글이 보이지 않는다.
- 되살린 글은 `DRAFT` 나 `PRIVATE` 로 돌아온다. 다시 공개하려면 필자가 발행을 누른다.
- 휴지통에 있는 글은 편집하거나 발행할 수 없다.
- 휴지통에 있는 동안에는 주소를 계속 차지한다. 완전히 지우면 같은 주소를 다시 쓸 수 있다.
- 30일이 지난 글은 하루에 한 번 도는 작업이 지운다.

## 3. 규칙

TDD로 만들 대상이다.

1. **작성자만** 편집, 발행, 비공개 전환, 삭제, 되살리기를 할 수 있다. 남의 초안과 비공개 글은 없는 글과 똑같이 `POST_NOT_FOUND` 로 답한다.
2. 발행하려면 제목, 블록 하나 이상, AI 사용 표시, 주소(slug)가 있어야 한다. 본문의 링크와 이미지, 카드 주소는 비었거나 `http`, `https`, `mailto` 여야 한다. 초안은 비어 있거나 쓰다 만 주소가 있어도 저장된다.
3. 주소는 **첫 발행 때 정하고 그 뒤로 바꾸지 않는다.** 필자마다 겹칠 수 없다. 발행하기 전에 필자가 확인하고 고칠 수 있다.
4. 첫 발행 시각은 다시 발행해도 바뀌지 않는다.
5. 편집본을 저장해도 공개본은 바뀌지 않는다.
6. 저장할 때 읽었던 `version` 을 함께 보낸다. 그 사이 다른 화면에서 저장했으면 `POST_VERSION_CONFLICT` 로 거부한다.
7. 가져온 글(`IMPORTED`)이라는 표시는 바꿀 수 없다. 작성 과정 인증을 막는 근거가 된다.
8. 본문은 허용한 블록과 속성만 받는다. 모르는 `schemaVersion`, 위험한 주소 프로토콜(`javascript`, `data`, `blob` 등), PostgreSQL이 저장하지 못하는 문자, 겹치는 블록 ID는 거부한다. 오류에는 위치와 이유만 담고 본문 내용은 넣지 않는다.
9. 휴지통에 넣은 지 30일이 지난 글만 자동으로 지운다. 공개 중이던 글은 되살려도 공개되지 않는다.

### 정해진 값

| 컬럼 | 값 | 뜻 |
|---|---|---|
| `kind` | `DEV`, `PAPER` | 개발·IT 실무 글, 논문 글 |
| `origin` | `WRITTEN`, `IMPORTED` | 에디터에서 씀, 마크다운으로 가져옴 |
| `ai_usage` | `NONE` | 직접 작성 |
| | `ASSISTED` | AI 도움(맞춤법, 자료 정리) |
| | `DRAFTED` | AI 초안, 사람 편집 |
| | `GENERATED` | AI 작성 |

### 제한

| 대상 | 제한 | 막는 곳 |
|---|---|---|
| 제목, 주소 | 200자 | 도메인, DB |
| 요약 | 300자 | 도메인, DB |
| 태그 | 10개, 하나에 30자 | 도메인 |
| 본문 | JSON 1MB, 블록 중첩 50단계 | 도메인 |

숫자는 시작값이다. 써 보고 바꾼다.

## 4. 테이블

PostgreSQL 18.7에서 제약과 조회 계획을 확인한 초안이다. 마이그레이션 파일을 만들면 그 파일이 원본이 되므로, 아래 SQL은 지우고 파일을 링크한다.

```sql
CREATE TABLE posts (
    id                     uuid        NOT NULL,
    author_id              uuid        NOT NULL,
    kind                   text        NOT NULL,
    origin                 text        NOT NULL,
    status                 text        NOT NULL,
    slug                   text,
    title                  text        NOT NULL,
    content                jsonb       NOT NULL,
    content_schema_version integer     NOT NULL,
    tags                   text[]      NOT NULL,
    ai_usage               text,
    version                bigint      NOT NULL,
    created_at             timestamptz NOT NULL,
    updated_at             timestamptz NOT NULL,
    edited_at              timestamptz NOT NULL,
    first_published_at     timestamptz,
    deleted_at             timestamptz,
    CONSTRAINT pk_posts PRIMARY KEY (id),
    CONSTRAINT uq_posts_author_id_slug UNIQUE (author_id, slug),
    CONSTRAINT ck_posts_kind CHECK (kind IN ('DEV', 'PAPER')),
    CONSTRAINT ck_posts_origin CHECK (origin IN ('WRITTEN', 'IMPORTED')),
    CONSTRAINT ck_posts_status CHECK (status IN ('DRAFT', 'PUBLISHED', 'PRIVATE')),
    CONSTRAINT ck_posts_ai_usage CHECK (ai_usage IN ('NONE', 'ASSISTED', 'DRAFTED', 'GENERATED')),
    CONSTRAINT ck_posts_title CHECK (char_length(title) <= 200),
    CONSTRAINT ck_posts_slug CHECK (char_length(slug) BETWEEN 1 AND 200),
    CONSTRAINT ck_posts_content CHECK (jsonb_typeof(content) = 'array'),
    CONSTRAINT ck_posts_published CHECK (
        (status = 'DRAFT') = (slug IS NULL)
        AND (status = 'DRAFT') = (first_published_at IS NULL)
    ),
    CONSTRAINT ck_posts_deleted CHECK (deleted_at IS NULL OR status <> 'PUBLISHED')
);

CREATE INDEX ix_posts_author_id_edited_at ON posts (author_id, edited_at DESC);
CREATE INDEX ix_posts_author_id_first_published_at ON posts (author_id, first_published_at DESC)
    WHERE status = 'PUBLISHED';
CREATE INDEX ix_posts_deleted_at ON posts (deleted_at) WHERE deleted_at IS NOT NULL;

CREATE TABLE post_publications (
    post_id                uuid        NOT NULL,
    title                  text        NOT NULL,
    summary                text        NOT NULL,
    content                jsonb       NOT NULL,
    content_schema_version integer     NOT NULL,
    tags                   text[]      NOT NULL,
    ai_usage               text        NOT NULL,
    published_at           timestamptz NOT NULL,
    CONSTRAINT pk_post_publications PRIMARY KEY (post_id),
    CONSTRAINT fk_post_publications_posts FOREIGN KEY (post_id) REFERENCES posts (id) ON DELETE CASCADE,
    CONSTRAINT ck_post_publications_ai_usage CHECK (ai_usage IN ('NONE', 'ASSISTED', 'DRAFTED', 'GENERATED')),
    CONSTRAINT ck_post_publications_title CHECK (char_length(title) BETWEEN 1 AND 200),
    CONSTRAINT ck_post_publications_summary CHECK (char_length(summary) <= 300),
    CONSTRAINT ck_post_publications_content CHECK (jsonb_typeof(content) = 'array')
);
```

`NULL` 의 뜻: `slug` 와 `first_published_at` 은 아직 발행하지 않음, `ai_usage` 는 아직 고르지 않음, `deleted_at` 은 휴지통에 있지 않음.

| 컬럼 | 설명 |
|---|---|
| `posts.updated_at` | 상태 변경까지 포함해 행이 바뀐 시각 |
| `posts.edited_at` | 필자가 내용을 고친 시각. `post_publications.published_at` 보다 늦으면 '발행하지 않은 수정 있음' |
| `post_publications.published_at` | 지금 공개본을 발행한 시각 |

- **본문은 블록마다 행으로 나누지 않는다.** 항상 통째로 읽고 쓰며, 블록 순서와 중첩을 그대로 지킬 수 있다. 카드 내용으로 검색하는 기능이 생기면 그때 필요한 값만 컬럼으로 뺀다.
- **태그는 `text[]` 로 둔다.** 편집본과 공개본의 태그가 다를 수 있고, 지금은 태그에 이름밖에 없다. 태그 구독이나 설명이 생기면 테이블로 나눈다.
- **수정 이력은 저장하지 않는다.** 기획서의 첫 버전 범위에 없다.

### 인덱스를 쓰는 조회

| 조회 | 인덱스 |
|---|---|
| 내 글 목록, 최근에 고친 순 | `ix_posts_author_id_edited_at` |
| 블로그의 공개 글 목록, 최신순. 태그로 거르기 포함 | `ix_posts_author_id_first_published_at` |
| 공개 글 하나 | `uq_posts_author_id_slug` |
| 완전히 지울 글 찾기 | `ix_posts_deleted_at` |

## 5. API

| 메서드와 경로 | 하는 일 | 누가 |
|---|---|---|
| `POST /api/v1/posts` | 초안 만들기 | 회원 |
| `GET /api/v1/posts/{postId}` | 편집본 열기 | 작성자 |
| `PUT /api/v1/posts/{postId}` | 편집본 저장(자동 저장) | 작성자 |
| `POST /api/v1/posts/{postId}/publish` | 발행, 다시 발행 | 작성자 |
| `POST /api/v1/posts/{postId}/unpublish` | 비공개로 전환 | 작성자 |
| `DELETE /api/v1/posts/{postId}` | 휴지통으로 보내기 | 작성자 |
| `POST /api/v1/posts/{postId}/restore` | 되살리기 | 작성자 |
| `DELETE /api/v1/posts/{postId}/permanently` | 휴지통에서 완전히 지우기 | 작성자 |
| `GET /api/v1/members/me/trash` | 휴지통 목록 | 회원 |
| `GET /api/v1/members/me/posts` | 내 글 목록 | 회원 |
| `GET /api/v1/members/{memberId}/posts` | 공개 글 목록 | 누구나 |
| `GET /api/v1/members/{memberId}/posts/{slug}` | 공개 글 읽기 | 누구나 |

- 블로그 주소(`@아이디`)가 생기면 공개 조회의 `{memberId}` 를 블로그 주소로 바꾼다. 배포하기 전에 바꾸므로 호환성 문제는 없다.
- 로그인을 만들기 전에는 고정된 시험용 회원 ID를 쓴다. 이 상태로 배포하지 않는다.

## 6. 만드는 순서

작은 PR로 나눈다.

1. 본문 블록 검증(순수 도메인) - `PostContent`
2. 초안 만들기, 열기, 저장과 마이그레이션
3. 발행, 비공개 전환, 공개 조회
4. 글 목록과 태그
5. 휴지통: 삭제, 되살리기, 30일 뒤 완전히 지우기
