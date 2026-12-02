import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * Compares a Kensa bundle with the Surefire XML results of the same run. The XML is the source of truth,
 * so nothing about the expected classes or counts is read from the bundle.
 * Usage: java VerifyKensaBundle.java &lt;surefire-reports-dir&gt; &lt;kensa-output-dir&gt;
 */
public class VerifyKensaBundle {
    public static void main(String[] args) throws Exception {
        File junitResults = new File(args[0]);
        File bundle = new File(args[1]);

        File[] xmlFiles = junitResults.listFiles(f -> f.getName().startsWith("TEST-") && f.getName().endsWith(".xml"));
        if (xmlFiles == null || xmlFiles.length == 0) {
            fail("No JUnit XML results in " + junitResults + "; run the tests first");
        }

        Set<String> expectedClasses = new TreeSet<>();
        int tests = 0, failures = 0, errors = 0, skipped = 0;
        for (File xml : xmlFiles) {
            var root = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(xml).getDocumentElement();
            expectedClasses.add(root.getAttribute("name"));
            tests += Integer.parseInt(root.getAttribute("tests"));
            failures += Integer.parseInt(root.getAttribute("failures"));
            errors += Integer.parseInt(root.getAttribute("errors"));
            skipped += Integer.parseInt(root.getAttribute("skipped"));
        }

        ObjectMapper mapper = new ObjectMapper();
        List<String> problems = new ArrayList<>();

        List<String> missingResults = expectedClasses.stream().filter(c -> !new File(bundle, "results/" + c + ".json").isFile()).toList();
        if (!missingResults.isEmpty()) {
            problems.add("results/<class>.json missing for " + missingResults.size() + " of " + expectedClasses.size() + " classes:\n" + bullets(missingResults));
        }

        File indexFile = new File(bundle, "indices.json");
        if (indexFile.isFile()) {
            Set<String> indexed = new TreeSet<>();
            classesIn(mapper.readTree(indexFile), indexed);
            List<String> missingFromIndex = expectedClasses.stream().filter(c -> !indexed.contains(c)).toList();
            if (!missingFromIndex.isEmpty()) {
                problems.add("indices.json lacks " + missingFromIndex.size() + " of " + expectedClasses.size() + " classes:\n" + bullets(missingFromIndex));
            }
        } else {
            problems.add("indices.json does not exist");
        }

        File runFile = new File(bundle, "run.json");
        if (runFile.isFile()) {
            JsonNode run = mapper.readTree(runFile);
            JsonNode finished = run.get("finishedAt");
            if (finished == null || finished.isNull()) problems.add("run.json has no finishedAt");
            int failed = failures + errors;
            int passed = tests - failures - errors - skipped;
            check(problems, run, "classes", expectedClasses.size());
            check(problems, run, "passed", passed);
            check(problems, run, "failed", failed);
        } else {
            problems.add("run.json does not exist");
        }

        if (new File(bundle, "partials").exists()) problems.add("partials/ was not cleaned up, the merge did not run to completion");

        if (!problems.isEmpty()) {
            fail("Kensa bundle " + bundle + " is incomplete:\n" + String.join("\n", problems));
        }
        System.out.println("Kensa bundle " + bundle + " is complete: " + expectedClasses.size() + " classes, " + tests + " tests");
    }

    private static void check(List<String> problems, JsonNode run, String field, int want) {
        int got = run.has(field) ? run.get(field).asInt(-1) : -1;
        if (got != want) problems.add("run.json " + field + " is " + got + ", JUnit XML says " + want);
    }

    private static void classesIn(JsonNode node, Set<String> out) {
        JsonNode testClass = node.get("testClass");
        if (testClass != null && testClass.isTextual()) out.add(testClass.asText());
        node.forEach(child -> classesIn(child, out));
    }

    private static String bullets(List<String> items) {
        return items.stream().map(i -> "  - " + i).reduce((a, b) -> a + "\n" + b).orElse("");
    }

    private static void fail(String message) {
        System.err.println(message);
        System.exit(1);
    }
}
