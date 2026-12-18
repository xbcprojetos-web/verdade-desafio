package com.example

import com.example.ui.gameengine.EnterpriseContentGenerator
import org.junit.Assert.*
import org.junit.Test

class EnterpriseContentGeneratorTest {

    @Test
    fun testProceduralLibraryValidation() {
        val testLibrary = EnterpriseContentGenerator.generateProceduralTestLibrary(200)
        assertEquals(200, testLibrary.size)

        val uniqueIds = mutableSetOf<String>()
        testLibrary.forEach { item ->
            // Perform Validator checks
            val validation = EnterpriseContentGenerator.Validador.validate(item, uniqueIds)
            assertTrue("Procedural item ${item.id} should be valid. Errors: ${validation.errors}", validation.isValid)
            uniqueIds.add(item.id)
        }
    }

    @Test
    fun testBalancerCalculations() {
        val testLibrary = EnterpriseContentGenerator.generateProceduralTestLibrary(100)
        
        // Execute Balancer
        val metrics = EnterpriseContentGenerator.Balanceador.calculateMetrics(testLibrary)
        
        assertNotNull(metrics)
        assertTrue("Balance score should be calculated", metrics.balanceScore in 0.0f..100.0f)
        assertTrue("Category distribution should be populated", metrics.categoryDistribution.isNotEmpty())
        assertTrue("Atmosphere distribution should be populated", metrics.atmosphereDistribution.isNotEmpty())
        assertEquals("Should contain 0 validation errors on procedural library", 0, metrics.validationErrorsCount)
    }

    @Test
    fun testAuditorCoverageAndDiagnostics() {
        val testLibrary = EnterpriseContentGenerator.generateProceduralTestLibrary(150)
        
        // Execute Auditor
        val report = EnterpriseContentGenerator.Auditor.audit(testLibrary)
        
        assertNotNull(report)
        assertEquals(150, report.totalContents)
        assertTrue("Duplicate IDs should be empty in procedural generation", report.duplicateIds.isEmpty())
        assertTrue("Orphaned contents should be empty", report.orphanedContents.isEmpty())
        assertTrue("Inaccessible contents should be empty", report.inaccessibleContents.isEmpty())
    }

    @Test
    fun testSimulationRounds() {
        val testLibrary = EnterpriseContentGenerator.generateProceduralTestLibrary(100)
        
        // Run Simulator with 1,000 rounds
        val summary1k = EnterpriseContentGenerator.Simulador.runSimulation(1000, testLibrary)
        assertNotNull(summary1k)
        assertEquals(1000, summary1k.totalRoundsSimulated)
        assertEquals("Should run 1,000 rounds with 0 errors", 0, summary1k.errorsEncountered)
        assertTrue("Average intensity should be valid", summary1k.averageIntensitySelected in 1.0f..5.0f)
        assertTrue("Transition smoothness score should be high", summary1k.transitionSmoothnessScore > 50.0f)

        // Run Simulator with 10,000 rounds (Stress and Convergence check)
        val summary10k = EnterpriseContentGenerator.Simulador.runSimulation(10000, testLibrary)
        assertNotNull(summary10k)
        assertEquals(10000, summary10k.totalRoundsSimulated)
        assertEquals("Should run 10,000 rounds with 0 errors", 0, summary10k.errorsEncountered)
    }
}
