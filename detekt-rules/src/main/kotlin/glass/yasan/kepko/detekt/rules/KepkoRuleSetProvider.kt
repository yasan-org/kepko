package glass.yasan.kepko.detekt.rules

import dev.detekt.api.RuleName
import dev.detekt.api.RuleSet
import dev.detekt.api.RuleSetId
import dev.detekt.api.RuleSetProvider

public class KepkoRuleSetProvider : RuleSetProvider {

    override val ruleSetId: RuleSetId = RuleSetId(RULE_SET_ID)

    override fun instance(): RuleSet = RuleSet(
        id = ruleSetId,
        rules = mapOf(
            RuleName(UseKepkoRule.RULE_NAME) to ::UseKepkoRule,
            RuleName(UnusedScaffoldPadding.RULE_NAME) to ::UnusedScaffoldPadding,
        ),
    )

    public companion object {
        public const val RULE_SET_ID: String = "kepko"
    }
}
