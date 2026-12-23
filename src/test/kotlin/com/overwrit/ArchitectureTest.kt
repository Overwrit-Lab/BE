package com.overwrit

import com.tngtech.archunit.core.domain.JavaClass
import com.tngtech.archunit.core.importer.ClassFileImporter
import com.tngtech.archunit.core.importer.ImportOption
import com.tngtech.archunit.lang.ArchCondition
import com.tngtech.archunit.lang.ArchRule
import com.tngtech.archunit.lang.ConditionEvents
import com.tngtech.archunit.lang.SimpleConditionEvent
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses
import org.junit.jupiter.api.Test

/** docs/CONVENTIONS.md 4.1절의 의존 방향을 검사한다. */
class ArchitectureTest {
    private val production =
        ClassFileImporter()
            .withImportOption(ImportOption.DoNotIncludeTests())
            .importPackages(ROOT)

    @Test
    fun `domain은 프레임워크와 바깥 계층을 모른다`() =
        verify(
            noClasses()
                .that()
                .resideInAPackage("$ROOT.*.domain..")
                .should()
                .dependOnClassesThat()
                .resideInAnyPackage(
                    "org.springframework..",
                    "jakarta.persistence..",
                    "org.hibernate..",
                    "com.fasterxml.jackson..",
                    "tools.jackson..",
                    "$ROOT.*.application..",
                    "$ROOT.*.infrastructure..",
                    "$ROOT.*.interfaces..",
                ),
        )

    @Test
    fun `application은 infrastructure와 interfaces를 모른다`() =
        verify(
            noClasses()
                .that()
                .resideInAPackage("$ROOT.*.application..")
                .should()
                .dependOnClassesThat()
                .resideInAnyPackage("$ROOT.*.infrastructure..", "$ROOT.*.interfaces.."),
        )

    @Test
    fun `interfaces는 application만 부른다`() =
        verify(
            noClasses()
                .that()
                .resideInAPackage("$ROOT.*.interfaces..")
                .should()
                .dependOnClassesThat()
                .resideInAnyPackage("$ROOT.*.domain..", "$ROOT.*.infrastructure.."),
        )

    @Test
    fun `infrastructure는 interfaces를 모른다`() =
        verify(
            noClasses()
                .that()
                .resideInAPackage("$ROOT.*.infrastructure..")
                .should()
                .dependOnClassesThat()
                .resideInAPackage("$ROOT.*.interfaces.."),
        )

    @Test
    fun `다른 도메인의 domain과 infrastructure를 직접 쓰지 않는다`() = verify(classes().should(notUseInternalsOfOtherContexts()))

    // 아직 클래스가 없는 계층이 있어도 통과시킨다.
    private fun verify(rule: ArchRule) = rule.allowEmptyShould(true).check(production)

    private fun notUseInternalsOfOtherContexts() =
        object : ArchCondition<JavaClass>("다른 도메인의 내부를 쓰지 않는다") {
            override fun check(
                item: JavaClass,
                events: ConditionEvents,
            ) {
                item.directDependenciesFromSelf
                    .filter { dependency ->
                        val (context, layer) = locate(dependency.targetClass) ?: return@filter false
                        layer in INTERNAL_LAYERS && context !in setOf("shared", locate(item)?.first)
                    }.forEach { events.add(SimpleConditionEvent.violated(item, it.description)) }
            }
        }

    /** com.overwrit.post.domain.entity.Post -> (post, domain) */
    private fun locate(type: JavaClass): Pair<String, String>? {
        if (!type.packageName.startsWith("$ROOT.")) return null
        val parts = type.packageName.removePrefix("$ROOT.").split(".")
        return parts.first() to parts.getOrElse(1) { "" }
    }

    private companion object {
        const val ROOT = "com.overwrit"
        val INTERNAL_LAYERS = setOf("domain", "infrastructure")
    }
}
