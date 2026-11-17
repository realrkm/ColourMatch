package com.colourmatch.app.core.color

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Perceptual color difference using the full CIEDE2000 formula
 * (Sharma, Wu, Dalal, 2005).
 */
object DeltaE {

    private const val POW_25_7 = 6103515625.0 // 25^7

    fun ciede2000(lab1: LabColor, lab2: LabColor): Double {
        val kL = 1.0
        val kC = 1.0
        val kH = 1.0

        val c1 = hypot(lab1.a, lab1.b)
        val c2 = hypot(lab2.a, lab2.b)
        val cBar = (c1 + c2) / 2.0
        val cBar7 = cBar.pow(7)

        val g = 0.5 * (1.0 - sqrt(cBar7 / (cBar7 + POW_25_7)))
        val a1Prime = (1.0 + g) * lab1.a
        val a2Prime = (1.0 + g) * lab2.a

        val c1Prime = hypot(a1Prime, lab1.b)
        val c2Prime = hypot(a2Prime, lab2.b)

        val h1Prime = hueAngleDeg(lab1.b, a1Prime, c1Prime)
        val h2Prime = hueAngleDeg(lab2.b, a2Prime, c2Prime)

        val dLPrime = lab2.l - lab1.l
        val dCPrime = c2Prime - c1Prime

        val cProd = c1Prime * c2Prime
        val dhPrime = when {
            cProd == 0.0 -> 0.0
            abs(h2Prime - h1Prime) <= 180.0 -> h2Prime - h1Prime
            h2Prime - h1Prime > 180.0 -> (h2Prime - h1Prime) - 360.0
            else -> (h2Prime - h1Prime) + 360.0
        }
        val dHPrime = 2.0 * sqrt(cProd) * sin(Math.toRadians(dhPrime / 2.0))

        val lBarPrime = (lab1.l + lab2.l) / 2.0
        val cBarPrime = (c1Prime + c2Prime) / 2.0

        val hBarPrime = when {
            cProd == 0.0 -> h1Prime + h2Prime
            abs(h1Prime - h2Prime) <= 180.0 -> (h1Prime + h2Prime) / 2.0
            h1Prime + h2Prime < 360.0 -> (h1Prime + h2Prime + 360.0) / 2.0
            else -> (h1Prime + h2Prime - 360.0) / 2.0
        }

        val t = 1.0 -
            0.17 * cos(Math.toRadians(hBarPrime - 30.0)) +
            0.24 * cos(Math.toRadians(2.0 * hBarPrime)) +
            0.32 * cos(Math.toRadians(3.0 * hBarPrime + 6.0)) -
            0.20 * cos(Math.toRadians(4.0 * hBarPrime - 63.0))

        val dTheta = 30.0 * exp(-((hBarPrime - 275.0) / 25.0).pow(2))
        val cBarPrime7 = cBarPrime.pow(7)
        val rC = 2.0 * sqrt(cBarPrime7 / (cBarPrime7 + POW_25_7))

        val lMinus50Sq = (lBarPrime - 50.0).pow(2)
        val sL = 1.0 + (0.015 * lMinus50Sq) / sqrt(20.0 + lMinus50Sq)
        val sC = 1.0 + 0.045 * cBarPrime
        val sH = 1.0 + 0.015 * cBarPrime * t
        val rT = -sin(Math.toRadians(2.0 * dTheta)) * rC

        val termL = dLPrime / (kL * sL)
        val termC = dCPrime / (kC * sC)
        val termH = dHPrime / (kH * sH)

        return sqrt(termL * termL + termC * termC + termH * termH + rT * termC * termH)
    }

    private fun hueAngleDeg(b: Double, aPrime: Double, cPrime: Double): Double {
        if (cPrime == 0.0) return 0.0
        val angle = Math.toDegrees(kotlin.math.atan2(b, aPrime))
        return if (angle < 0.0) angle + 360.0 else angle
    }

    fun matchQualityLabel(deltaE: Double): String = when {
        deltaE < 1.0 -> "Exact Match"
        deltaE < 2.0 -> "Very Close"
        deltaE < 5.0 -> "Close Match"
        else -> "Approximate"
    }
}
