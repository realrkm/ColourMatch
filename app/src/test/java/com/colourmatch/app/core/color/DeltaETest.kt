package com.colourmatch.app.core.color

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class DeltaETest {

    @Test
    fun `identical Lab colors produce zero deltaE`() {
        val lab = LabColor(50.0, 24.5, -35.2)
        assertThat(DeltaE.ciede2000(lab, lab)).isWithin(1e-9).of(0.0)
    }

    @Test
    fun `ciede2000 is symmetric`() {
        val lab1 = LabColor(60.0, 15.0, -20.0)
        val lab2 = LabColor(65.0, 18.0, -14.0)
        val d12 = DeltaE.ciede2000(lab1, lab2)
        val d21 = DeltaE.ciede2000(lab2, lab1)
        assertThat(d12).isWithin(1e-9).of(d21)
    }

    @Test
    fun `ciede2000 matches Sharma Wu Dalal 2005 reference pairs`() {
        // Pair 1
        assertThat(
            DeltaE.ciede2000(
                LabColor(50.0, 2.6772, -79.7751),
                LabColor(50.0, 0.0, -82.7485)
            )
        ).isWithin(0.0005).of(2.0425)

        // Pair 2
        assertThat(
            DeltaE.ciede2000(
                LabColor(50.0, 3.1571, -77.2803),
                LabColor(50.0, 0.0, -82.7485)
            )
        ).isWithin(0.0005).of(2.8615)

        // Pair 7
        assertThat(
            DeltaE.ciede2000(
                LabColor(50.0, -1.3802, -84.2814),
                LabColor(50.0, 0.0, -82.7485)
            )
        ).isWithin(0.0005).of(1.0000)

        // Pair with achromatic reference (L1=50, a1=0, b1=0) vs (L2=73, a2=25, b2=-18)
        assertThat(
            DeltaE.ciede2000(
                LabColor(50.0, 0.0, 0.0),
                LabColor(73.0, 25.0, -18.0)
            )
        ).isWithin(0.0005).of(28.8243)
    }

    @Test
    fun `matchQualityLabel maps thresholds correctly`() {
        assertThat(DeltaE.matchQualityLabel(0.0)).isEqualTo("Exact Match")
        assertThat(DeltaE.matchQualityLabel(0.99)).isEqualTo("Exact Match")
        assertThat(DeltaE.matchQualityLabel(1.0)).isEqualTo("Very Close")
        assertThat(DeltaE.matchQualityLabel(1.99)).isEqualTo("Very Close")
        assertThat(DeltaE.matchQualityLabel(2.0)).isEqualTo("Close Match")
        assertThat(DeltaE.matchQualityLabel(4.99)).isEqualTo("Close Match")
        assertThat(DeltaE.matchQualityLabel(5.0)).isEqualTo("Approximate")
        assertThat(DeltaE.matchQualityLabel(12.5)).isEqualTo("Approximate")
    }
}
