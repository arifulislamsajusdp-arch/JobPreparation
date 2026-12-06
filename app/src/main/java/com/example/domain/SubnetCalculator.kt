package com.example.domain

import com.example.ui.theme.AppLanguage

data class SubnetResult(
    val isValid: Boolean,
    val errorMessageBn: String? = null,
    val errorMessageEn: String? = null,
    val ipAddress: String = "",
    val prefix: Int = 24,
    val networkAddress: String = "",
    val broadcastAddress: String = "",
    val firstUsableHost: String = "",
    val lastUsableHost: String = "",
    val subnetMask: String = "",
    val wildcardMask: String = "",
    val totalAddresses: Long = 0L,
    val usableHosts: Long = 0L,
    val ipClass: String = "",
    val scopeLabelBn: String = "",
    val binaryIp: String = "",
    val binaryMask: String = ""
) {
    fun errorMessage(lang: AppLanguage): String? =
        if (lang == AppLanguage.EN) errorMessageEn ?: errorMessageBn else errorMessageBn
}

data class DelayResult(
    val transmissionMs: Double,
    val propagationMs: Double,
    val totalMs: Double,
    val bdpBytes: Double
)

object SubnetCalculator {

    fun calculate(ipInput: String, prefixInput: Int): SubnetResult {
        val trimmed = ipInput.trim()
        if (prefixInput !in 0..32) {
            return SubnetResult(
                isValid = false,
                errorMessageBn = "CIDR প্রিফিক্স অবশ্যই ০ থেকে ৩২-এর মধ্যে হতে হবে।",
                errorMessageEn = "CIDR prefix must be between 0 and 32."
            )
        }
        val parts = trimmed.split(".")
        if (parts.size != 4) {
            return SubnetResult(
                isValid = false,
                errorMessageBn = "সঠিক IPv4 ফরম্যাট লিখুন (যেমন: 192.168.10.25)।",
                errorMessageEn = "Enter a valid IPv4 address (e.g., 192.168.10.25)."
            )
        }
        val octets = parts.mapNotNull { it.toIntOrNull() }
        if (octets.size != 4 || octets.any { it !in 0..255 }) {
            return SubnetResult(
                isValid = false,
                errorMessageBn = "প্রতিটি অকটেট অবশ্যই ০ থেকে ২৫৫-এর মধ্যে সংখ্যা হতে হবে।",
                errorMessageEn = "Each octet must be a number between 0 and 255."
            )
        }

        val ipLong: Long = ((octets[0].toLong() shl 24) or
            (octets[1].toLong() shl 16) or
            (octets[2].toLong() shl 8) or
            octets[3].toLong()) and 0xFFFFFFFFL

        val maskLong: Long = if (prefixInput == 0) {
            0L
        } else {
            (0xFFFFFFFFL shl (32 - prefixInput)) and 0xFFFFFFFFL
        }
        val wildcardLong: Long = maskLong xor 0xFFFFFFFFL
        val networkLong: Long = ipLong and maskLong
        val broadcastLong: Long = networkLong or wildcardLong

        val totalAddresses: Long = 1L shl (32 - prefixInput)
        val usableHosts: Long = when (prefixInput) {
            32 -> 1L
            31 -> 2L
            else -> (totalAddresses - 2L).coerceAtLeast(0L)
        }

        val firstUsableLong = when (prefixInput) {
            32, 31 -> networkLong
            else -> networkLong + 1L
        }
        val lastUsableLong = when (prefixInput) {
            32, 31 -> broadcastLong
            else -> broadcastLong - 1L
        }

        val firstOctet = octets[0]
        val secondOctet = octets[1]
        val ipClass = when {
            firstOctet in 1..126 -> "Class A"
            firstOctet == 127 -> "Loopback (Class A)"
            firstOctet in 128..191 -> "Class B"
            firstOctet in 192..223 -> "Class C"
            firstOctet in 224..239 -> "Class D (Multicast)"
            else -> "Class E (Experimental)"
        }

        val scopeLabelBn = when {
            firstOctet == 10 -> "Private IP (RFC 1918)"
            firstOctet == 172 && secondOctet in 16..31 -> "Private IP (RFC 1918)"
            firstOctet == 192 && secondOctet == 168 -> "Private IP (RFC 1918)"
            firstOctet == 127 -> "Loopback Address"
            firstOctet == 169 && secondOctet == 254 -> "APIPA / Link-Local"
            firstOctet in 224..239 -> "Multicast"
            else -> "Public / Routable IP"
        }

        return SubnetResult(
            isValid = true,
            ipAddress = trimmed,
            prefix = prefixInput,
            networkAddress = longToIp(networkLong),
            broadcastAddress = longToIp(broadcastLong),
            firstUsableHost = longToIp(firstUsableLong),
            lastUsableHost = longToIp(lastUsableLong),
            subnetMask = longToIp(maskLong),
            wildcardMask = longToIp(wildcardLong),
            totalAddresses = totalAddresses,
            usableHosts = usableHosts,
            ipClass = ipClass,
            scopeLabelBn = scopeLabelBn,
            binaryIp = longToBinaryDotted(ipLong),
            binaryMask = longToBinaryDotted(maskLong)
        )
    }

    fun calculateDelay(
        packetBytes: Double,
        bandwidthMbps: Double,
        distanceKm: Double,
        propagationSpeedMps: Double = 2.0e8
    ): DelayResult {
        val safeBwBps = (bandwidthMbps.coerceAtLeast(0.001)) * 1_000_000.0
        val bits = packetBytes.coerceAtLeast(1.0) * 8.0
        val transMs = (bits / safeBwBps) * 1000.0
        val distMeters = distanceKm.coerceAtLeast(0.0) * 1000.0
        val propMs = (distMeters / propagationSpeedMps.coerceAtLeast(1.0)) * 1000.0
        val totalMs = transMs + propMs
        val rttSec = (propMs * 2.0) / 1000.0
        val bdpBytes = (safeBwBps * rttSec) / 8.0
        return DelayResult(
            transmissionMs = transMs,
            propagationMs = propMs,
            totalMs = totalMs,
            bdpBytes = bdpBytes
        )
    }

    private fun longToIp(value: Long): String {
        val b1 = (value shr 24) and 0xFF
        val b2 = (value shr 16) and 0xFF
        val b3 = (value shr 8) and 0xFF
        val b4 = value and 0xFF
        return "$b1.$b2.$b3.$b4"
    }

    private fun longToBinaryDotted(value: Long): String {
        val b1 = ((value shr 24) and 0xFF).toString(2).padStart(8, '0')
        val b2 = ((value shr 16) and 0xFF).toString(2).padStart(8, '0')
        val b3 = ((value shr 8) and 0xFF).toString(2).padStart(8, '0')
        val b4 = (value and 0xFF).toString(2).padStart(8, '0')
        return "$b1.$b2.$b3.$b4"
    }
}
