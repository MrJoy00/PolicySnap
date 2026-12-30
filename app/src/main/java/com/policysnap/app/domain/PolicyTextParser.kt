package com.policysnap.app.domain

import com.policysnap.app.data.local.PaymentStatus

enum class FieldConfidence {
    HIGH,
    MEDIUM,
    LOW
}

data class ParsedField<T>(
    val value: T,
    val confidence: FieldConfidence
)

data class ParsedPolicyResult(
    val customerName: ParsedField<String>,
    val policyNumber: ParsedField<String>,
    val premiumAmount: ParsedField<Double?>,
    val dueDate: ParsedField<String>,
    val insurerOrPlan: ParsedField<String>,
    val phoneNumber: ParsedField<String>,
    val inferredStatus: PaymentStatus,
    val rawLines: List<String>,
    val rawText: String
)

/**
 * Pure-Kotlin heuristic parser tuned for Indian insurance policy schedules,
 * renewal notices, premium receipts, and UPI payment screenshots.
 */
object PolicyTextParser {

    private val knownInsurers = listOf(
        "Life Insurance Corporation of India" to "LIC of India",
        "Life Insurance Corporation" to "LIC of India",
        "LIC of India" to "LIC of India",
        "LIC" to "LIC of India",
        "HDFC Life" to "HDFC Life",
        "HDFC ERGO" to "HDFC ERGO",
        "ICICI Prudential" to "ICICI Prudential",
        "ICICI Lombard" to "ICICI Lombard",
        "SBI Life" to "SBI Life",
        "SBI General" to "SBI General",
        "Star Health" to "Star Health",
        "Axis Max Life" to "Axis Max Life",
        "Max Life" to "Max Life",
        "Max Bupa" to "Niva Bupa",
        "Niva Bupa" to "Niva Bupa",
        "Bajaj Allianz" to "Bajaj Allianz",
        "Tata AIA" to "Tata AIA",
        "Tata AIG" to "Tata AIG",
        "Kotak Life" to "Kotak Life",
        "Kotak Mahindra Life" to "Kotak Life",
        "Care Health" to "Care Health",
        "Religare" to "Care Health",
        "New India Assurance" to "New India Assurance",
        "National Insurance" to "National Insurance",
        "Oriental Insurance" to "Oriental Insurance",
        "United India Insurance" to "United India Insurance",
        "Birla Sun Life" to "Aditya Birla Sun Life",
        "Aditya Birla" to "Aditya Birla",
        "PNB MetLife" to "PNB MetLife",
        "Canara HSBC" to "Canara HSBC",
        "Acko" to "Acko",
        "Go Digit" to "Digit Insurance",
        "Digit Insurance" to "Digit Insurance",
        "ManipalCigna" to "ManipalCigna"
    )

    private val nameLabelPatterns = listOf(
        Regex("""(?:customer\s*name|policy\s*holder(?:'s)?\s*name|policyholder|life\s*assured(?:\s*name)?|name\s*of\s*(?:the\s*)?(?:life\s*)?assured|insured\s*name|name\s*of\s*insured|proposer(?:'s)?\s*name|name\s*of\s*proposer|client\s*name|beneficiary\s*name)\s*[:\-]?\s*(.*)""", RegexOption.IGNORE_CASE),
        Regex("""received\s+with\s+thanks\s+from\s*(?:mr\.?|mrs\.?|ms\.?|shri|smt\.?|dr\.?)?\s*(.*)""", RegexOption.IGNORE_CASE),
        Regex("""^name\s*[:\-]\s*(.*)""", RegexOption.IGNORE_CASE)
    )

    private val policyLabelPatterns = listOf(
        Regex("""(?:policy\s*(?:no\.?|number|num|#)|pol\.?\s*(?:no\.?|number)|certificate\s*(?:no\.?|number)|cert\.?\s*no\.?|policy\s*id|contract\s*(?:no\.?|number))\s*[:\-]?\s*(.*)""", RegexOption.IGNORE_CASE)
    )

