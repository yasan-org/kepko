package glass.yasan.kepko.detekt.rules

import com.intellij.psi.PsiElement
import dev.detekt.api.Config
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import dev.detekt.api.RuleName
import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.psi.KtBinaryExpression
import org.jetbrains.kotlin.psi.KtBlockExpression
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtCatchClause
import org.jetbrains.kotlin.psi.KtClassBody
import org.jetbrains.kotlin.psi.KtClassOrObject
import org.jetbrains.kotlin.psi.KtDeclaration
import org.jetbrains.kotlin.psi.KtDestructuringDeclaration
import org.jetbrains.kotlin.psi.KtDotQualifiedExpression
import org.jetbrains.kotlin.psi.KtExpression
import org.jetbrains.kotlin.psi.KtFile
import org.jetbrains.kotlin.psi.KtForExpression
import org.jetbrains.kotlin.psi.KtFunction
import org.jetbrains.kotlin.psi.KtFunctionLiteral
import org.jetbrains.kotlin.psi.KtLambdaExpression
import org.jetbrains.kotlin.psi.KtNameReferenceExpression
import org.jetbrains.kotlin.psi.KtNamedDeclaration
import org.jetbrains.kotlin.psi.KtNamedFunction
import org.jetbrains.kotlin.psi.KtParameter
import org.jetbrains.kotlin.psi.KtParenthesizedExpression
import org.jetbrains.kotlin.psi.KtPropertyAccessor
import org.jetbrains.kotlin.psi.KtPsiUtil
import org.jetbrains.kotlin.psi.KtQualifiedExpression
import org.jetbrains.kotlin.psi.KtUserType
import org.jetbrains.kotlin.psi.KtValueArgumentName
import org.jetbrains.kotlin.psi.KtWhenExpression
import org.jetbrains.kotlin.psi.psiUtil.anyDescendantOfType
import org.jetbrains.kotlin.psi.psiUtil.parents

