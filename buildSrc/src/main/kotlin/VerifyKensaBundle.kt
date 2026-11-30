import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.TaskAction
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Compares a Kensa bundle with the JUnit XML results of the same Test task. The XML is the source of truth,
 * so nothing about the expected classes or counts is read from the bundle.
 */
abstract class VerifyKensaBundle : DefaultTask() {
    @get:Internal
    abstract val junitResults: DirectoryProperty

    @get:Internal
    abstract val bundle: DirectoryProperty

    @TaskAction
    fun verify() {
        val xmlFiles = junitResults.get().asFile.listFiles { f -> f.name.startsWith("TEST-") && f.extension == "xml" }.orEmpty()
        if (xmlFiles.isEmpty()) throw GradleException("No JUnit XML results in ${junitResults.get().asFile}; run the test task first")

        val expected = xmlFiles.map { suiteOf(it) }
        val expectedClasses = expected.map { it.name }.toSortedSet()
        val bundleDir = bundle.get().asFile
        val problems = mutableListOf<String>()

        val missingResults = expectedClasses.filterNot { bundleDir.resolve("results/$it.json").isFile }
        if (missingResults.isNotEmpty()) problems += "results/<class>.json missing for ${missingResults.size} of ${expectedClasses.size} classes:\n" + missingResults.bullets()

        val indexFile = bundleDir.resolve("indices.json")
        if (indexFile.isFile) {
            val indexed = classesIn(mapper.readTree(indexFile))
            val missingFromIndex = expectedClasses.filterNot { it in indexed }
            if (missingFromIndex.isNotEmpty()) problems += "indices.json lacks ${missingFromIndex.size} of ${expectedClasses.size} classes:\n" + missingFromIndex.bullets()
        } else {
            problems += "indices.json does not exist"
        }

        val runFile = bundleDir.resolve("run.json")
        if (runFile.isFile) {
            val run = mapper.readTree(runFile)
            if (run["finishedAt"]?.isNull != false) problems += "run.json has no finishedAt"
            val failed = expected.sumOf { it.failures + it.errors }
            val passed = expected.sumOf { it.tests - it.failures - it.errors - it.skipped }
            listOf("classes" to expectedClasses.size, "passed" to passed, "failed" to failed).forEach { (field, want) ->
                val got = run[field]?.asInt(-1)
                if (got != want) problems += "run.json $field is $got, JUnit XML says $want"
            }
        } else {
            problems += "run.json does not exist"
        }

        if (problems.isNotEmpty()) {
            throw GradleException("Kensa bundle $bundleDir is incomplete:\n" + problems.joinToString("\n"))
        }
    }

    private fun classesIn(node: JsonNode): Set<String> = buildSet {
        node["testClass"]?.takeIf { it.isTextual }?.let { add(it.asText()) }
        node.forEach { addAll(classesIn(it)) }
    }

    private fun List<String>.bullets() = joinToString("\n") { "  - $it" }

    private fun suiteOf(file: java.io.File): Suite {
        val root = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement
        fun count(attribute: String) = root.getAttribute(attribute).toInt()
        return Suite(root.getAttribute("name"), count("tests"), count("failures"), count("errors"), count("skipped"))
    }

    private data class Suite(val name: String, val tests: Int, val failures: Int, val errors: Int, val skipped: Int)

    private companion object {
        val mapper = ObjectMapper()
    }
}