    // Higher priority entries appear first.
    private val premiumLabelPatterns = listOf(
        Regex("""(?:total\s*premium(?:\s*payable|\s*paid|\s*amount)?|install?ment\s*premium|net\s*premium\s*payable|gross\s*premium|renewal\s*premium|annual\s*premium|modal\s*premium|premium\s*amount|premium\s*paid|premium\s*due|amount\s*paid|total\s*amount(?:\s*paid|\s*payable)?|amount\s*received)\s*[:\-]?\s*(.*)""", RegexOption.IGNORE_CASE),
        Regex("""\bpremium\b\s*[:\-]\s*(.*)""", RegexOption.IGNORE_CASE)
    )

    private val dateLabelPattern = Regex(
        """(?:due\s*date|next\s*due(?:\s*date)?|premium\s*due\s*date|receipt\s*date|payment\s*date|valid\s*(?:till|upto|to)|date\s*of\s*payment|paid\s*on|expiry\s*date)\s*[:\-]?\s*(.*)""",
        RegexOption.IGNORE_CASE
    )

    private val planLabelPattern = Regex(
        """(?:plan\s*name|product\s*name|scheme\s*name|policy\s*type|plan(?:\s*&\s*term)?)\s*[:\-]\s*(.*)""",
        RegexOption.IGNORE_CASE
    )

    private val dateValuePattern = Regex(
        """\b(\d{1,2}[\/\-\.]\d{1,2}[\/\-\.]\d{2,4}|\d{1,2}\s+(?:Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Sept|Oct|Nov|Dec)[a-z]*[\s,']+\d{2,4})\b""",
        RegexOption.IGNORE_CASE
    )

    private val phonePattern = Regex("""(?:\+?91[\s\-]?)?\b([6-9]\d{4}[\s\-]?\d{5})\b""")

    private val currencyAmountPattern = Regex(
        """(?:₹|rs\.?|inr)\s*([\d,]+(?:\.\d{1,2})?)""",
        RegexOption.IGNORE_CASE
    )

    private val standaloneAmountPattern = Regex("""\b(\d{1,3}(?:,\d{2,3})+(?:\.\d{1,2})?|\d{3,8}(?:\.\d{1,2})?)\b""")

    fun parse(rawText: String): ParsedPolicyResult {
        val lines = rawText
            .lines()
            .map { it.replace(Regex("""\s+"""), " ").trim() }
            .filter { it.isNotBlank() }

        val customerName = extractCustomerName(lines)
        val policyNumber = extractPolicyNumber(lines)
        val premiumAmount = extractPremiumAmount(lines)
        val dueDate = extractDueDate(lines)
        val insurerOrPlan = extractInsurerOrPlan(lines, rawText)
        val phoneNumber = extractPhoneNumber(rawText)
        val status = inferPaymentStatus(rawText)

        return ParsedPolicyResult(
            customerName = customerName,
            policyNumber = policyNumber,
            premiumAmount = premiumAmount,
            dueDate = dueDate,
            insurerOrPlan = insurerOrPlan,
            phoneNumber = phoneNumber,
            inferredStatus = status,
            rawLines = lines,
            rawText = rawText
        )
    }

