package ru.linew.spotify.organiser.quality

import io.gitlab.arturbosch.detekt.api.CodeSmell
import io.gitlab.arturbosch.detekt.api.Config
import io.gitlab.arturbosch.detekt.api.Debt
import io.gitlab.arturbosch.detekt.api.Entity
import io.gitlab.arturbosch.detekt.api.Issue
import io.gitlab.arturbosch.detekt.api.Rule
import io.gitlab.arturbosch.detekt.api.RuleSet
import io.gitlab.arturbosch.detekt.api.RuleSetProvider
import io.gitlab.arturbosch.detekt.api.Severity
import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtClass
import org.jetbrains.kotlin.psi.KtNamedFunction
import org.jetbrains.kotlin.psi.KtProperty
import org.jetbrains.kotlin.psi.KtUserType
import org.jetbrains.kotlin.psi.psiUtil.getParentOfType

class ArchitectureRules : RuleSetProvider {
    override val ruleSetId = "architecture"

    override fun instance(config: Config) = RuleSet(ruleSetId, listOf(ScreenContract(config), SafeCatching(config)))
}

private class ScreenContract(config: Config) : Rule(config) {
    override val issue = Issue("ScreenContract", Severity.Maintainability, CONTRACT, Debt.TEN_MINS)

    override fun visitClass(klass: KtClass) {
        super.visitClass(klass)
        if (klass.superTypeListEntries.none { it.typeReference?.text?.substringAfterLast('.') == VIEW_MODEL }) return

        val properties = klass.declarations.filterIsInstance<KtProperty>()
            .filterNot { it.hasModifier(KtTokens.PRIVATE_KEYWORD) }
        val exposedConstructor = klass.primaryConstructorParameters.any {
            it.hasValOrVar() && !it.hasModifier(KtTokens.PRIVATE_KEYWORD)
        }
        val state = properties.singleOrNull()
        val handlesEvents = klass.declarations.filterIsInstance<KtNamedFunction>().any {
            it.name == ON_EVENT && !it.hasModifier(KtTokens.PRIVATE_KEYWORD)
        }
        val readOnly = state?.name == STATE && !state.isVar && state.initializer?.text !in MUTABLE
        if (exposedConstructor || !readOnly || !handlesEvents) {
            report(CodeSmell(issue, Entity.from(klass), CONTRACT))
        }
    }

    override fun visitUserType(type: KtUserType) {
        super.visitUserType(type)
        val name = type.referencedName ?: return
        val screen = type.getParentOfType<KtNamedFunction>(true)?.name?.endsWith(SCREEN) == true
        if (screen && (name in STORE_MODELS || name.endsWith(STORE))) {
            report(CodeSmell(issue, Entity.from(type), USE_UI_STATE))
        }
    }

    private companion object {
        const val VIEW_MODEL = "ViewModel"
        const val ON_EVENT = "onEvent"
        const val STATE = "state"
        val MUTABLE = setOf("_state", "store.state")
        const val SCREEN = "Screen"
        const val STORE = "Store"
        const val CONTRACT = "Expose only a read-only state property and handle screen events through onEvent"
        const val USE_UI_STATE = "Map store models to screen state in the ViewModel"
        val STORE_MODELS = setOf(
            "ReviewState", "CardDeck", "ReviewPlaylists", "LibraryLoad", "ReviewGestures", "SyncState",
            "ReviewSettings", "ReviewIntent", "AuthState", "PlaylistCatalog", "PlaylistLoad",
        )
    }
}

private class SafeCatching(config: Config) : Rule(config) {
    override val issue = Issue("SafeCatching", Severity.Defect, MESSAGE, Debt.FIVE_MINS)

    override fun visitCallExpression(expression: KtCallExpression) {
        super.visitCallExpression(expression)
        if (expression.calleeExpression?.text != RAW) return

        val helper = expression.getParentOfType<KtNamedFunction>(true)?.name
        if (expression.containingKtFile.packageFqName.asString() != HELPERS || helper !in ALLOWED) {
            report(CodeSmell(issue, Entity.from(expression), MESSAGE))
        }
    }

    private companion object {
        const val RAW = "runCatching"
        const val HELPERS = "ru.linew.spotify.organiser.common"
        const val MESSAGE = "Use tryCatching or runCatchingCancellable in coroutines"
        val ALLOWED = setOf("tryCatching", "runCatchingCancellable")
    }
}
