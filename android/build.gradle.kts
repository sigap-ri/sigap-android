import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

buildscript {
    // AGP 9 membawa Kotlin bawaan (KGP 2.2.10). Dinaikkan ke 2.4.x karena Coil 3.6 dikompilasi dengan Kotlin 2.4.
    dependencies {
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:${libs.versions.kotlin.get()}")
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.roborazzi) apply false
}

/**
 * Aturan design system yang diperiksa mesin (CLAUDE.md, design/daftar-kesepakatan.md #14):
 * 1. Kata terlarang (config/banned-words.txt) di semua sumber, resource, fixture, skrip tools/, dan CI (repo SIGAPRI_BE punya
 *    pemeriksa sendiri: `npm run check:words`).
 * 2. Literal warna (`Color(0x…)`, `#RRGGBB`, `Color.White/Black/...`) hanya boleh di paket `theme/` modul designsystem.
 * 3. Modul :app tidak boleh punya ukuran literal (`12.dp`, `14.sp`, `TextStyle(`, `fontSize =`) — pakai token/SigapLayout.
 * 4. Struktur: setiap `class XViewModel` berada di file `XViewModel.kt` (satu ViewModel per file, mudah dicari).
 */
abstract class CheckDesignRulesTask : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sources: ConfigurableFileCollection

    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val bannedWords: RegularFileProperty

    /** Identifier pihak ketiga yang dikecualikan persis (config/banned-words-allow.txt). */
    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val allowedIdentifiers: RegularFileProperty

    @get:Input
    abstract val rootPath: Property<String>

    @get:OutputFile
    abstract val report: RegularFileProperty

    @TaskAction
    fun run() {
        val patterns = bannedWords.get().asFile.readLines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .map { Regex(it, RegexOption.IGNORE_CASE) }
        val allowed = allowedIdentifiers.get().asFile.readLines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
        val colorLiteral = Regex("""Color\(\s*0x|["']#[0-9A-Fa-f]{6,8}["']|Color\.(White|Black|Red|Green|Blue|Gray|Yellow|Cyan|Magenta|DarkGray|LightGray)\b""")
        val sizeLiteral = Regex("""\b(?!0\.dp\b)\d+(\.\d+)?\.(dp|sp)\b|\bTextStyle\(|\bfontSize\s*=""")
        val viewModelClass = Regex("""^class (\w+ViewModel)\b""")
        val root = File(rootPath.get())
        val violations = mutableListOf<String>()
        sources.asFileTree.files.sorted().forEach { file ->
            val rel = file.relativeTo(root).invariantSeparatorsPath
            val isKotlin = file.extension == "kt"
            val inThemePackage = rel.startsWith("designsystem/") && rel.contains("/designsystem/theme/")
            val inApp = rel.startsWith("app/src/main/") || rel.startsWith("app/src/mock/") || rel.startsWith("app/src/prod/")
            file.readLines().forEachIndexed { i, line ->
                val loc = "$rel:${i + 1}"
                val wordsLine = allowed.fold(line) { acc, id -> acc.replace(id, "") }
                patterns.firstOrNull { it.containsMatchIn(wordsLine) }?.let { violations += "$loc  kata terlarang (${it.pattern}): ${line.trim()}" }
                if (isKotlin && !inThemePackage && !rel.contains("/src/test/") && colorLiteral.containsMatchIn(line)) {
                    violations += "$loc  literal warna di luar theme/: ${line.trim()}"
                }
                if (isKotlin && inApp && sizeLiteral.containsMatchIn(line)) {
                    violations += "$loc  ukuran literal di :app (pakai SigapDimens/SigapLayout/SigapTypography): ${line.trim()}"
                }
                val viewModel = viewModelClass.find(line)?.groupValues?.get(1)
                if (isKotlin && viewModel != null && file.nameWithoutExtension != viewModel) {
                    violations += "$loc  $viewModel harus berada di file $viewModel.kt (satu ViewModel per file)"
                }
            }
        }
        val out = report.get().asFile
        out.parentFile.mkdirs()
        out.writeText(if (violations.isEmpty()) "OK\n" else violations.joinToString("\n", postfix = "\n"))
        if (violations.isNotEmpty()) {
            throw GradleException("checkDesignRules gagal (${violations.size}):\n" + violations.take(60).joinToString("\n"))
        }
    }
}

val checkDesignRules = tasks.register<CheckDesignRulesTask>("checkDesignRules") {
    group = "verification"
    description = "Kata terlarang, literal warna di luar tema, ukuran literal di :app, dan satu ViewModel per file."
    sources.from(
        fileTree("app/src") { include("**/*.kt", "**/*.xml", "**/*.json") },
        fileTree("core/src") { include("**/*.kt", "**/*.xml", "**/*.json") },
        fileTree("designsystem/src") { include("**/*.kt", "**/*.xml", "**/*.json") },
        // Skrip alat (generator token/fixture/font) dan konfigurasi CI — hanya aturan kata terlarang yang berlaku.
        fileTree("../tools") { include("**/*.mjs", "**/*.py"); exclude("**/node_modules/**") },
        fileTree("../.github") { include("**/*.yml") },
    )
    bannedWords.set(layout.projectDirectory.file("../config/banned-words.txt"))
    allowedIdentifiers.set(layout.projectDirectory.file("../config/banned-words-allow.txt"))
    rootPath.set(layout.projectDirectory.asFile.absolutePath)
    report.set(layout.buildDirectory.file("reports/checkDesignRules.txt"))
}

subprojects {
    tasks.matching { it.name == "preBuild" || it.name == "check" }.configureEach {
        dependsOn(":checkDesignRules")
    }
    // Peringatan kompilator Kotlin (variabel tak terpakai, API usang, cast tak aman) menggagalkan build, supaya kode
    // mati dan utang teknis kecil tidak menumpuk diam-diam.
    tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask<*>>().configureEach {
        compilerOptions.allWarningsAsErrors.set(true)
    }
}