    private fun extractCustomerName(lines: List<String>): ParsedField<String> {
        for (i in lines.indices) {
            val line = lines[i]
            for (pattern in nameLabelPatterns) {
                val match = pattern.find(line) ?: continue
                val inlineCandidate = cleanName(match.groupValues[1])
                if (isPlausibleName(inlineCandidate)) {
                    return ParsedField(inlineCandidate, FieldConfidence.HIGH)
                }
                // Check next line if label stood alone
                val nextLine = lines.getOrNull(i + 1)
                if (nextLine != null) {
                    val nextCandidate = cleanName(nextLine)
                    if (isPlausibleName(nextCandidate) && !looksLikeLabel(nextLine)) {
                        return ParsedField(nextCandidate, FieldConfidence.HIGH)
                    }
                }
            }
        }

        // Fallback: line starting with honorific (Mr., Mrs., Shri, etc.)
        val honorificRegex = Regex("""^(?:mr\.?|mrs\.?|ms\.?|shri|smt\.?|dr\.?)\s+([A-Za-z][A-Za-z\s\.]{2,45})$""", RegexOption.IGNORE_CASE)
        for (line in lines) {
            val match = honorificRegex.find(line) ?: continue
            val candidate = cleanName(match.groupValues[1])
            if (isPlausibleName(candidate)) {
                return ParsedField(candidate, FieldConfidence.MEDIUM)
            }
        }

        return ParsedField("", FieldConfidence.LOW)
    }

    private fun cleanName(raw: String): String {
        return raw
            .replace(Regex("""^(?:mr\.?|mrs\.?|ms\.?|shri|smt\.?|dr\.?)\s+""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\b(?:s/o|w/o|d/o|c/o)\b.*$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*\|\s*.*$"""), "")
            .replace(Regex("""^[:\-\s]+"""), "")
            .replace(Regex("""[,.\-\s]+$"""), "")
            .trim()
            .let { str ->
                if (str == str.uppercase() && str.any { it.isLetter() }) {
                    str.lowercase().split(" ").joinToString(" ") { word ->
                        word.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                    }
                } else {
                    str
                }
            }
    }

    private fun isPlausibleName(value: String): Boolean {
        if (value.length < 3 || value.length > 50) return false
        if (value.count { it.isDigit() } > 0) return false
        val letterCount = value.count { it.isLetter() }
        if (letterCount < 3) return false
        val bannedWords = listOf("policy", "premium", "receipt", "amount", "date", "insurance", "limited", "corporation", "branch", "gst", "total", "payment", "status", "success", "plan")
        val lower = value.lowercase()
        if (bannedWords.any { lower.contains(it) }) return false
        return true
    }

    private fun extractPolicyNumber(lines: List<String>): ParsedField<String> {
        for (i in lines.indices) {
            val line = lines[i]
            for (pattern in policyLabelPatterns) {
                val match = pattern.find(line) ?: continue
                val inlineCandidate = extractPolicyToken(match.groupValues[1])
                if (inlineCandidate != null) {
                    return ParsedField(inlineCandidate, FieldConfidence.HIGH)
                }
                val nextLine = lines.getOrNull(i + 1)
                if (nextLine != null) {
                    val nextCandidate = extractPolicyToken(nextLine)
                    if (nextCandidate != null) {
                        return ParsedField(nextCandidate, FieldConfidence.HIGH)
                    }
                }
            }
        }

        // Fallback: classic 9-to-12-digit LIC/insurance policy numbers standing alone
        val numericPolicyRegex = Regex("""\b(\d{9,14})\b""")
        for (line in lines) {
            val lower = line.lowercase()
            if (lower.contains("phone") || lower.contains("mobile") || lower.contains("gst") || lower.contains("pan") || lower.contains("utr") || lower.contains("ref")) {
                continue
            }
            val match = numericPolicyRegex.find(line) ?: continue
            val token = match.groupValues[1]
            // Skip 10-digit Indian mobile numbers starting with 6-9
            if (token.length == 10 && token.first() in '6'..'9') continue
            return ParsedField(token, FieldConfidence.MEDIUM)
        }

        return ParsedField("", FieldConfidence.LOW)
    }

