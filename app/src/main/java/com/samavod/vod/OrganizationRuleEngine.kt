package com.samavod.vod

import java.net.URI
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.Locale

/** Pure validation and matching for saved organization rules. */
object OrganizationRuleEngine {
    fun validate(rule: AutomationRule, arabic: Boolean = false): List<String> {
        val errors = mutableListOf<String>()
        if (rule.name.isBlank()) errors += if (arabic) "أدخل اسمًا للقاعدة." else "Rule name is required"
        // A folder name padded with spaces ("/Movies ", "/ Movies",
        // typed or restored) is a different folder from "/Movies":
        // as a path condition it silently matched nothing, and as a
        // target it would copy/move into a look-alike folder. Trimming
        // silently could redirect a MOVE, so say so instead; spaces
        // inside a name ("/My Movies") stay valid.
        if (!isSafeAbsolutePath(rule.targetPath) || hasPaddedSegment(rule.targetPath)) errors += if (arabic) "اختر مجلد وجهة بمسار مطلق آمن يبدأ بـ / ودون مسافات في أول اسم مجلد أو آخره." else "Target path must be an absolute safe path without leading or trailing spaces in a folder name"
        // Conditions that narrow nothing: a minimum size of 0, a
        // modified-from date at/before the epoch (1970-01-01 in the
        // editor), and the root path "/" each pass the old "at least
        // one condition" check while matching every file of known
        // size/date outside the target -- alone, or combined with
        // each other (root + min 0 swept the whole account while the
        // card looked scoped). Beside a real condition they are
        // harmless redundancy; without one the rule has no matching
        // condition at all. A maximum size (even 0 = empty files
        // only), a modified-until date, and a narrower folder are
        // real conditions.
        val hasRealCondition = rule.extension.isNotBlank() || rule.containsText.isNotBlank() ||
            (rule.minSizeBytes != null && rule.minSizeBytes > 0L) || rule.maxSizeBytes != null ||
            rule.modifiedBeforeMillis != null ||
            (rule.modifiedAfterMillis != null && rule.modifiedAfterMillis > 0L) ||
            (rule.pathPrefix.isNotBlank() && normalizePath(rule.pathPrefix) != "/")
        val hasAnyCondition = rule.extension.isNotBlank() || rule.containsText.isNotBlank() ||
            rule.minSizeBytes != null || rule.maxSizeBytes != null ||
            rule.modifiedBeforeMillis != null || rule.modifiedAfterMillis != null ||
            rule.pathPrefix.isNotBlank()
        if (!hasRealCondition) {
            errors += when {
                !hasAnyCondition && arabic -> "أضف شرط مطابقة واحدًا على الأقل."
                !hasAnyCondition -> "At least one matching condition is required"
                arabic -> "الشروط الحالية لا تضيّق المطابقة (حد أدنى للحجم 0 أو مسار «/» أو تاريخ من 1970) فتطابق كل الملفات تقريبًا؛ أضف شرطًا حقيقيًا مثل امتداد أو اسم أو حجم أكبر من صفر."
                else -> "The current conditions narrow nothing (minimum size 0, path \"/\", or a from-1970 date) and would match almost every file; add a real condition such as an extension, a name, or a minimum size above zero"
            }
        }
        if (rule.minSizeBytes != null && rule.minSizeBytes < 0L) errors += if (arabic) "الحد الأدنى للحجم لا يمكن أن يكون سالبًا." else "Minimum size cannot be negative"
        if (rule.maxSizeBytes != null && rule.maxSizeBytes < 0L) errors += if (arabic) "الحد الأقصى للحجم لا يمكن أن يكون سالبًا." else "Maximum size cannot be negative"
        if (rule.minSizeBytes != null && rule.maxSizeBytes != null &&
            rule.minSizeBytes > rule.maxSizeBytes
        ) errors += if (arabic) "الحد الأدنى للحجم أكبر من الحد الأقصى؛ صحّح القيمتين." else "Minimum size cannot exceed maximum size"
        if (rule.modifiedBeforeMillis != null && rule.modifiedAfterMillis != null &&
            rule.modifiedAfterMillis > rule.modifiedBeforeMillis
        ) errors += if (arabic) "تاريخ «بعد» لا يمكن أن يكون أحدث من تاريخ «قبل»؛ صحّح التاريخين." else "Modified-after date cannot be later than modified-before date"
        // The mirror of the from-1970 no-op: a modified-until date at or
        // before the epoch (1970-01-01 in the editor is end-of-day, so
        // this arrives only from a restored/hand-edited rule) matches no
        // real file -- unknown dates already fail the date check -- yet
        // it passed validation, stayed enabled, silently matched nothing
        // on every run, and killed every real condition combined with
        // it, like the phantom contains check below. Say so instead.
        if (rule.modifiedBeforeMillis != null && rule.modifiedBeforeMillis <= 0L) {
            errors += if (arabic) "تاريخ «عُدّل حتى» عند 1970 أو قبله لا يطابق أي ملف حقيقي؛ اختر تاريخًا أحدث أو احذف الشرط."
            else "Modified-until date at or before 1970 matches no real file; pick a later date or remove the condition"
        }
        if (rule.pathPrefix.isNotBlank() && (!isSafeAbsolutePath(rule.pathPrefix) || hasPaddedSegment(rule.pathPrefix))) {
            errors += if (arabic) "شرط المسار يجب أن يكون مسارًا مطلقًا آمنًا يبدأ بـ / ودون مسافات في أول اسم مجلد أو آخره." else "Path condition must be an absolute safe path without leading or trailing spaces in a folder name"
        }
        // An extension typed as "*.mkv" or restored from an old backup as
        // " mkv " used to be accepted and then silently match nothing.
        // Normalise the harmless spellings in matches(); anything that is
        // still not a plain extension is a visible validation error.
        if (rule.extension.isNotBlank() && !isPlainExtension(normalizeExtension(rule.extension))) {
            errors += if (arabic) "الامتداد يجب أن يكون امتدادًا واحدًا مثل mkv دون مسافات أو رموز."
            else "Extension must be a single extension such as mkv, without spaces or symbols"
        }
        // A "name contains" condition made only of tatweel, diacritics or
        // separators ("ـــ", "ًٌ", "._-") folds to empty in matches(), so
        // the rule passed validation, stayed enabled, and silently
        // matched nothing forever — even killing every other condition
        // combined with it. Say so instead, like the extension check.
        if (rule.containsText.isNotBlank() &&
            VodEpisodeBrowser.normalize(rule.containsText).isEmpty()
        ) {
            errors += if (arabic) "شرط «الاسم يحتوي» فارغ فعليًا؛ اكتب كلمة أو جزءًا من الاسم."
            else "Name-contains condition is effectively empty; type a word or part of a name"
        }
        // A restored rule can carry padding around the account URL; that
        // is the same account, not an invalid condition. But a prefix
        // alone ("https://", "https:///path", a host with spaces) used
        // to pass this check and then match no account ever, so the
        // rule stayed enabled and silently did nothing -- the same
        // phantom-condition family as the blank contains/root/no-op
        // checks above. Require a parseable HTTP(S) URL with a host;
        // spelling variants of a real account (case, default port,
        // trailing slash, base path) stay valid and match by
        // AccountTokenKey identity in accountMatches(). A query,
        // fragment, embedded credentials, or an out-of-range port is
        // the same dead condition one step later: the host parses,
        // but AccountTokenKey.normalize keeps those parts, so the
        // rule can never equal a real account URL (which carries
        // none of them) and silently matches nothing -- and embedded
        // credentials would also be exported in backups.
        val accountUrl = rule.accountUrl.trim()
        if (accountUrl.isNotBlank() && !isAccountUrl(accountUrl)) {
            errors += if (arabic) "شرط الحساب يجب أن يكون رابط حساب HTTP(S) كاملًا باسم خادم ودون استعلام أو جزء أو بيانات دخول، مثل https://example.com."
            else "Account condition must be a complete HTTP(S) account URL with a host and no query, fragment, or credentials, such as https://example.com"
        }
        return errors
    }