internal class UnusedScaffoldPadding(config: Config) : Rule(
    config,
    "Reports unused padding parameters in Kepko Scaffold content lambdas.",
) {
    override val ruleName: RuleName = RuleName(RULE_NAME)

    override fun visitCallExpression(expression: KtCallExpression) {
        super.visitCallExpression(expression)
        if (!expression.isKepkoScaffold()) return
        val content = expression.contentLambda() ?: return
        if (!content.usesPadding()) {
            report(Finding(Entity.from(content), "Use the padding provided by Kepko Scaffold in its content."))
        }
    }

    private fun KtCallExpression.isKepkoScaffold(): Boolean {
        val callee = calleeExpression as? KtNameReferenceExpression ?: return false
        val name = callee.getReferencedName()
        val qualified = (parent as? KtQualifiedExpression)?.takeIf { it.selectorExpression == this }
        if (qualified != null) {
            return qualified is KtDotQualifiedExpression &&
                name == SCAFFOLD &&
                qualified.receiverExpression.qualifiedName() == COMPONENT &&
                qualified.hasUnshadowedPackageRoot()
        }

        val file = containingKtFile
        val imports = file.explicitImports(name)
        val fromKepko = if (imports.isEmpty()) {
            name == SCAFFOLD && file.packageFqName.asString() == COMPONENT
        } else {
            imports.all { it.importedFqName?.asString() == "$COMPONENT.$SCAFFOLD" }
        }
        return fromKepko && !hasShadowingDeclaration(name)
    }

    private fun KtQualifiedExpression.hasUnshadowedPackageRoot(): Boolean {
        val root = COMPONENT.substringBefore('.')
        return containingKtFile.explicitImports(root).isEmpty() && !hasShadowingDeclaration(root)
    }

    private fun KtFile.explicitImports(name: String) = importDirectives.filter { directive ->
        !directive.isAllUnder && (directive.aliasName ?: directive.importedFqName?.shortName()?.asString()) == name
    }

    private fun KtExpression.qualifiedName(): String? = when (this) {
        is KtNameReferenceExpression -> getReferencedName()
        is KtDotQualifiedExpression -> {
            val receiver = receiverExpression.qualifiedName()
            val selector = (selectorExpression as? KtNameReferenceExpression)?.getReferencedName()
            if (receiver != null && selector != null) "$receiver.$selector" else null
        }
        else -> null
    }

    private fun KtCallExpression.contentLambda(): KtLambdaExpression? {
        lambdaArguments.singleOrNull()?.let { return it.getLambdaExpression() }
        val arguments = valueArgumentList?.arguments.orEmpty()
        val named = arguments.firstOrNull { it.getArgumentName()?.asName?.asString() == CONTENT }
        if (named != null) return named.getArgumentExpression().asLambda()

        return OVERLOADS.mapNotNull { parameters ->
            val mapped = arguments.mapIndexed { index, argument ->
                argument.getArgumentName()?.asName?.asString() ?: parameters.getOrNull(index)
            }
            if (mapped.any { it !in parameters }) return@mapNotNull null
            val required = parameters.filter { it in REQUIRED_PARAMETERS }
            val contentIndex = mapped.indexOf(CONTENT)
            if (contentIndex >= 0 && mapped.distinct().size == mapped.size && mapped.containsAll(required)
            ) {
                arguments[contentIndex].getArgumentExpression().asLambda()
            } else {
                null
            }
        }.distinct().singleOrNull()
    }

    private fun KtExpression?.asLambda(): KtLambdaExpression? =
        this?.let(KtPsiUtil::safeDeparenthesize) as? KtLambdaExpression

    private fun KtLambdaExpression.usesPadding(): Boolean {
        val parameter = valueParameters.singleOrNull()
        if (parameter?.nameIdentifier?.text == "_") return false
        if (parameter?.destructuringDeclaration != null) return true
        val name = parameter?.name ?: "it"
        return bodyExpression?.anyDescendantOfType<KtNameReferenceExpression> { reference ->
            reference.getReferencedName() == name && reference.isRead() &&
                !reference.hasShadowingDeclaration(name, this)
        } == true
    }

    private fun KtNameReferenceExpression.isRead(): Boolean {
        val expression = parents.takeWhile { it is KtParenthesizedExpression }
            .lastOrNull() ?: this
        return when (val use = expression.parent) {
            is KtQualifiedExpression -> use.selectorExpression != expression
            is KtValueArgumentName, is KtUserType -> false
            is KtBinaryExpression -> use.operationToken != KtTokens.EQ || use.left != expression
            else -> true
        }
    }

    private fun KtExpression.hasShadowingDeclaration(name: String, outerLambda: KtLambdaExpression? = null): Boolean {
        var child: PsiElement = this
        for (scope in parents.takeWhile { it != outerLambda?.functionLiteral }) {
            val shadows = when (scope) {
                is KtBlockExpression -> scope.statements.takeWhile { it != child }
                    .filterIsInstance<KtDeclaration>().any { it.declares(name) }
                is KtFunction -> scope.valueParameters.any { it.declares(name) } ||
                    (scope is KtNamedFunction && scope.name == name) ||
                    (name == "it" && outerLambda != null && scope is KtFunctionLiteral &&
                        scope.isImplicitScaffoldContent())
                is KtClassBody -> scope.declarations.any { it.declares(name) }
                is KtClassOrObject -> scope.primaryConstructorParameters.any { it.declares(name) }
                is KtForExpression -> scope.body?.textRange?.contains(textRange) == true &&
                    (scope.loopParameter?.declares(name) == true ||
                        scope.destructuringDeclaration?.declares(name) == true)
                is KtCatchClause -> scope.catchParameter?.declares(name) == true
                is KtPropertyAccessor -> scope.parameter?.declares(name) == true
                is KtWhenExpression -> child != scope.subjectVariable && scope.subjectVariable?.declares(name) == true
                is KtFile -> scope.declarations.any { declaration ->
                    declaration.declares(name) && !declaration.isKepkoOverload(scope)
                }
                else -> false
            }
            if (shadows) return true
            child = scope
        }
        return false
    }

    // A parameterless-looking lambda may accept zero or one parameter. Without type
    // resolution, assume its "it" could still read the outer padding unless we know
    // the nested lambda is itself a Kepko Scaffold content lambda.
    private fun KtFunctionLiteral.isImplicitScaffoldContent(): Boolean {
        if (hasParameterSpecification()) return false
        val call = parents.filterIsInstance<KtCallExpression>().firstOrNull()
        return call != null && call.contentLambda()?.functionLiteral == this && call.isKepkoScaffold()
    }

    private fun KtDeclaration.declares(name: String): Boolean = when (this) {
        is KtParameter -> this.name == name || destructuringDeclaration?.declares(name) == true
        is KtDestructuringDeclaration -> entries.any { it.name == name }
        is KtNamedDeclaration -> this.name == name
        else -> false
    }

    private fun KtDeclaration.isKepkoOverload(file: KtFile): Boolean =
        this is KtNamedFunction && name == SCAFFOLD && file.packageFqName.asString() == COMPONENT &&
            valueParameters.map { it.name } in OVERLOADS

    companion object {
        const val RULE_NAME = "UnusedScaffoldPadding"

        private const val COMPONENT = "glass.yasan.kepko.component"
        private const val SCAFFOLD = "Scaffold"
        private const val CONTENT = "content"
        private val REQUIRED_PARAMETERS = setOf("title", "onBackClick", "topBar", CONTENT)

        // Parameter order mirrors the public overloads in component/Scaffold.kt.
        private val commonParameters = listOf(
            "bottomBar", "snackbarHost", "floatingActionButton", "floatingActionButtonPosition",
            "containerColor", "contentColor", "contentWindowInsets",
        )
        private val titleParameters = listOf("badge", "subtitle", "textAlign", "reverse", CONTENT)
        private val OVERLOADS = listOf(
            listOf("title", "modifier", "leadingContent", "trailingContent") + commonParameters + titleParameters,
            listOf("title", "onBackClick", "modifier", "backIcon", "trailingContent") +
                commonParameters + titleParameters,
            listOf("modifier", "topBar") + commonParameters + CONTENT,
        )
    }
}
