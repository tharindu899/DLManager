package com.tharindu.dlmanager.download

import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder

/**
 * Google Drive never hands out a plain file link. A share link is a web page, and big files
 * (or files Drive cannot scan) answer with an HTML "download anyway" page instead of the data.
 * This turns every Drive link into a direct one and reads that confirm page when it shows up.
 */
object GoogleDrive {
    private const val DIRECT = "https://drive.usercontent.google.com/download"

    private val ID = Regex("^[A-Za-z0-9_-]{10,}$")
    private val FILE_PATH = Regex("^/(?:u/\\d+/)?file/d/([A-Za-z0-9_-]{10,})(?:/(?:view|preview|edit))?/?$")
    private val DOC_PATH = Regex("^/(document|spreadsheets|presentation)/d/([A-Za-z0-9_-]{10,})(?:/.*)?$")
    private val FOLDER_PATH = Regex("^/(?:u/\\d+/)?(?:drive/(?:u/\\d+/)?folders|folderview)(?:/.*)?$")

    private fun parts(url: String): Triple<String, String, Map<String, String>>? {
        val uri = runCatching { URI(url.substringBefore('#')) }.getOrNull() ?: return null
        val host = uri.host?.lowercase() ?: return null
        val query = (uri.rawQuery ?: "").split('&').filter { '=' in it }.associate {
            it.substringBefore('=') to runCatching { URLDecoder.decode(it.substringAfter('='), "UTF-8") }
                .getOrDefault(it.substringAfter('='))
        }
        return Triple(host, uri.path ?: "", query)
    }

    private fun direct(id: String, query: Map<String, String>): String {
        val key = query["resourcekey"]?.let { "&resourcekey=" + URLEncoder.encode(it, "UTF-8") } ?: ""
        return "$DIRECT?id=$id&export=download&confirm=t$key"
    }

    /** True for any link that points at a Drive file, Google Doc export or Drive folder. */
    fun isDrive(url: String): Boolean {
        val host = parts(url)?.first ?: return false
        return host == "drive.google.com" || host == "docs.google.com" || host == "drive.usercontent.google.com"
    }

    /**
     * The direct link for a Drive file, or null when [url] is not one. Plain page loads (thumbnails,
     * previews, script requests) return null so a browser does not list them as files.
     */
    fun directFor(url: String): String? {
        val (host, path, query) = parts(url) ?: return null
        return when (host) {
            "drive.google.com" -> {
                FILE_PATH.matchEntire(path)?.let { return direct(it.groupValues[1], query) }
                val id = query["id"]?.takeIf { ID.matches(it) } ?: return null
                val wantsFile = (path == "/open") || (path.endsWith("/uc") && query["export"] == "download")
                if (wantsFile) direct(id, query) else null
            }
            "drive.usercontent.google.com" -> {
                if (path != "/download") return null
                val id = query["id"]?.takeIf { ID.matches(it) } ?: return null
                // A confirm link carries a token of its own: keep it as it is.
                if ("uuid" in query) url else direct(id, query)
            }
            "docs.google.com" -> {
                if (path == "/uc") {
                    val id = query["id"]?.takeIf { ID.matches(it) } ?: return null
                    return if (query["export"] == "download") direct(id, query) else null
                }
                docExport(path)
            }
            else -> null
        }
    }

    /** Docs, Sheets and Slides cannot be downloaded as they are: export them as Office files. */
    private fun docExport(path: String): String? {
        val m = DOC_PATH.matchEntire(path) ?: return null
        val (kind, id) = m.destructured
        if (path.endsWith("/export")) return null
        val format = when (kind) { "document" -> "docx"; "spreadsheets" -> "xlsx"; else -> "pptx" }
        return "https://docs.google.com/$kind/d/$id/export?format=$format"
    }

    fun isFolder(url: String): Boolean {
        val (host, path, _) = parts(url) ?: return false
        return host == "drive.google.com" && FOLDER_PATH.matches(path)
    }

    /** The link that Drive's own "Download anyway" form would open, or null when the page has no form. */
    fun confirmLink(html: String): String? {
        val form = Regex("<form[^>]+id=\"download-form\"[^>]*>(.*?)</form>", RegexOption.DOT_MATCHES_ALL)
            .find(html) ?: return null
        val tag = Regex("<form[^>]+id=\"download-form\"[^>]*>").find(html)?.value ?: return null
        val action = Regex("action=\"([^\"]+)\"").find(tag)?.groupValues?.get(1)?.let(::unescape) ?: DIRECT
        val fields = Regex("<input[^>]+type=\"hidden\"[^>]*>").findAll(form.groupValues[1]).mapNotNull {
            val name = Regex("name=\"([^\"]*)\"").find(it.value)?.groupValues?.get(1)
            val value = Regex("value=\"([^\"]*)\"").find(it.value)?.groupValues?.get(1) ?: ""
            if (name.isNullOrEmpty()) null else name to unescape(value)
        }.toList()
        if (fields.none { it.first == "id" }) return null
        val query = fields.joinToString("&") {
            URLEncoder.encode(it.first, "UTF-8") + "=" + URLEncoder.encode(it.second, "UTF-8")
        }
        return "$action?$query"
    }

    private fun unescape(s: String) = s.replace("&amp;", "&").replace("&quot;", "\"").replace("&#39;", "'")
        .replace("&lt;", "<").replace("&gt;", ">")

    /** Why Drive answered with a page instead of the file, in words a person can act on. */
    fun reason(html: String): String = when {
        "Quota exceeded" in html || "Too many users have viewed or downloaded" in html ||
            "download quota" in html ->
            "Drive says too many people downloaded this file. Try later, or save a copy to your own Drive first."
        "accounts.google.com" in html && ("ServiceLogin" in html || "Sign in" in html) ->
            "This file is private. Sign in to Google in the browser, then download it from there."
        "Request access" in html || "You need access" in html || "You need permission" in html ->
            "You do not have access to this file."
        "can't be found" in html || "Not Found" in html || "was not found" in html ->
            "This Drive file does not exist any more."
        else -> "Google Drive did not give a file for this link."
    }
}