    fun matchingFiles(
        rule: AutomationRule,
        accountUrl: String,
        items: List<FileItem>
    ): List<FileItem> {
        // P0-04: validate and normalize the rule once for the whole inventory
        // instead of once per candidate file. Matching semantics are unchanged.
        val prepared = prepare(rule, accountUrl)
        if (!prepared.valid) return emptyList()
        return items.filter { item -> matchesPrepared(prepared, item) }
    }

    fun matches(rule: AutomationRule, accountUrl: String, item: FileItem): Boolean =
        matchesPrepared(prepare(rule, accountUrl), item)

    /** Rule state that does not depend on the candidate file, computed once. */
    private class PreparedRule(
        val valid: Boolean,
        val extension: String?,
        val containsText: String?,
        val minSizeBytes: Long?,
        val maxSizeBytes: Long?,
        val modifiedBeforeMillis: Long?,
        val modifiedAfterMillis: Long?,
        val pathPrefixRoot: String?,
        val targetRoot: String
    )

    private fun prepare(rule: AutomationRule, accountUrl: String): PreparedRule = PreparedRule(
        valid = rule.enabled && validate(rule).isEmpty() && accountMatches(rule, accountUrl),
        extension = rule.extension.takeIf { it.isNotBlank() }?.let { normalizeExtension(it) },
        containsText = rule.containsText.takeIf { it.isNotBlank() }
            ?.let { VodEpisodeBrowser.normalize(it) }?.takeIf { it.isNotEmpty() },
        minSizeBytes = rule.minSizeBytes,
        maxSizeBytes = rule.maxSizeBytes,
        modifiedBeforeMillis = rule.modifiedBeforeMillis,
        modifiedAfterMillis = rule.modifiedAfterMillis,
        pathPrefixRoot = rule.pathPrefix.takeIf { it.isNotBlank() }?.let { normalizePath(it) },
        targetRoot = normalizePath(rule.targetPath)
    )

