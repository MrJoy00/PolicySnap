package com.policysnap.app.data.remote

import com.policysnap.app.data.local.PolicyRecord
import com.policysnap.app.domain.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

sealed class SyncResult {
    data class Success(val message: String, val rowNumber: Int? = null) : SyncResult()
    data class Error(val message: String) : SyncResult()
}

class SheetsSyncClient {
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    suspend fun testConnection(webhookUrl: String, tabName: String): SyncResult = withContext(Dispatchers.IO) {
        val cleanUrl = webhookUrl.trim()
        val parsed = cleanUrl.toHttpUrlOrNull()
            ?: return@withContext SyncResult.Error("Enter a valid https:// Apps Script Web App URL.")
        if (parsed.scheme != "https") {
            return@withContext SyncResult.Error("URL must start with https://")
        }

        val pingUrl = parsed.newBuilder()
            .addQueryParameter("action", "ping")
            .addQueryParameter("tab", tabName.ifBlank { "Customers" })
            .build()

        val request = Request.Builder()
            .url(pingUrl)
            .get()
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext SyncResult.Error(friendlyHttpError(response.code, body))
                }
                if (looksLikeGoogleLoginPage(body)) {
                    return@withContext SyncResult.Error(
                        "Sheet access denied. Redeploy Web App with Access set to 'Anyone'."
                    )
                }
                val json = runCatching { JSONObject(body) }.getOrNull()
                if (json != null && json.optBoolean("ok", false)) {
                    val sheetName = json.optString("sheetName").ifBlank { tabName }
                    SyncResult.Success("Connected to tab '$sheetName'")
                } else {
                    val err = json?.optString("error")?.takeIf { it.isNotBlank() }
                    SyncResult.Error(err ?: "Connected, but received an unexpected response. Verify the pasted Apps Script.")
                }
            }
        } catch (e: IOException) {
            SyncResult.Error("Network error: ${e.message ?: "Unable to reach Google Sheets"}")
        }
    }

    suspend fun uploadRecord(
        webhookUrl: String,
        tabName: String,
        record: PolicyRecord
    ): SyncResult = withContext(Dispatchers.IO) {
        val cleanUrl = webhookUrl.trim()
        val parsed = cleanUrl.toHttpUrlOrNull()
            ?: return@withContext SyncResult.Error("Google Sheets URL is not configured or invalid.")
        if (parsed.scheme != "https") {
            return@withContext SyncResult.Error("Google Sheets URL must use https://")
        }

        val payload = JSONObject().apply {
            put("action", "append")
            put("tab", tabName.ifBlank { "Customers" })
            put("timestamp", Formatters.formatDateTime(record.createdAt))
            put("customerName", record.customerName.trim())
            put("policyNumber", record.policyNumber.trim())
            put("premiumAmount", record.premiumAmount)
            put("dueDate", record.dueDate.trim())
            put("insurerOrPlan", record.insurerOrPlan.trim())
            put("phoneNumber", record.phoneNumber.trim())
            put("status", record.paymentStatus.label)
            put("notes", record.notes.trim())
        }

        // Sending text/plain avoids CORS edge issues on Google Apps Script while still parsing JSON in e.postData.contents
        val requestBody = payload.toString().toRequestBody("text/plain; charset=utf-8".toMediaType())
        val request = Request.Builder()
            .url(parsed)
            .post(requestBody)
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext SyncResult.Error(friendlyHttpError(response.code, body))
                }
                if (looksLikeGoogleLoginPage(body)) {
                    return@withContext SyncResult.Error(
                        "Authorization required. Redeploy Apps Script with 'Who has access' = Anyone."
                    )
                }
                val json = runCatching { JSONObject(body) }.getOrNull()
                if (json != null && json.optBoolean("ok", false)) {
                    val row = if (json.has("row")) json.optInt("row") else null
                    SyncResult.Success(
                        message = if (row != null) "Saved to row $row" else "Saved to Google Sheets",
                        rowNumber = row
                    )
                } else {
                    val err = json?.optString("error")?.takeIf { it.isNotBlank() }
                    SyncResult.Error(err ?: "Upload failed: unexpected response from Apps Script.")
                }
            }
        } catch (e: IOException) {
            SyncResult.Error("Connection failed: ${e.message ?: "Check internet access"}")
        }
    }

    private fun looksLikeGoogleLoginPage(body: String): Boolean {
        val lower = body.lowercase()
        return lower.contains("accounts.google.com") || lower.contains("<title>sign in") || lower.contains("servicelogin")
    }

    private fun friendlyHttpError(code: Int, body: String): String = when (code) {
        401, 403 -> "Permission denied ($code). Set Apps Script access to 'Anyone' and redeploy."
        404 -> "Web App URL not found (404). Check you copied the full /exec URL."
        else -> {
            val snippet = body.replace(Regex("<[^>]*>"), " ").trim().take(100)
            if (snippet.isNotBlank()) "Server error ($code): $snippet" else "Server error ($code)."
        }
    }

    companion object {
        const val APPS_SCRIPT_TEMPLATE: String = """function doGet(e) {
  try {
    var tabName = (e && e.parameter && e.parameter.tab) ? e.parameter.tab : 'Customers';
    var ss = SpreadsheetApp.getActiveSpreadsheet();
    var sheet = getOrCreateSheet(ss, tabName);
    return jsonResponse({
      ok: true,
      sheetName: sheet.getName(),
      rows: sheet.getLastRow()
    });
  } catch (err) {
    return jsonResponse({ ok: false, error: err.toString() });
  }
}

function doPost(e) {
  try {
    var data = JSON.parse(e.postData.contents);
    var tabName = data.tab || 'Customers';
    var ss = SpreadsheetApp.getActiveSpreadsheet();
    var sheet = getOrCreateSheet(ss, tabName);

    var row = [
      data.timestamp || new Date().toISOString(),
      data.customerName || '',
      "'" + (data.policyNumber || ''),
      Number(data.premiumAmount || 0),
      data.dueDate || '',
      data.insurerOrPlan || '',
      data.phoneNumber ? "'" + data.phoneNumber : '',
      data.status || 'Paid',
      data.notes || ''
    ];

    sheet.appendRow(row);
    var lastRow = sheet.getLastRow();
    sheet.getRange(lastRow, 4).setNumberFormat('#,##0.00');

    return jsonResponse({ ok: true, row: lastRow, sheetName: sheet.getName() });
  } catch (err) {
    return jsonResponse({ ok: false, error: err.toString() });
  }
}

function getOrCreateSheet(ss, tabName) {
  var sheet = ss.getSheetByName(tabName);
  if (!sheet) {
    sheet = ss.insertSheet(tabName);
  }
  if (sheet.getLastRow() === 0) {
    sheet.appendRow([
      'Timestamp',
      'Customer Name',
      'Policy Number',
      'Premium Amount (INR)',
      'Due / Receipt Date',
      'Insurer / Plan',
      'Phone Number',
      'Status',
      'Notes'
    ]);
    sheet.getRange(1, 1, 1, 9).setFontWeight('bold');
    sheet.setFrozenRows(1);
  }
  return sheet;
}

function jsonResponse(obj) {
  return ContentService
    .createTextOutput(JSON.stringify(obj))
    .setMimeType(ContentService.MimeType.JSON);
}"""
    }
}