    private fun extractPolicyToken(text: String): String? {
        val cleaned = text.replace(Regex("""^[:\-\s#]+"""), "").trim()
        if (cleaned.isBlank()) return null

        // Handle spaced digits like "984 512 360" or hyphen/slash separated codes like "OG-24-1901-1801-00012345"
        val tokenRegex = Regex("""^([A-Za-z0-9][A-Za-z0-9/\-]{4,26})""")
        val firstToken = tokenRegex.find(cleaned)?.groupValues?.get(1)?.trim('-', '/', ' ')
        if (firstToken != null && firstToken.count { it.isDigit() } >= 4) {
            val lower = firstToken.lowercase()
            if (lower !in listOf("number", "amount", "holder", "status", "details")) {
                return normalizePolicyToken(firstToken)
            }
        }

        // Handle spaced numeric policy numbers like "8421 0934 21"
        val spacedDigits = Regex("""^([\d\s]{8,20})""").find(cleaned)?.groupValues?.get(1)
        if (spacedDigits != null) {
            val compact = spacedDigits.replace(" ", "")
            if (compact.length in 7..16) return compact
        }

        return null
    }

    private fun normalizePolicyToken(token: String): String {
        val upper = token.uppercase()
        val digits = upper.count { it.isDigit() }
        val onlyDigitsOrOi = upper.all { it.isDigit() || it == 'O' || it == 'I' }
        // Only repair O->0 / I->1 when token is purely numeric aside from common OCR lookalikes
        return if (digits >= 6 && onlyDigitsOrOi) {
            upper.replace('O', '0').replace('I', '1')
        } else {
            upper
        }
    }

    private fun extractPremiumAmount(lines: List<String>): ParsedField<Double?> {
        // Pass 1: Labelled premium lines (highest confidence)
        for (pattern in premiumLabelPatterns) {
            for (i in lines.indices) {
                val line = lines[i]
                val lower = line.lowercase()
                if (lower.contains("sum assured") || lower.contains("late fee") || lower.contains("gst only")) {
                    continue
                }
                val match = pattern.find(line) ?: continue
                val remainder = match.groupValues[1]
                extractBestAmount(remainder)?.let { amount ->
                    return ParsedField(amount, FieldConfidence.HIGH)
                }
                // Check next line if label had no amount beside it
                val nextLine = lines.getOrNull(i + 1)
                if (nextLine != null && !looksLikeLabel(nextLine)) {
                    extractBestAmount(nextLine)?.let { amount ->
                        return ParsedField(amount, FieldConfidence.HIGH)
                    }
                }
            }
        }

        // Pass 2: Any currency-prefixed amount (₹ / Rs. / INR), skipping sum assured
        val candidates = mutableListOf<Double>()
        for (line in lines) {
            val lower = line.lowercase()
            if (lower.contains("sum assured") || lower.contains("cover amount") || lower.contains("idv")) {
                continue
            }
            currencyAmountPattern.findAll(line).forEach { m ->
                parseNumericAmount(m.groupValues[1])?.let { candidates.add(it) }
            }
        }
        if (candidates.isNotEmpty()) {
            // Prefer the largest non-absurd amount (usually total payable over tax line)
            val reasonable = candidates.filter { it in 50.0..50_000_000.0 }
            val chosen = reasonable.maxOrNull() ?: candidates.first()
            return ParsedField(chosen, FieldConfidence.MEDIUM)
        }

        return ParsedField(null, FieldConfidence.LOW)
    }

    private fun extractBestAmount(text: String): Double? {
        currencyAmountPattern.find(text)?.let { m ->
            parseNumericAmount(m.groupValues[1])?.let { return it }
        }
        // Normalize common OCR currency misreads like "R5." or "F " before digits
        val normalized = text
            .replace(Regex("""^[rR][5sS]\.?\s*"""), "")
            .replace(Regex("""^[₹`']\s*"""), "")
        standaloneAmountPattern.find(normalized)?.let { m ->
            val value = parseNumericAmount(m.groupValues[1])
            // Reject values that look like years (2024, 2025, 2026) when standalone without decimals/commas
            if (value != null && !(value in 1990.0..2099.0 && !m.groupValues[1].contains('.') && !m.groupValues[1].contains(','))) {
                return value
            }
        }
        return null
    }

