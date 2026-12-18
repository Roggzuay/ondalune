package io.github.roggzuay.ondalune

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The profile is matched by name alone: a package that moved away leaves it covering nothing, silently. */
class BaselineProfileTest {
    private val rules = File("src/main/baseline-prof.txt").readLines().filter { it.isNotBlank() && !it.startsWith("#") }

    @Test fun everyRuleNamesAPackageTheAppHas() {
        assertTrue(rules.isNotEmpty())
        for (rule in rules) {
            val path = rule.substringAfter("L").substringBefore("/**")
            assertTrue("$rule matches no code", File("src/main/java/$path").isDirectory)
        }
    }

    @Test fun itCoversTheWholeAppPackage() {
        val home = MainActivity::class.java.`package`!!.name.replace('.', '/')
        assertEquals(listOf("HSPL$home/**->**(**)**", "L$home/**;"), rules)
    }
}