    private fun matchesPrepared(prepared: PreparedRule, item: FileItem): Boolean {
        // A candidate in a padded folder ("/ Movies/a.mkv") is a
        // look-alike of "/Movies", not that folder: padding is
        // rejected in candidate paths exactly as in the rule's own
        // paths, so it matches nothing, not even an extension-only
        // rule. Spaces inside a name ("/My Movies") stay valid.
        if (!prepared.valid || item.isDirectory || !isSafeAbsolutePath(item.path) ||
            hasPaddedSegment(item.path)
        ) return false
        // A file already in the exact target folder must not match again
        // (copy/move onto itself); subfolders of the target still match.
        if (normalizePath(item.path.substringBeforeLast('/', "/")) == prepared.targetRoot) return false
        if (prepared.extension != null &&
            !item.name.substringAfterLast('.', "").equals(prepared.extension, true)
        ) return false
        if (prepared.containsText != null &&
            !VodEpisodeBrowser.normalize(item.name).contains(prepared.containsText)) return false
        if (prepared.minSizeBytes != null && (item.size < 0L || item.size < prepared.minSizeBytes)) return false
        if (prepared.maxSizeBytes != null && (item.size < 0L || item.size > prepared.maxSizeBytes)) return false
        if (prepared.pathPrefixRoot != null && !isWithinPath(item.path, prepared.pathPrefixRoot)) return false
        if (prepared.modifiedBeforeMillis != null || prepared.modifiedAfterMillis != null) {
            val modified = parseModifiedMillis(item.modified) ?: return false
            if (prepared.modifiedBeforeMillis != null && modified > prepared.modifiedBeforeMillis) return false
            if (prepared.modifiedAfterMillis != null && modified < prepared.modifiedAfterMillis) return false
        }
        return true
    }


    // A rule scoped to an account silently matched nothing when the same
    // account was re-added (or restored) in another spelling of its URL:
    // trailing slash, scheme/host case, or the default port written out.
    // Account identity is the one AccountTokenKey already canonicalises
    // for token storage, so rule scoping uses exactly that; a different
    // host, non-default port, or base path is still a different account.
    private fun isAccountUrl(value: String): Boolean {
        val uri = runCatching { URI(value) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase(Locale.ROOT)
        return (scheme == "https" || scheme == "http") && !uri.host.isNullOrBlank() &&
            uri.rawUserInfo == null && uri.rawQuery == null && uri.rawFragment == null &&
            (uri.port == -1 || uri.port in 1..65535)
    }

    private fun accountMatches(rule: AutomationRule, accountUrl: String): Boolean =
        rule.accountUrl.isBlank() ||
            AccountTokenKey.normalize(rule.accountUrl) == AccountTokenKey.normalize(accountUrl)

    fun ordered(rules: List<AutomationRule>): List<AutomationRule> =
        // Lowercase each name once instead of once per comparison; the sort
        // keys, tie-breaking and stability are exactly as before.
        rules.map { rule -> rule to rule.name.lowercase(Locale.ROOT) }
            .sortedWith(
                compareByDescending<Pair<AutomationRule, String>> { it.first.priority }
                    .thenBy { it.second }
                    .thenBy { it.first.id }
            )
            .map { it.first }

    /** " *.MKV " / ".mkv" / "mkv" all mean the mkv extension. */
    private fun normalizeExtension(raw: String): String =
        raw.trim().removePrefix("*.").removePrefix(".").trim()

    // The editor stores extension as typed minus one leading dot, so
    // "*.MKV" was saved verbatim: matching normalised it, but the card
    // summary printed ".*.mkv", the editor reopened with "*.mkv", and
    // backups re-exported the spelling forever. A plain extension is
    // stored in the one live spelling (bare, lowercase); anything that
    // is not plain ("tar.gz", "*") is only trimmed, so validate() still
    // rejects it visibly instead of canonicalisation hiding the error.
    fun canonicalExtension(raw: String): String {
        val normalized = normalizeExtension(raw)
        return if (isPlainExtension(normalized)) normalized.lowercase(Locale.ROOT)
        else raw.trim()
    }

    // Same family for the name condition: padding around the phrase is
    // not part of it (the editor trims, matching folds it away), but a
    // restored rule carried it into the card («  حلقة  »), the editor,
    // and every later backup. Whitespace-only is no condition.
    fun canonicalContainsText(raw: String): String = raw.trim()

    // Account-condition spelling: " https://Example.COM:443/ " restored
    // from a backup validated and matched (validate trims, matching
    // compares AccountTokenKey identity), but the raw spelling was
    // stored, reopened in the editor, and re-exported forever, and the
    // editor's literal account comparison could refuse to open the
    // rule although its account exists. A valid account URL is stored
    // in the one identity spelling AccountTokenKey already uses for
    // favorites/recent (lowercase scheme/host, default port dropped,
    // no trailing slash; a non-default port or base path stays, as it
    // is a different account). Blank is no account condition. Anything
    // validate() must reject (hostless, query, fragment, credentials,
    // out-of-range port) is only trimmed, so the error stays visible
    // and the rule still restores disabled.
    fun canonicalAccountUrl(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.isNotEmpty() && isAccountUrl(trimmed)) {
            AccountTokenKey.normalize(trimmed)
        } else {
            trimmed
        }
    }