    private fun parseNumericAmount(raw: String): Double? {
        val cleaned = raw.replace(",", "").trim()
        return cleaned.toDoubleOrNull()?.takeIf { it > 0.0 }
    }

    private fun extractDueDate(lines: List<String>): ParsedField<String> {
        for (i in lines.indices) {
            val line = lines[i]
            val match = dateLabelPattern.find(line) ?: continue
            val remainder = match.groupValues[1]
            dateValuePattern.find(remainder)?.let {
                return ParsedField(it.groupValues[1].trim(), FieldConfidence.HIGH)
            }
            val nextLine = lines.getOrNull(i + 1)
            if (nextLine != null) {
                dateValuePattern.find(nextLine)?.let {
                    return ParsedField(it.groupValues[1].trim(), FieldConfidence.HIGH)
                }
            }
        }
        for (line in lines) {
            dateValuePattern.find(line)?.let {
                return ParsedField(it.groupValues[1].trim(), FieldConfidence.MEDIUM)
            }
        }
        return ParsedField("", FieldConfidence.LOW)
    }

    private fun extractInsurerOrPlan(lines: List<String>, rawText: String): ParsedField<String> {
        var matchedInsurer = ""
        for ((needle, canonical) in knownInsurers) {
            val wordBoundaryRegex = if (needle.length <= 4) {
                Regex("""\b${Regex.escape(needle)}\b""", RegexOption.IGNORE_CASE)
            } else {
                Regex(Regex.escape(needle), RegexOption.IGNORE_CASE)
            }
            if (wordBoundaryRegex.containsMatchIn(rawText)) {
                matchedInsurer = canonical
                break
            }
        }

        var matchedPlan = ""
        for (line in lines) {
            val m = planLabelPattern.find(line) ?: continue
            val candidate = m.groupValues[1].trim()
            if (candidate.length in 3..45) {
                matchedPlan = candidate
                break
            }
        }

        val combined = when {
            matchedInsurer.isNotBlank() && matchedPlan.isNotBlank() -> {
                if (matchedPlan.contains(matchedInsurer, ignoreCase = true)) matchedPlan
                else "$matchedInsurer · $matchedPlan"
            }
            matchedInsurer.isNotBlank() -> matchedInsurer
            matchedPlan.isNotBlank() -> matchedPlan
            else -> ""
        }

        return ParsedField(
            value = combined,
            confidence = if (combined.isNotBlank()) FieldConfidence.HIGH else FieldConfidence.LOW
        )
    }

    private fun extractPhoneNumber(rawText: String): ParsedField<String> {
        val match = phonePattern.find(rawText) ?: return ParsedField("", FieldConfidence.LOW)
        val digits = match.groupValues[1].replace(Regex("""[^\d]"""), "")
        return if (digits.length == 10) {
            ParsedField(digits, FieldConfidence.HIGH)
        } else {
            ParsedField("", FieldConfidence.LOW)
        }
    }

    private fun inferPaymentStatus(rawText: String): PaymentStatus {
        val lower = rawText.lowercase()
        return when {
            lower.contains("receipt") ||
                lower.contains("paid successfully") ||
                lower.contains("payment successful") ||
                lower.contains("amount paid") ||
                lower.contains("received with thanks") ||
                lower.contains("transaction successful") -> PaymentStatus.PAID
            lower.contains("due notice") ||
                lower.contains("renewal notice") ||
                lower.contains("payment due") ||
                lower.contains("overdue") ||
                lower.contains("unpaid") -> PaymentStatus.DUE
            else -> PaymentStatus.PAID
        }
    }

    private fun looksLikeLabel(line: String): Boolean {
        val lower = line.lowercase()
        return lower.endsWith(":") ||
            lower.startsWith("policy no") ||
            lower.startsWith("customer name") ||
            lower.startsWith("premium") ||
            lower.startsWith("due date") ||
            lower.startsWith("mobile") ||
            lower.startsWith("plan name")
    }
}
