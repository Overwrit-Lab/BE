package com.overwrit.post.domain.vo

/**
 * 글에 쓸 수 있는 블록과 속성. FE의 docs/BLOCKS.md와 같아야 한다.
 * [content] 가 null이면 content 속성을 갖지 않는 블록이다.
 */
private enum class BlockType(
    val json: String,
    val props: Map<String, Rule> = emptyMap(),
    val optionalProps: Map<String, Rule> = emptyMap(),
    val content: Rule? = null,
) {
    HEADING("heading", mapOf("level" to { it.integer(1..6) }), COLORS + ALIGNMENT, ::inlines),
    PARAGRAPH("paragraph", optionalProps = COLORS + ALIGNMENT, content = ::inlines),
    BULLET_LIST_ITEM("bulletListItem", optionalProps = COLORS + ALIGNMENT, content = ::inlines),
    NUMBERED_LIST_ITEM(
        "numberedListItem",
        optionalProps = COLORS + ALIGNMENT + mapOf("start" to { it.nullOr(JsonField::number) }),
        content = ::inlines,
    ),
    QUOTE("quote", optionalProps = COLORS, content = ::inlines),
    CODE("codeBlock", mapOf("language" to TEXT), content = ::plainTexts),
    IMAGE(
        "image",
        mapOf("url" to ::url, "name" to TEXT, "caption" to TEXT),
        COLORS + ALIGNMENT + mapOf("previewWidth" to { it.number() }),
    ),
    TABLE("table", optionalProps = COLORS, content = ::table),
    MATH("mathBlock", content = ::plainTexts),
    PAPER_CARD("paperCard", mapOf("title" to TEXT, "authors" to TEXT, "url" to ::url, "license" to TEXT)),
    EVIDENCE_CARD(
        "evidenceCard",
        mapOf(
            "environment" to TEXT,
            "repositoryUrl" to ::url,
            "errorLog" to TEXT,
            "metrics" to { metrics ->
                metrics.each { it.fields(mapOf("name" to TEXT, "before" to TEXT, "after" to TEXT)) }
            },
            "result" to { it.oneOf(setOf("", "reproduced", "partial", "failed")) },
            "note" to TEXT,
        ),
    ),
    ;

    companion object {
        val BY_JSON = entries.associateBy { it.json }
    }
}

private val TEXT: Rule = { it.string() }

// 색은 테마가 정하므로 화면에서 쓰지 않는다. 붙여넣은 글에 색이 있어도 저장이 막히지 않게 받기만 한다.
private val COLORS = mapOf("backgroundColor" to TEXT, "textColor" to TEXT)
private val ALIGNMENT: Map<String, Rule> =
    mapOf("textAlignment" to { it.oneOf(setOf("left", "center", "right", "justify")) })

private val STYLES: Map<String, Rule> =
    listOf("bold", "italic", "underline", "strike", "code").associateWith { { field -> field.boolean() } }

private val SCHEME = Regex("^([a-z][a-z0-9+.-]*):", RegexOption.IGNORE_CASE)
private val WEB_ADDRESS = Regex("^(https?://[^/?#]|mailto:.)", RegexOption.IGNORE_CASE)
private val DANGEROUS_SCHEMES = setOf("javascript", "vbscript", "data", "blob", "file")

internal fun validateBlocks(blocks: JsonField) {
    val ids = mutableSetOf<String>()

    fun validate(
        blocks: JsonField,
        depth: Int,
    ) {
        blocks.each { block ->
            if (depth > PostContent.MAX_DEPTH) block.reject("블록을 너무 깊이 넣었습니다")
            val type = BlockType.BY_JSON[block.type()] ?: block.reject("허용하지 않은 블록입니다")
            val content = type.content?.let { mapOf("content" to it) }.orEmpty()
            block.fields(
                mapOf<String, Rule>(
                    "id" to { id -> if (id.string().isBlank() || !ids.add(id.string())) id.reject("비었거나 겹치는 ID입니다") },
                    "type" to TEXT,
                    "props" to { it.fields(type.props, type.optionalProps) },
                    "children" to { validate(it, depth + 1) },
                ) + content,
            )
        }
    }
    validate(blocks, depth = 1)
}

private fun plainTexts(content: JsonField) = content.each(::plainText)

private fun plainText(text: JsonField) {
    if (text.type() != "text") text.reject("글자만 넣을 수 있습니다")
    text.fields(mapOf("type" to TEXT, "text" to TEXT, "styles" to { it.fields(emptyMap(), STYLES) }))
}

private fun inlines(content: JsonField) =
    content.each { inline ->
        when (inline.type()) {
            "text" -> {
                plainText(inline)
            }

            "link" -> {
                inline.fields(mapOf("type" to TEXT, "href" to ::url, "content" to ::plainTexts))
            }

            "math" -> {
                inline.fields(
                    mapOf("type" to TEXT, "content" to TEXT),
                    mapOf("props" to { it.fields(emptyMap()) }),
                )
            }

            else -> {
                inline.reject("허용하지 않은 내용입니다")
            }
        }
    }

private fun table(content: JsonField) {
    if (content.type() != "tableContent") content.reject("표여야 합니다")
    val headers: Rule = { it.integer(0..1) }
    val span: Rule = { it.integer(1..1_000) }
    val cell: Rule = { cell ->
        if (cell.type() != "tableCell") cell.reject("표의 칸이어야 합니다")
        cell.fields(
            mapOf(
                "type" to TEXT,
                "content" to ::inlines,
                "props" to { it.fields(emptyMap(), COLORS + ALIGNMENT + mapOf("colspan" to span, "rowspan" to span)) },
            ),
        )
    }
    content.fields(
        mapOf(
            "type" to TEXT,
            "rows" to { rows -> rows.each { row -> row.fields(mapOf("cells" to { it.each(cell) })) } },
        ),
        mapOf(
            "headerRows" to headers,
            "headerCols" to headers,
            "columnWidths" to { widths -> widths.each { it.nullOr(JsonField::number) } },
        ),
    )
}

/** 쓰는 중에도 자동 저장되므로 `localhost:3000` 같은 주소도 받는다. 웹 주소인지는 발행할 때 확인한다. */
private fun url(field: JsonField) {
    // 브라우저는 주소 안의 공백과 제어 문자를 무시하므로 빼고 본다.
    val scheme = SCHEME.find(field.string().filter { it > ' ' })?.groupValues?.get(1)
    if (scheme?.lowercase() in DANGEROUS_SCHEMES) field.reject("허용하지 않은 주소입니다")
    val address = field.string().trim()
    if (field.publishing && address.isNotEmpty() && !WEB_ADDRESS.containsMatchIn(address)) {
        field.reject("발행하려면 http, https, mailto 주소여야 합니다")
    }
}
