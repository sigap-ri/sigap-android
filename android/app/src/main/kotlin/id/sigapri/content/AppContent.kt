package id.sigapri.content

import android.content.Context
import id.sigapri.core.model.Category
import id.sigapri.core.model.IncidentStatus
import id.sigapri.core.model.SigapJson
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer

/*
 * Isi statis layar onboarding & dokumen dari berkas JSON di `assets/content/` (tools/fixtures/normalize.mjs ← data-3.js &
 * data-6.js, dengan penggantian copy yang tercatat di CLAUDE.md). Bukan data server.
 */

@Serializable data class OnboardingPage(val title: String, val body: String)
@Serializable data class DocItem(val icon: String, val title: String, val body: String)
@Serializable data class HelpStatus(val key: IncidentStatus, val title: String, val body: String)
@Serializable data class HelpSource(val kind: String, val title: String, val body: String)
@Serializable data class FaqEntry(val q: String, val a: String)

@Serializable
data class HelpContent(
    val intro: String,
    val flow: List<DocItem>,
    val statuses: List<HelpStatus>,
    val sources: List<HelpSource>,
    val faq: List<FaqEntry>,
)

@Serializable data class RuleItem(val title: String, val body: String)

@Serializable
data class RulesContent(val intro: String, val dos: List<DocItem>, val donts: List<RuleItem>, val enforcement: List<DocItem>)

@Serializable data class CollectedItem(val title: String, val why: String, val shown: String)
@Serializable data class RetentionItem(val label: String, val value: String)
@Serializable data class RightItem(val icon: String, val label: String)

@Serializable
data class PrivacyContent(
    val updated: String,
    val summary: List<DocItem>,
    val collected: List<CollectedItem>,
    val retention: List<RetentionItem>,
    val rights: List<RightItem>,
    val note: String,
)

@Serializable data class AgencyFormContent(val agencies: List<String>, val scopes: List<Category>)

/** Pemuat isi; [read] = isi berkas per nama (assets di aplikasi, berkas repo di uji). */
class AppContent(private val read: (String) -> String) {
    private fun <T> load(name: String, serializer: KSerializer<T>): T = SigapJson.decodeFromString(serializer, read(name))

    val onboarding: List<OnboardingPage> by lazy { load("onboarding.json", ListSerializer(OnboardingPage.serializer())) }
    val help: HelpContent by lazy { load("help.json", HelpContent.serializer()) }
    val rules: RulesContent by lazy { load("rules.json", RulesContent.serializer()) }
    val privacy: PrivacyContent by lazy { load("privacy.json", PrivacyContent.serializer()) }
    val agencyForm: AgencyFormContent by lazy { load("agency_form.json", AgencyFormContent.serializer()) }

    companion object {
        fun fromAssets(context: Context) = AppContent { name -> context.assets.open("content/$name").bufferedReader().use { it.readText() } }
    }
}
