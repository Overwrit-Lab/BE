package com.overwrit.post.domain.vo

/** 개발·IT 실무 글, 논문 글 */
enum class PostKind { DEV, PAPER }

/** 에디터에서 씀, 마크다운으로 가져옴 */
enum class PostOrigin { WRITTEN, IMPORTED }

enum class PostStatus { DRAFT, PUBLISHED, PRIVATE }

/** 직접 작성, AI 도움, AI 초안을 사람이 편집, AI 작성 */
enum class AiUsage { NONE, ASSISTED, DRAFTED, GENERATED }
