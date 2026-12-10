package glass.yasan.kepko.detekt.rules

import dev.detekt.api.RuleName
import dev.detekt.api.RuleSetProvider
import java.util.ServiceLoader
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class KepkoRuleSetProviderTest {

    @Test
    fun givenTheServiceFile_whenLoadingProviders_thenFindsTheKepkoRuleSet() {
        // when
        val providers = ServiceLoader.load(RuleSetProvider::class.java).toList()

        // then
        assertTrue(providers.any { provider -> provider is KepkoRuleSetProvider })
    }

    @Test
    fun givenTheProvider_whenCreatingTheRuleSet_thenItHoldsBothRules() {
        // when
        val ruleSet = KepkoRuleSetProvider().instance()

        // then
        assertEquals(KepkoRuleSetProvider.RULE_SET_ID, ruleSet.id.value)
        assertEquals(
            setOf(RuleName(UseKepkoRule.RULE_NAME), RuleName(UnusedScaffoldPadding.RULE_NAME)),
            ruleSet.rules.keys,
        )
    }

    @Test
    fun givenTheBundledConfig_whenReadingIt_thenItEnablesBothRules() {
        // when
        val config = assertNotNull(javaClass.getResource("/config/config.yml")).readText()

        // then
        assertEquals(
            """
            ${KepkoRuleSetProvider.RULE_SET_ID}:
              ${UseKepkoRule.RULE_NAME}:
                active: true
              ${UnusedScaffoldPadding.RULE_NAME}:
                active: true
                severity: error
            """.trimIndent(),
            config.trim(),
        )
    }
}
