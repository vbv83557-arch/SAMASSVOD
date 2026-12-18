package com.samavod.vod

import android.content.Context

object AppLog {
    private var db: ScanDatabase?=null
    // The scheme alternation matters: with only "bearer" optional, an
    // "Authorization: Basic <base64>" header redacted the word Basic and
    // left the credential itself in the log. Aliases (passwd,
    // passphrase, passcode, private-key) cover the same assignments.
    private val secrets=Regex("(?i)(authorization|token|password|passwd|passphrase|passcode|cookie|set-cookie|api[_-]?key|private[_-]?key|secret)(\"?\\s*[:=]\\s*)(?:(?:bearer|basic|token)\\s+)?(?:\"[^\"]*\"|'[^']*'|[^\\s,;}&]+)")
    private val cookieHeader=Regex("(?im)(set-cookie|cookie)(\\s*:\\s*)[^\\r\\n]+")
    // Any scheme, not just http(s): OpenList storage-driver errors echo
    // ftp/smb/webdav (and database DSN) connection URLs with credentials.
    private val userinfo=Regex("(?i)([a-z][a-z0-9+.\\-]*://)[^/@\\s:]+(?::[^/@\\s]*)?@")
    // Query, fragment and matrix parameters, incl. compound keys
    // (refresh_token, session-secret). Key segments are
    // separator-delimited so ordinary keys that merely contain a
    // secret word (design=) stay untouched.
    private val querySecrets=Regex("(?i)([?&#;](?:[a-z0-9]+[_-])*(?:signature|token|secret|password|passwd|api[_-]?key|sign)(?:[_-][a-z0-9]+)*=)[^&#;\\s]+")
    // --- ai-provider-key-redact ---
    // OpenAI project keys and Anthropic API keys (Prompt 16) echoed
    // bare in an error message match no generic assignment name,
    // and their sk-proj-/sk-ant- prefixes are distinctive enough
    // to redact on their own. Short lookalikes stay, the lookbehind
    // keeps longer identifiers that merely contain the shape, and
    // underscore forms (sk_live_...) are a sibling slice's shape.
    private val aiProviderKeys=Regex("(?<![0-9A-Za-z_-])sk-(?:proj|ant-api03|ant)-[0-9A-Za-z_-]{20,}")
    // --- auth-scheme-redact ---
    // The scheme alternation matters: with only "bearer" optional, an
    // "Authorization: Basic <base64>" header redacted the word Basic and
    // left the credential itself in the log.
    // A Digest header is a parameter list, not one token: redact the whole
    // value, and bare Digest parameters wherever they appear without it.
    private val digestHeader=Regex("(?im)(authorization\\s*:\\s*digest)\\s+[^\\r\\n]+")
    private val digestParams=Regex("(?i)\\b(username|response|nonce|opaque)(\\s*=\\s*)\"[^\"]*\"")
    // A bare Basic credential with no header name to anchor on. Requiring a
    // digit or base64 punctuation keeps ordinary prose ("Basic
    // authentication failed") intact.
    private val basicCredential=Regex("(?i)\\b(Basic)\\s+(?=[A-Za-z0-9+/=]*[0-9+/=])[A-Za-z0-9+/]{8,}={0,2}")
    // --- aws-key-redact ---
    // AWS credentials (Prompt 16): the named forms slip past the generic
    // assignment pattern (aws_secret_access_key has text after "secret",
    // aws_access_key_id matches no generic name), and a bare access key
    // id (AKIA/ASIA/ABIA/ACCA + 16 upper-case/digits) is distinctive
    // enough to redact on its own. Lookarounds keep longer identifiers
    // that merely contain the shape, and \b keeps prefixed lookalike
    // names (my_aws_access_key_id_note) untouched.
    private val awsNamed=Regex("(?i)\\b(aws_access_key_id|aws_secret_access_key|aws_session_token)(\"?\\s*[:=]\\s*)(?:\"[^\"]*\"|'[^']*'|[^\\s,;}&]+)")
    private val awsKeyId=Regex("(?<![0-9A-Za-z])(?:AKIA|ASIA|ABIA|ACCA)[0-9A-Z]{16}(?![0-9A-Za-z])")
    // --- birth-date-redact ---
    // A labelled birth date ({"date_of_birth":".."}, dob=.., birth-date: ..,
    // birthday="..") echoed by an account/profile response is a stable
    // identity fact that belongs in neither the diagnostic log nor any
    // export carrying it, even though the username and secrets beside it
    // are already redacted. The label must stand alone before : or =, so
    // lookalikes (dob_count=, mydob=, birth_date_count=, file_dob=) and
    // ordinary dates (release dates in file names) stay readable.
    private val birthDates=Regex("(?i)\\b(date[_-]?of[_-]?birth|birth[_-]?date|birthday|dob)(\"?\\s*[:=]\\s*)(?:\"[^\"]*\"|'[^']*'|[^\\s,;}&]+)")
    // --- card-number-redact ---
    // 13-19 digits, optionally grouped by single spaces/dashes; the Luhn
    // check in redact() keeps ordinary long numbers (sizes, ids) intact.
    private val cardCandidate=Regex("(?<![0-9])(?:[0-9][ -]?){12,18}[0-9](?![0-9])")
    // Payment-card numbers can reach the log inside a pasted server error;
    // only Luhn-valid 13-19 digit runs are treated as cards.
    private fun isCardNumber(candidate:String):Boolean{val digits=candidate.filter{it.isDigit()};if(digits.length !in 13..19)return false;var sum=0;var double=false;for(i in digits.length-1 downTo 0){var d=digits[i]-'0';if(double){d*=2;if(d>9)d-=9};sum+=d;double=!double};return sum%10==0}
    // --- compound-secret-redact ---
    // Compound credential keys outside a query string: the plain secrets
    // pattern only fires when the secret word sits directly before the
    // separator, so JSON/config echoes like "aws_secret_access_key": "...",
    // secret_key=... or password_hash=... used to pass through verbatim.
    // The secret word must be a whole _/- separated segment with at least
    // one sibling segment, so secretary_name/design/signal stay untouched.
    private val compoundSecrets=Regex("(?i)(?<![A-Za-z0-9_-])(\"?[A-Za-z0-9]+(?:[_-][A-Za-z0-9]+)*[_-](?:secret|token|password|passwd|passphrase|passcode)(?:[_-][A-Za-z0-9]+)+\"?|\"?(?:secret|token|password|passwd|passphrase|passcode)(?:[_-][A-Za-z0-9]+)+\"?)(\\s*[:=]\\s*)(?:\"[^\"]*\"|'[^']*'|[^\\s,;}&]+)")
    // --- device-id-redact ---
    // Persistent device identifiers echoed in an error or settings dump
    // (imei=.., {"android_id":".."}, serial_number: ..) fingerprint the
    // user's phone in the diagnostic log and any export carrying it, so
    // redact the labelled value. The label must stand alone before : or =,
    // so lookalikes (device_name=, serial=episode, device_id_count=,
    // myimei=) stay readable.
    private val deviceIds=Regex("(?i)\\b(imei|imsi|meid|iccid|android[_-]?id|device[_-]?id|advertising[_-]?id|serial[_-]?number)(\"?'?\\s*[:=]\\s*)(?:\"[^\"]*\"|'[^']*'|[^\\s,;}&]+)")
    // --- email-redact ---
    // Account e-mails echoed by login/server errors identify the owner in an
    // exported diagnostic log; keep only the domain for troubleshooting. The
    // domain must start with a letter and end in a letter TLD so media names
    // like "movie@2024.mkv" or "ep@1080p.mkv" are left untouched.
    private val email=Regex("(?i)(?<![\\w.+/-])[\\w.+-]+@([a-z][a-z0-9-]*(?:\\.[a-z0-9-]+)*\\.[a-z]{2,})(?![\\w-])")
    // --- geo-coordinates-redact ---
    // Precise GPS pair (lat,lng): latitude within +-90 and longitude within
    // +-180, each with at least 4 decimal places (~11 m), comma/semicolon
    // separated as in a geo: URI or a location error. Coarser pairs (2-3
    // decimals, city level) and out-of-range numbers stay readable; a bare
    // in-range decimal pair is over-redacted, which is the safe side here.
    private val geoCoordinates=Regex("(?<![\\d.])-?(?:90(?:\\.0{4,})?|[0-8]?\\d\\.\\d{4,})\\s*[,;]\\s*-?(?:180(?:\\.0{4,})?|1[0-7]\\d\\.\\d{4,}|\\d{1,2}\\.\\d{4,})(?![\\d.])")
    // --- gitlab-npm-token-redact ---
    // GitLab access tokens (glpat-/gldt-/glsoat-) and npm registry
    // tokens (npm_) echoed bare in an error message match no generic
    // assignment name, and their prefixes are distinctive enough to
    // redact on their own (Prompt 16). Short lookalikes stay and the
    // lookbehind keeps longer identifiers containing the shape.
    private val gitlabNpmTokens=Regex("(?<![0-9A-Za-z_-])(?:gl(?:pat|dt|soat)-[0-9A-Za-z_-]{20,}|npm_[0-9A-Za-z]{36,})")
    // --- iban-redact ---
    // IBAN candidate: country + check digits + grouped/contiguous BBAN.
    // Only a mod-97-valid value (15-34 chars stripped) is redacted, so
    // lookalike file names and reference codes survive untouched.
    private val iban=Regex("(?i)\\b[A-Z]{2}[0-9]{2}(?: ?[A-Z0-9]{4}){2,7}(?: ?[A-Z0-9]{1,3})?\\b")
    private fun redactIbans(value:String):String=iban.replace(value){m->
        val compact=m.value.replace(" ","").uppercase()
        if(compact.length in 15..34 && ibanMod97(compact)==1) "[redacted]" else m.value
    }
    private fun ibanMod97(compact:String):Int{
        val rearranged=compact.substring(4)+compact.substring(0,4)
        var remainder=0
        for(c in rearranged){
            val digits=if(c.isDigit()) c.toString() else (c.code-55).toString()
            for(d in digits) remainder=(remainder*10+(d.code-48))%97
        }
        return remainder
    }
    // --- identity-document-redact ---
    // A labelled identity-document number ({"passport_number":".."},
    // national_id=.., identity-number: .., id_card_no="..") echoed by an
    // account/profile response is a stable government identifier that
    // belongs in neither the diagnostic log nor any export carrying it,
    // even though the username and secrets beside it are already
    // redacted. The label must stand alone before : or =, so lookalikes
    // (passport_count=, my_passport=, passport_expiry=, file_id=) and
    // ordinary ids stay readable.
    private val identityDocuments=Regex("(?i)\\b(passport(?:[_-]?(?:number|no|id))?|national[_-]?id(?:entity)?(?:[_-]?(?:number|no))?|identity[_-]?(?:number|no|card)|id[_-]?card(?:[_-]?(?:number|no))?)(\"?\\s*[:=]\\s*)(?:\"[^\"]*\"|'[^']*'|[^\\s,;}&]+)")
    // --- ip-address-redact ---
    // Server addresses are location/network identifiers: an OpenList host is
    // very often a bare LAN/public IP, and it reaches the log inside error
    // text and URLs. Valid-octet IPv4 only (999.1.1.1 and 1.2.3 stay), and
    // IPv6 in full/compressed/zone/IPv4-mapped forms; a bare "::", times
    // (12:34:56) and ratios (16:9) do not match. A four-part version number
    // would also be redacted — accepted, it carries no diagnostic value
    // next to a real host address.
    private val ipv4Address=Regex("(?<![0-9.])(?:25[0-5]|2[0-4][0-9]|1?[0-9]{1,2})(?:\\.(?:25[0-5]|2[0-4][0-9]|1?[0-9]{1,2})){3}(?![0-9]|\\.[0-9])")
    private val ipv6Address=Regex("(?<![0-9A-Fa-f:.])(?:(?:[0-9A-Fa-f]{1,4}:){1,6}(?:25[0-5]|2[0-4][0-9]|1?[0-9]{1,2})(?:\\.(?:25[0-5]|2[0-4][0-9]|1?[0-9]{1,2})){3}|::(?:[0-9A-Fa-f]{1,4}:){1,5}(?:25[0-5]|2[0-4][0-9]|1?[0-9]{1,2})(?:\\.(?:25[0-5]|2[0-4][0-9]|1?[0-9]{1,2})){3}|::(?:25[0-5]|2[0-4][0-9]|1?[0-9]{1,2})(?:\\.(?:25[0-5]|2[0-4][0-9]|1?[0-9]{1,2})){3}|(?:[0-9A-Fa-f]{1,4}:){7}[0-9A-Fa-f]{1,4}|(?:[0-9A-Fa-f]{1,4}:){1,7}:(?:[0-9A-Fa-f]{1,4}(?::[0-9A-Fa-f]{1,4})*)?|:(?::[0-9A-Fa-f]{1,4}){1,7})(?:%[0-9A-Za-z]+)?(?![0-9A-Fa-f]|:[0-9A-Fa-f])")
    // --- jwt-redact ---
    // Bare JWT (OpenList session tokens are JWTs): header segment base64url
    // always starts "eyJ" ({"...). Segment length floors keep ordinary
    // dotted names/versions untouched. Catches tokens pasted into error
    // text with no key name, scheme, or query parameter around them.
    private val bareJwt=Regex("\\beyJ[A-Za-z0-9_-]{8,}={0,2}\\.[A-Za-z0-9_-]{8,}={0,2}\\.[A-Za-z0-9_-]{8,}={0,2}\\b")
    // --- license-key-redact ---
    // A labelled licence/activation key ({"license_key":".."},
    // activation_code=.., product-key: ..) echoed by a provider or
    // account response is a bearer credential for a paid service: it
    // belongs in neither the diagnostic log nor any export carrying
    // it, even though the username and secrets beside it are already
    // redacted. The label must stand alone before : or =, so
    // lookalikes (license=MIT, license_count=, my_license_key=,
    // activation=on, a bare key=) stay readable for diagnosis.
    private val licenseKeys=Regex("(?i)\\b(license[_-]?(?:key|code)|licence[_-]?(?:key|code)|activation[_-]?(?:key|code)|product[_-]?key|subscription[_-]?key)(\"?\\s*[:=]\\s*)(?:\"[^\"]*\"|'[^']*'|[^\\s,;}&]+)")
    // --- mac-address-redact ---
    // MAC address (colon/hyphen pairs or Cisco dotted form): a stable device
    // identifier that can arrive inside a pasted network error. Boundaries
    // keep times, dates and longer hex strings untouched.
    private val macAddress=Regex("(?i)(?<![0-9A-F:.-])(?:(?:[0-9A-F]{2}[:-]){5}[0-9A-F]{2}|(?:[0-9A-F]{4}\\.){2}[0-9A-F]{4})(?![0-9A-F:.-])")
    // --- named-geo-redact ---
    // Named precise coordinates (lat=.. lng=.., latitude: .., JSON "lat": ..)
    // carry the same home-location precision as a geo: pair, so redact each
    // labelled value: latitude within +-90, longitude within +-180, at least
    // 4 decimal places (~11 m). Coarse (city-level) and out-of-range values
    // stay readable, and lookalike labels (latency=, relative=, platform=)
    // never match because the label must stand alone before : or =.
    private val namedLatitude=Regex("(?i)\\b(latitude|lat)(\"?\\s*[:=]\\s*)-?(?:90(?:\\.0{4,})?|[0-8]?\\d\\.\\d{4,})(?![\\d.])")
    private val namedLongitude=Regex("(?i)\\b(longitude|lng|lon)(\"?\\s*[:=]\\s*)-?(?:180(?:\\.0{4,})?|1[0-7]\\d\\.\\d{4,}|\\d{1,2}\\.\\d{4,})(?![\\d.])")
    // --- otp-code-redact ---
    // One-time/verification codes echoed in JSON, forms, or error text, plus a
    // bare OAuth authorization `code` in a callback query/fragment. Explicit
    // key names only, so status_code/error_code/country_code stay readable.
    private val oneTimeCodes=Regex("(?i)(?<![A-Za-z0-9_-])((?:otp|totp|one[_-]?time(?:[_-]?(?:code|password))?|verification[_-]?code|auth(?:orization)?[_-]?code|mfa[_-]?code|2fa[_-]?code|security[_-]?code)\"?\\s*[:=]\\s*)(?:\"[^\"]*\"|'[^']*'|[^\\s,;}&]+)")
    private val queryAuthCode=Regex("(?i)([?&#;]code=)[^&#;\\s]+")
    // --- pem-redact ---
    // A PEM private-key block has no key=value shape, so the assignment
    // pattern above never touches its base64 body. Match the whole block,
    // and fail closed to end-of-text when a truncated log lost the END line.
    private val pemPrivateKey=Regex("(?is)-----BEGIN [A-Z0-9 ]*PRIVATE KEY-----.*?-----END [A-Z0-9 ]*PRIVATE KEY-----")
    private val pemPrivateKeyTruncated=Regex("(?is)-----BEGIN [A-Z0-9 ]*PRIVATE KEY-----.*$")
    // --- person-name-redact ---
    // A labelled person name ({"full_name":".."}, first_name=.., surname: ..)
    // echoed by an account/profile response or settings dump identifies the
    // user in the diagnostic log and any export carrying it, even though
    // the username and secrets beside it are already redacted. The label
    // must stand alone before : or =, so lookalikes (file_name=,
    // full_name_count=, myfull_name=, and a bare name= for the item being
    // diagnosed) stay readable. An unquoted multi-word value loses only
    // its first word; quoted/JSON values are removed whole.
    private val personNames=Regex("(?i)\\b((?:full|first|last|real|given|family)[_-]?name|surname)(\"?\\s*[:=]\\s*)(?:\"[^\"]*\"|'[^']*'|[^\\s,;}&]+)")
    // --- phone-redact ---
    // International phone numbers identify the account owner like an e-mail
    // does when a login/server error echoes one. Only the explicit "+" form
    // is matched (contiguous 9-15 digits, or grouped), so sizes, versions
    // and episode numbers stay readable for diagnosis.
    private val phone=Regex("(?<![\\w+])\\+\\d{9,15}(?!\\d)|(?<![\\w+])\\+\\d{1,3}(?:[ .-]\\(?\\d{2,4}\\)?){2,4}(?![\\w])")
    // --- provider-token-redact ---
    // Bare provider tokens carry no key=/scheme shape, so the assignment
    // patterns above miss them when an error message echoes one verbatim
    // (e.g. a GitHub PAT or cloud key pasted into a server URL or header).
    private val providerTokens=Regex("\\b(?:gh[pousr]_[A-Za-z0-9]{36,}|github_pat_[A-Za-z0-9_]{20,}|(?:AKIA|ASIA)[0-9A-Z]{16}|AIza[0-9A-Za-z_-]{35}|xox[baprs]-[0-9A-Za-z-]{10,})\\b")
    // --- session-cookie-redact ---
    // Session/CSRF cookie pairs echoed outside a Cookie header (JSON error
    // bodies, form dumps, retry notes): the header rule above never sees
    // them and the assignment rule knows none of these key names, yet the
    // value alone is a live session. Exact key names only, so lookalikes
    // such as session_duration= or csrf_enabled= stay untouched, and the
    // value stops at ; or & so neighbouring fields survive.
    private val sessionCookies=Regex("(?i)(?<![A-Za-z0-9_-])(phpsessid|jsessionid|session_?id|asp\\.net_sessionid|connect\\.sid|csrf_?token|xsrf[-_]token|_csrf)([\"']?\\s*[:=]\\s*)(?:\"[^\"]*\"|'[^']*'|[^\\s,;}&]+)")
    // --- signed-assignment-redact ---
    // Signed-link fields outside a query string: an echoed OpenList list
    // response carries "sign":"..." / "raw_url":"https://...?sign=..." in
    // JSON or form text, which the assignment pattern above never matched
    // (sign/signature/raw_url were query-only). Key segments must be
    // separator-delimited so design=/signal=/assigned= stay untouched.
    private val signedAssignments=Regex("(?i)(?<![A-Za-z0-9])((?:[A-Za-z0-9]+[_-])*(?:sign|signature|raw[_-]?url)\"?\\s*[:=]\\s*)(?:\"[^\"]*\"|'[^']*'|[^\\s,;}&]+)")
    // --- stripe-key-redact ---
    // Stripe secret/restricted keys and webhook signing secrets
    // (Prompt 16) echoed bare in an error message match no generic
    // assignment name, and their prefixes are distinctive enough to
    // redact on their own. The publishable pk_ form is not a secret
    // and stays, short lookalikes stay, and the lookbehind keeps
    // longer identifiers that merely contain the shape.
    private val stripeKeys=Regex("(?<![0-9A-Za-z_])(?:(?:sk|rk)_(?:live|test)|whsec)_[0-9A-Za-z]{24,}(?![0-9A-Za-z])")
    // --- url-host-redact ---
    // The host of a logged URL is the user's own OpenList server (a LAN name
    // or a personal DDNS domain), so it is redacted like an IP host; the
    // scheme, port, and path stay readable for diagnosis. The optional
    // "[redacted]@" prefix keeps this working after userinfo redaction.
    private val urlHost=Regex("(?i)(https?://(?:\\[redacted\\]@)?)(?:\\[[^\\]]+\\]|[^/\\s:@?#]+)")
    // OkHttp-style connection errors name the same host without a URL:
    // Unable to resolve host "my-nas.local": ... / Failed to connect to
    // my-nas.local/192.0.2.1:5244. A bare domain elsewhere is left alone,
    // since it is indistinguishable from a filename such as episode.mkv.
    private val namedHost=Regex("(?i)(unable to resolve host\\s*\"|failed to connect to\\s+)[^/\\s\":]+")
    // --- username-redact ---
    // A labelled account name ({"username":".."}, login-name: ..) echoed by
    // a login error or settings dump identifies the user's OpenList account
    // in the diagnostic log and any export carrying it, even though the
    // password beside it is already redacted. The label must stand alone
    // before : or =, so lookalikes (user_agent=, username_count=,
    // myusername=, user_name_hint=) stay readable for diagnostics.
    private val accountNames=Regex("(?i)\\b(user[_-]?name|login[_-]?name)(\"?\\s*[:=]\\s*)(?:\"[^\"]*\"|'[^']*'|[^\\s,;}&]+)")
    // --- uuid-redact ---
    // Canonical UUIDs are stable identifiers (account/device/install/request
    // ids, and this app's own .samavod-backup-<uuid> names): they survive in
    // the log database and any later backup/export and can correlate the
    // user across logs, so redact the value wherever it appears. The
    // lookarounds keep longer hex/dash tokens (not UUIDs) untouched while
    // still matching inside file names joined by underscores.
    private val uuid=Regex("(?i)(?<![0-9a-f])[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}(?![0-9a-f-])")
    // --- wallet-address-redact ---
    // A crypto wallet address echoed by a provider or account
    // response ({"wallet_address":".."}, eth_address=..) or bare in
    // its distinctive shapes (0x + 40 hex, bc1 bech32) is a durable
    // financial identifier: it links any exported log to the user's
    // funds and transaction history, so it belongs in neither the
    // diagnostic log nor any export carrying it. The label must
    // stand alone before : or =, and a 64-hex transaction hash is
    // not an address, so lookalikes (wallet=, my_wallet_address=, a
    // bare address=, short 0x/bc1 fragments, tx hashes) stay
    // readable for diagnosis.
    private val walletAddresses=Regex("(?i)\\b(wallet[_-]?address|btc[_-]?address|bitcoin[_-]?address|eth[_-]?address|ethereum[_-]?address|crypto[_-]?address)(\"?\\s*[:=]\\s*)(?:\"[^\"]*\"|'[^']*'|[^\\s,;}&]+)")
    private val bareWalletAddresses=Regex("(?i)(?<![0-9a-z])(?:0x[0-9a-f]{40}(?![0-9a-f])|bc1[qpzry9x8gf2tvdw0s3jn54khce6mua7l]{11,71}(?![0-9a-z]))")
    private var appContext:Context?=null
    fun init(c:Context){appContext=c.applicationContext;db=ScanDatabase(c.applicationContext)}
    fun info(action:String,detail:String){
        // Item 138 consumer: diagnostic-logging off stops recording new
        // events at the single write point, not only at backup export.
        val ctx=appContext
        if(ctx!=null&&!SettingsRepository(ctx).read().diagnosticLoggingEnabled)return
        try{db?.operation(redact(action),redact(detail))}catch(_:Exception){}
    }
    fun error(action:String,e:Throwable){info("ERROR:$action",e.message?:e.javaClass.simpleName)}
    fun redact(value:String):String{
        // Fast path (redact-fastpath, re-derived for the current main
        // pipeline): hasRedactionTrigger is a strict superset of every
        // pattern below, so with no trigger no pattern can match and the
        // value is returned unchanged, skipping all 44 regex passes
        // (run twice per log line, for the action and the detail). Any
        // trigger -- including false positives such as "author" or a
        // hex-looking file name -- runs the exact pipeline below, in the
        // exact order, so no output can change. Keyword stems cover whole
        // families: auth (authorization/auth-code), pass (password/passwd/
        // passphrase/passcode), sign (signature), sess (phpsessid/
        // jsessionid/session_id/asp.net_sessionid), name (username/
        // login_name/full_name/surname and the Digest username), licen
        // (license/licence), url (raw_url), host/connect (named-host
        // errors), address (every *_address wallet label), private (PEM
        // blocks and private_key), code (query/fragment code=), card
        // (id_card), and the provider prefixes (gh*/github_pat,
        // AKIA/ASIA/ABIA/ACCA, AIza, xox, sk_/rk_/whsec, sk-proj/sk-ant,
        // glpat/gldt/glsoat, npm_, 0x/bc1 wallets, eyJ JWTs, 2fa).
        // Keyword-less families are covered by character features in the
        // same scan: '@' (e-mail), '+'digit (phone), '://' (userinfo/URL
        // host), '::' or 5+ colons (IPv6/MAC), digit.digit (IPv4/geo
        // pair/IPv4-mapped IPv6), hex4.hex4 (dotted MAC), hex-hex
        // (UUID/hyphen MAC), 13+ digits (card candidate) and
        // letter-letter-digit-digit (IBAN head).
        if(!hasRedactionTrigger(value))return value
        var s=value
        s=pemPrivateKeyTruncated.replace(pemPrivateKey.replace(s,"[redacted]"),"[redacted]")
        s=redactIbans(s)
        s=digestHeader.replace(s){"${it.groupValues[1]} [redacted]"}
        s=compoundSecrets.replace(s){"${it.groupValues[1]}${it.groupValues[2]}[redacted]"}
        s=sessionCookies.replace(s){"${it.groupValues[1]}${it.groupValues[2]}[redacted]"}
        s=signedAssignments.replace(s){"${it.groupValues[1]}[redacted]"}
        s=queryAuthCode.replace(oneTimeCodes.replace(s){"${it.groupValues[1]}[redacted]"}){"${it.groupValues[1]}[redacted]"}
        s=providerTokens.replace(s,"[redacted]")
        s=macAddress.replace(s,"[redacted]")
        s=querySecrets.replace(s){"${it.groupValues[1]}[redacted]"}
        s=secrets.replace(s){"${it.groupValues[1]}${it.groupValues[2]}[redacted]"}
        s=cookieHeader.replace(s){"${it.groupValues[1]}${it.groupValues[2]}[redacted]"}
        s=userinfo.replace(s){"${it.groupValues[1]}[redacted]@"}
        s=namedHost.replace(urlHost.replace(s){"${it.groupValues[1]}[redacted]"}){"${it.groupValues[1]}[redacted]"}
        s=ipv4Address.replace(ipv6Address.replace(s,"[redacted]"),"[redacted]")
        s=awsKeyId.replace(awsNamed.replace(s){"${it.groupValues[1]}${it.groupValues[2]}[redacted]"},"[redacted]")
        s=birthDates.replace(s){"${it.groupValues[1]}${it.groupValues[2]}[redacted]"}
        s=deviceIds.replace(s){"${it.groupValues[1]}${it.groupValues[2]}[redacted]"}
        s=identityDocuments.replace(s){"${it.groupValues[1]}${it.groupValues[2]}[redacted]"}
        s=licenseKeys.replace(s){"${it.groupValues[1]}${it.groupValues[2]}[redacted]"}
        s=personNames.replace(s){"${it.groupValues[1]}${it.groupValues[2]}[redacted]"}
        s=accountNames.replace(s){"${it.groupValues[1]}${it.groupValues[2]}[redacted]"}
        s=namedLongitude.replace(namedLatitude.replace(s){"${it.groupValues[1]}${it.groupValues[2]}[redacted]"}){"${it.groupValues[1]}${it.groupValues[2]}[redacted]"}
        s=walletAddresses.replace(s){"${it.groupValues[1]}${it.groupValues[2]}[redacted]"}
        s=basicCredential.replace(s){"${it.groupValues[1]} [redacted]"}
        s=digestParams.replace(s){"${it.groupValues[1]}${it.groupValues[2]}\"[redacted]\""}
        s=email.replace(s){"[redacted]@${it.groupValues[1]}"}
        s=cardCandidate.replace(s){if(isCardNumber(it.value))"[redacted]" else it.value}
        s=aiProviderKeys.replace(s,"[redacted]")
        s=gitlabNpmTokens.replace(s,"[redacted]")
        s=stripeKeys.replace(s,"[redacted]")
        s=bareJwt.replace(s){"[redacted]"}
        s=geoCoordinates.replace(s,"[redacted]")
        s=phone.replace(s){"[redacted-phone]"}
        s=uuid.replace(s,"[redacted]")
        s=bareWalletAddresses.replace(s){"[redacted]"}
        return s
    }
    /** One allocation-free scan for a redaction trigger, case-insensitive. See redact(). */
    internal fun hasRedactionTrigger(value:String):Boolean{
        var i=0
        var colonCount=0
        var digitCount=0
        while(i<value.length){
            val c=value[i]
            when{
                c=='@'->return true
                c=='+'->if(i+1<value.length&&value[i+1].isDigit())return true
                c==':'->{
                    if(i+2<value.length&&value[i+1]=='/'&&value[i+2]=='/')return true
                    if(i+1<value.length&&value[i+1]==':')return true
                    colonCount++
                    if(colonCount>=5)return true
                }
                c=='.'->if(isDigitDotDigit(value,i)||isDottedMacBoundary(value,i))return true
                c=='-'->if(i>0&&i+1<value.length&&isHexDigit(value[i-1])&&isHexDigit(value[i+1]))return true
                c.isDigit()->{
                    digitCount++
                    if(digitCount>=13)return true
                    if(c=='0'&&i+1<value.length&&(value[i+1]=='x'||value[i+1]=='X'))return true
                    if(c=='2'&&matchesAt(value,i,"2fa"))return true
                }
            }
            if(c.isLetter()&&i+3<value.length&&value[i+1].isLetter()&&value[i+2].isDigit()&&value[i+3].isDigit())return true
            when(c.lowercaseChar()){
                'a'->if(matchesAt(value,i,"auth")||matchesAt(value,i,"api")||matchesAt(value,i,"address")||matchesAt(value,i,"activation")||matchesAt(value,i,"advertising")||matchesAt(value,i,"android")||matchesAt(value,i,"aws")||matchesAt(value,i,"akia")||matchesAt(value,i,"asia")||matchesAt(value,i,"abia")||matchesAt(value,i,"acca")||matchesAt(value,i,"aiza"))return true
                'b'->if(matchesAt(value,i,"basic")||matchesAt(value,i,"bearer")||matchesAt(value,i,"birth")||matchesAt(value,i,"bc1"))return true
                'c'->if(matchesAt(value,i,"cookie")||matchesAt(value,i,"credential")||matchesAt(value,i,"connect")||matchesAt(value,i,"csrf")||matchesAt(value,i,"code")||matchesAt(value,i,"card"))return true
                'd'->if(matchesAt(value,i,"digest")||matchesAt(value,i,"device")||matchesAt(value,i,"dob"))return true
                'e'->if(matchesAt(value,i,"eyj"))return true
                'g'->if(matchesAt(value,i,"github")||matchesAt(value,i,"ghp_")||matchesAt(value,i,"gho_")||matchesAt(value,i,"ghu_")||matchesAt(value,i,"ghs_")||matchesAt(value,i,"ghr_")||matchesAt(value,i,"glpat")||matchesAt(value,i,"gldt")||matchesAt(value,i,"glsoat"))return true
                'h'->if(matchesAt(value,i,"host"))return true
                'i'->if(matchesAt(value,i,"imei")||matchesAt(value,i,"imsi")||matchesAt(value,i,"identity")||matchesAt(value,i,"iccid"))return true
                'l'->if(matchesAt(value,i,"licen")||matchesAt(value,i,"lat")||matchesAt(value,i,"lng")||matchesAt(value,i,"lon"))return true
                'm'->if(matchesAt(value,i,"mfa")||matchesAt(value,i,"meid"))return true
                'n'->if(matchesAt(value,i,"name")||matchesAt(value,i,"nonce")||matchesAt(value,i,"national")||matchesAt(value,i,"npm_"))return true
                'o'->if(matchesAt(value,i,"one")||matchesAt(value,i,"otp")||matchesAt(value,i,"opaque"))return true
                'p'->if(matchesAt(value,i,"pass")||matchesAt(value,i,"private")||matchesAt(value,i,"passport")||matchesAt(value,i,"product"))return true
                'r'->if(matchesAt(value,i,"response")||matchesAt(value,i,"rk_"))return true
                's'->if(matchesAt(value,i,"secret")||matchesAt(value,i,"sign")||matchesAt(value,i,"sess")||matchesAt(value,i,"security")||matchesAt(value,i,"serial")||matchesAt(value,i,"subscription")||matchesAt(value,i,"sk_")||matchesAt(value,i,"sk-"))return true
                't'->if(matchesAt(value,i,"token"))return true
                'u'->if(matchesAt(value,i,"url"))return true
                'v'->if(matchesAt(value,i,"verification"))return true
                'w'->if(matchesAt(value,i,"whsec"))return true
                'x'->if(matchesAt(value,i,"xsrf")||matchesAt(value,i,"xox"))return true
            }
            i++
        }
        return false
    }
    private fun matchesAt(value:String,start:Int,keyword:String):Boolean{
        if(start+keyword.length>value.length)return false
        for(j in keyword.indices)if(value[start+j].lowercaseChar()!=keyword[j])return false
        return true
    }
    private fun isHexDigit(c:Char):Boolean=c in '0'..'9'||c in 'a'..'f'||c in 'A'..'F'
    private fun isDigitDotDigit(value:String,i:Int):Boolean=
        i>0&&i+1<value.length&&value[i-1].isDigit()&&value[i+1].isDigit()
    private fun isDottedMacBoundary(value:String,i:Int):Boolean{
        if(i<4||i+4>=value.length)return false
        for(j in i-4 until i)if(!isHexDigit(value[j]))return false
        for(j in i+1..i+4)if(!isHexDigit(value[j]))return false
        return true
    }
    fun entries()=db?.logs().orEmpty()
    fun clear(){db?.clearLogs()}
}