    // Slash spelling of the target / path condition: "//Movies//Series/"
    // typed in the editor or restored passed validation (matching
    // normalises slashes), but the raw spelling was printed on the
    // card, reopened in the editor, exported in backups, and handed
    // verbatim to the copy/move engine as the destination. Collapse
    // duplicate/trailing slashes to the one live spelling. Anything
    // validate() must reject stays byte-for-byte raw so the error
    // remains visible: a padded folder name ("/Movies " is a different
    // folder; trimming could redirect a MOVE), "." / ".." segments,
    // backslashes, and relative paths. Blank stays blank (no path
    // condition / no target invented), root stays "/".
    fun canonicalRulePath(raw: String): String {
        if (raw.isBlank()) return ""
        if (!raw.startsWith('/') || raw.contains('\\') || hasPaddedSegment(raw) ||
            raw.split('/').any { it == "." || it == ".." }
        ) return raw
        return normalizePath(raw)
    }

    private fun isPlainExtension(value: String): Boolean =
        value.isNotEmpty() && value.all { it.isLetterOrDigit() }

    private fun isWithinPath(path: String, root: String): Boolean {
        val candidate = normalizePath(path)
        return root == "/" || candidate == root || candidate.startsWith("$root/")
    }

    // P0-04: normalizePath/isSafeAbsolutePath run per inventory item in
    // matchingFiles. normalizePath used to split the path into a segment
    // list (plus a filtered copy and a join) on every call; it now scans
    // the string in place and allocates only the normalized result, with
    // a segment kept exactly when it is not blank, as before.
    // isSafeAbsolutePath already scanned segments in place (merged
    // organization-rule-prepared); the backslash check is folded into
    // that same scan instead of a separate contains() pass.
    private fun normalizePath(path: String): String {
        val trimmed = path.trim()
        val out = StringBuilder(trimmed.length + 1)
        var index = 0
        while (index < trimmed.length) {
            var end = trimmed.indexOf('/', index)
            if (end < 0) end = trimmed.length
            // A segment is kept exactly when it is not blank, as before.
            var blank = true
            for (i in index until end) {
                if (!trimmed[i].isWhitespace()) { blank = false; break }
            }
            if (!blank) {
                out.append('/')
                out.append(trimmed, index, end)
            }
            index = end + 1
        }
        return if (out.isEmpty()) "/" else out.toString()
    }

    private fun hasPaddedSegment(path: String): Boolean =
        path.split('/').any { it.isNotEmpty() && it != it.trim() }

    private fun isSafeAbsolutePath(path: String): Boolean {
        if (!path.startsWith('/')) return false
        var index = 0
        while (index < path.length) {
            var end = path.indexOf('/', index)
            if (end < 0) end = path.length
            val length = end - index
            if (length == 1 && path[index] == '.') return false
            if (length == 2 && path[index] == '.' && path[index + 1] == '.') return false
            for (i in index until end) {
                if (path[i] == '\\') return false
            }
            index = end + 1
        }
        return true
    }

    private fun parseModifiedMillis(value: String): Long? {
        val normalized = value.trim()
        if (normalized.isEmpty()) return null
        normalized.toLongOrNull()?.let { return if (it in -100_000_000_000L..100_000_000_000L) it * 1000L else it }
        // Common OpenList shape parsed arithmetically (StrictIsoModified,
        // pair 45); anything it does not prove valid falls through to the
        // original parse attempts below, so epoch scaling and the
        // date-only UTC fallback keep their exact semantics.
        StrictIsoModified.parseMillisOrNull(normalized)?.let { return it }
        return runCatching { Instant.parse(normalized).toEpochMilli() }.getOrNull()
            ?: runCatching { OffsetDateTime.parse(normalized).toInstant().toEpochMilli() }.getOrNull()
            ?: runCatching { LocalDate.parse(normalized).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli() }.getOrNull()
    }
}
