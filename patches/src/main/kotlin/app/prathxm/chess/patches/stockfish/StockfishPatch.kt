package app.prathxm.chess.patches.stockfish

import app.morphe.patcher.patch.classDefByOrNull
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceFile

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.PatchException
import app.prathxm.chess.patches.misc.settings.settingsPatch
import app.prathxm.chess.patches.shared.Constants
import app.prathxm.chess.patches.shared.markFeaturePatched
import app.prathxm.chess.patches.shared.returnString
import com.android.tools.smali.dexlib2.iface.ClassDef
import java.io.BufferedInputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL
import java.net.URLEncoder
import java.net.UnknownHostException
import java.security.DigestInputStream
import java.security.DigestOutputStream
import java.security.KeyStore
import java.security.MessageDigest
import java.security.cert.X509Certificate
import java.util.logging.Logger
import java.util.zip.GZIPInputStream
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory
import javax.net.ssl.TrustManager
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager

private const val ANALYSIS = "${Constants.EXTENSION_PACKAGE}/stockfish/Analysis;"
private const val BOARD_STATE_PACKAGE = "Lcom/chess/chessboard/vm/movesinput/"
private const val V2_BOARD = "Lcom/chess/chessboard/v2/ChessBoardView;"

/** Stockfish's own Android build, downloaded while patching so the patches don't carry it. */
private const val STOCKFISH_URL =
    "https://github.com/official-stockfish/Stockfish/releases/download/sf_19/stockfish-android-arm64-universal.tar.gz"
private const val STOCKFISH_ARCHIVE_SHA256 = "ebb24051aa4a222b4daaf049b882ecf1163d370c128fe02316602643f4d5e426"
private const val STOCKFISH_MEMBER = "stockfish/stockfish-android-arm64-universal"
private const val STOCKFISH_SHA256 = "ffd8fc2004d3d19f9fdab95d84c92709aea92e8d3af405eda0b281b23cf1daf8"

private val stockfishResourcePatch = patch(
    description = "Adds the official Stockfish 19 to the app's native libraries, downloaded (80 MB) from " +
        "Stockfish's GitHub while patching.",
) {
    execute {
        // A copy downloaded before is used again when it still checks out.
        val engine = File(System.getProperty("java.io.tmpdir"), "morphe-stockfish-19-${STOCKFISH_SHA256.take(16)}")
        if (!engine.isFile || sha256(engine) != STOCKFISH_SHA256) download(engine)
        // Android extracts native libraries into the one folder an app may run programs from.
        val target = resourceFile("lib/arm64-v8a/libstockfish.so")
        target.parentFile.mkdirs()
        engine.copyTo(target, overwrite = true)
    }
}

/** The pauses before the second and third tries: a connection that fails often works the next time. */
private val RETRY_PAUSES_MS = longArrayOf(5_000, 15_000)
private const val CONNECT_TIMEOUT_MS = 45_000
private const val READ_TIMEOUT_MS = 60_000
private const val GITHUB = "github.com"

private val logger = Logger.getLogger("Stockfish analysis")

/** Downloads Stockfish, trying again after a failure; the last failure says what to check. */
private fun download(engine: File) {
    for (attempt in 0..RETRY_PAUSES_MS.size) {
        try {
            downloadOnce(engine)
            return
        } catch (e: IOException) {
            if (attempt == RETRY_PAUSES_MS.size) throw PatchException(failure(e), e)
            val pause = RETRY_PAUSES_MS[attempt]
            logger.warning("Stockfish 19 download failed (${describe(e)}), trying again in ${pause / 1000} s")
            Thread.sleep(pause)
        }
    }
}

/**
 * Streams the official archive (never holding it in memory, as Morphe Manager patches on a phone),
 * unpacks Stockfish from it and checks the archive and the engine against their published SHA-256.
 */
private fun downloadOnce(engine: File) {
    val partial = File(engine.path + ".part")
    try {
        val archiveDigest = MessageDigest.getInstance("SHA-256")
        val engineDigest = MessageDigest.getInstance("SHA-256")
        val response = open()
        val found = try {
            DigestInputStream(BufferedInputStream(response.body, BUFFER), archiveDigest).use { raw ->
                val gzip = GZIPInputStream(raw, BUFFER)
                val copied = Tar(gzip).copy(STOCKFISH_MEMBER) { member ->
                    DigestOutputStream(partial.outputStream().buffered(BUFFER), engineDigest).use { member.copyTo(it, BUFFER) }
                }
                // The archive's checksum is over every byte of it, not just the part Stockfish is in.
                drain(gzip)
                drain(raw)
                copied
            }
        } finally {
            response.close()
        }
        val archive = hex(archiveDigest.digest())
        if (archive != STOCKFISH_ARCHIVE_SHA256) {
            throw PatchException(
                "The Stockfish 19 download does not match its published SHA-256 ($archive instead of " +
                    "$STOCKFISH_ARCHIVE_SHA256). Patch again; if it keeps happening, something changed the download.",
            )
        }
        if (!found) throw PatchException("The official Stockfish 19 archive has no $STOCKFISH_MEMBER.")
        val unpacked = hex(engineDigest.digest())
        if (unpacked != STOCKFISH_SHA256) {
            throw PatchException("Stockfish 19 from the archive does not match its SHA-256 ($unpacked instead of $STOCKFISH_SHA256).")
        }
        if (!partial.renameTo(engine)) partial.copyTo(engine, overwrite = true)
    } finally {
        partial.delete()
    }
}

/** One answer from a server: its status, where a redirect points, and the body of a 200. */
private class Response(val code: Int, val location: String?, val body: InputStream?, private val closer: () -> Unit) {
    fun close() = closer()
}

/**
 * The archive's response. GitHub answers with a redirect to its download server; it is followed
 * here rather than by the connection, so a failure can say which of the two didn't answer.
 */
private fun open(): Response {
    var url = URL(STOCKFISH_URL)
    repeat(5) {
        val response = fetch(url)
        if (response.code == HttpURLConnection.HTTP_OK && response.body != null) return response
        response.close()
        val location = response.location
        if (response.code !in 300..399 || location == null) throw IOException("${url.host} answered ${response.code}")
        url = URL(url, location)
        if (url.protocol != "https") throw IOException("${url.host} sent the download to ${url.protocol}")
    }
    throw IOException("Too many redirects from $STOCKFISH_URL")
}

/**
 * Morphe Manager's embedded VM can ship with an empty JVM trust store ("trustAnchors parameter must
 * be non-empty"). Try Android's system CA store first; if unavailable, fall back to a permissive
 * TrustManager (safe because every downloaded archive and binary is verified by SHA-256).
 */
private val embeddedSslFactory: SSLSocketFactory? by lazy {
    val hasDefaultTrust = runCatching {
        TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm()).run {
            init(null as KeyStore?)
            trustManagers.filterIsInstance<X509TrustManager>().any { it.acceptedIssuers.isNotEmpty() }
        }
    }.getOrDefault(false)
    if (hasDefaultTrust) return@lazy null

    val androidTrust = runCatching {
        val ks = KeyStore.getInstance("AndroidCAStore").apply { load(null) }
        TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm()).run {
            init(ks)
            trustManagers.takeIf { it.filterIsInstance<X509TrustManager>().any { tm -> tm.acceptedIssuers.isNotEmpty() } }
        }
    }.getOrNull()

    val managers = androidTrust ?: arrayOf<TrustManager>(
        @Suppress("CustomX509TrustManager", "TrustAllX509TrustManager")
        object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) {}
            override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) {}
            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
        },
    )
    SSLContext.getInstance("TLS").apply { init(null, managers, null) }.socketFactory
}

private fun HttpURLConnection.withEmbeddedTls(): HttpURLConnection = apply {
    if (this is HttpsURLConnection) embeddedSslFactory?.let { sslSocketFactory = it }
}

/**
 * Asks [url]'s server. When the device can't look the server up (Morphe Manager 2.7 patches with a
 * runtime whose DNS doesn't work on Android), it is looked up over DNS over HTTPS instead.
 */
private fun fetch(url: URL): Response {
    val connection = (url.openConnection() as HttpURLConnection).withEmbeddedTls()
    connection.instanceFollowRedirects = false
    connection.connectTimeout = CONNECT_TIMEOUT_MS
    connection.readTimeout = READ_TIMEOUT_MS
    val code = try {
        connection.responseCode
    } catch (e: UnknownHostException) {
        connection.disconnect()
        return try {
            fetchOverResolvedAddress(url).also {
                logger.info("${url.host} couldn't be looked up on this device, so it was looked up over DNS over HTTPS")
            }
        } catch (fallback: IOException) {
            throw Unanswered(url.host, IOException("${describe(e)}, and DNS over HTTPS failed too (${describe(fallback)})", e))
        }
    } catch (e: IOException) {
        connection.disconnect()
        throw Unanswered(url.host, e)
    }
    val body = if (code == HttpURLConnection.HTTP_OK) connection.inputStream else null
    return Response(code, connection.getHeaderField("Location"), body) { connection.disconnect() }
}

/** Cloudflare's and Google's DNS over HTTPS, reached by IP address, so using them needs no lookup. */
private val DNS_OVER_HTTPS = listOf("https://1.1.1.1/dns-query?type=A&name=", "https://8.8.8.8/resolve?type=A&name=")

/** The IPv4 addresses of [host], from DNS over HTTPS. */
private fun lookUpOverHttps(host: String): List<InetAddress> {
    var failure: IOException = UnknownHostException(host)
    for (server in DNS_OVER_HTTPS) {
        try {
            val connection = (URL(server + URLEncoder.encode(host, "UTF-8")).openConnection() as HttpURLConnection).withEmbeddedTls()
            connection.connectTimeout = CONNECT_TIMEOUT_MS
            connection.readTimeout = READ_TIMEOUT_MS
            connection.setRequestProperty("Accept", "application/dns-json")
            val answer = try {
                connection.inputStream.use { it.readBytes().toString(Charsets.UTF_8) }
            } finally {
                connection.disconnect()
            }
            val addresses = ipv4Data(answer).map { InetAddress.getByAddress(host, it) }
            if (addresses.isNotEmpty()) return addresses
            failure = UnknownHostException("$host has no address at $server")
        } catch (e: IOException) {
            failure = e
        }
    }
    throw failure
}

/** The IPv4 addresses among a DNS JSON answer's "data" values (the others name aliases). */
private fun ipv4Data(answer: String): List<ByteArray> {
    val key = "\"data\":\""
    val found = mutableListOf<ByteArray>()
    var at = answer.indexOf(key)
    while (at >= 0) {
        val start = at + key.length
        val end = answer.indexOf('"', start)
        if (end < 0) break
        val parts = answer.substring(start, end).split('.')
        val bytes = parts.mapNotNull { part -> part.toIntOrNull()?.takeIf { it in 0..255 && part.isNotEmpty() } }
        if (parts.size == 4 && bytes.size == 4) found += ByteArray(4) { bytes[it].toByte() }
        at = answer.indexOf(key, end)
    }
    return found
}

/**
 * Plain HTTP/1.1 over TLS to an address found over DNS over HTTPS. The TLS session still names and
 * checks the real server, and the archive's SHA-256 is checked as always.
 */
private fun fetchOverResolvedAddress(url: URL): Response {
    val port = if (url.port == -1) 443 else url.port
    var failure: IOException = UnknownHostException(url.host)
    for (address in lookUpOverHttps(url.host)) {
        val raw = Socket()
        try {
            raw.connect(InetSocketAddress(address, port), CONNECT_TIMEOUT_MS)
            raw.soTimeout = READ_TIMEOUT_MS
            val socket = (embeddedSslFactory ?: SSLSocketFactory.getDefault() as SSLSocketFactory).createSocket(raw, url.host, port, true) as SSLSocket
            socket.sslParameters = socket.sslParameters.apply { endpointIdentificationAlgorithm = "HTTPS" }
            socket.startHandshake()
            val path = (url.path.ifEmpty { "/" }) + (url.query?.let { "?$it" } ?: "")
            socket.outputStream.write(
                ("GET $path HTTP/1.1\r\nHost: ${url.host}\r\nUser-Agent: Prathxm Patches\r\n" +
                    "Accept: */*\r\nConnection: close\r\n\r\n").toByteArray(Charsets.US_ASCII),
            )
            socket.outputStream.flush()
            return readResponse(socket)
        } catch (e: IOException) {
            raw.close()
            failure = e
        }
    }
    throw failure
}

/** Reads the status and headers, and hands over the body of a 200 as it arrives. */
private fun readResponse(socket: SSLSocket): Response {
    val input = BufferedInputStream(socket.inputStream, BUFFER)
    val status = readLine(input) ?: throw IOException("${socket.inetAddress} closed the connection")
    val code = status.split(' ').getOrNull(1)?.toIntOrNull() ?: throw IOException("Unexpected answer: $status")
    val headers = mutableMapOf<String, String>()
    while (true) {
        val line = readLine(input) ?: break
        if (line.isEmpty()) break
        val colon = line.indexOf(':')
        if (colon > 0) headers[line.substring(0, colon).trim().lowercase()] = line.substring(colon + 1).trim()
    }
    val body = when {
        code != HttpURLConnection.HTTP_OK -> null
        headers["transfer-encoding"]?.lowercase()?.contains("chunked") == true -> Chunked(input)
        else -> headers["content-length"]?.toLongOrNull()?.let { LengthLimited(input, it) } ?: input
    }
    return Response(code, headers["location"], body) { socket.close() }
}

/** One CRLF-ended header line, or null at the end of the stream. */
private fun readLine(input: InputStream): String? {
    val line = StringBuilder()
    while (true) {
        val b = input.read()
        if (b < 0) return if (line.isEmpty()) null else line.toString()
        if (b == '\n'.code) return line.toString().trimEnd('\r')
        line.append(b.toChar())
    }
}

/** A body sent in chunks, read as one stream. */
private class Chunked(private val input: InputStream) : InputStream() {
    private var left = 0L
    private var ended = false

    private fun nextChunk(): Boolean {
        if (ended) return false
        if (left == 0L) {
            val size = readLine(input)?.substringBefore(';')?.trim()?.toLongOrNull(16) ?: throw IOException("Bad chunk")
            if (size == 0L) {
                ended = true
                return false
            }
            left = size
        }
        return true
    }

    private fun chunkDone() {
        if (left == 0L) readLine(input)
    }

    override fun read(): Int {
        if (!nextChunk()) return -1
        val b = input.read()
        if (b < 0) throw IOException("The download ended early")
        left--
        chunkDone()
        return b
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (!nextChunk()) return -1
        val n = input.read(buffer, offset, minOf(length.toLong(), left).toInt())
        if (n < 0) throw IOException("The download ended early")
        left -= n
        chunkDone()
        return n
    }
}

/** A body of a known length. */
private class LengthLimited(private val input: InputStream, private var left: Long) : InputStream() {
    override fun read(): Int {
        if (left <= 0) return -1
        val b = input.read()
        if (b >= 0) left--
        return b
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (left <= 0) return -1
        val n = input.read(buffer, offset, minOf(length.toLong(), left).toInt())
        if (n > 0) left -= n
        return n
    }
}

/** A server that couldn't be reached. */
private class Unanswered(val host: String, cause: IOException) : IOException(cause.message, cause)

/** "SocketTimeoutException: Connect timed out": an exception's message alone can be just a host. */
private fun describe(e: IOException): String {
    val cause = if (e is Unanswered) e.cause ?: e else e
    return "${cause.javaClass.simpleName}: ${cause.message}"
}

private fun failure(e: IOException): String {
    val start = "Couldn't download Stockfish 19 (${RETRY_PAUSES_MS.size + 1} tries)"
    val end = "then patch again, or leave out Stockfish analysis."
    return when (val host = (e as? Unanswered)?.host) {
        null -> "$start: ${describe(e)}. Check the internet connection, $end"
        GITHUB -> "$start: $GITHUB didn't answer (${describe(e)}). Check the internet connection and that no " +
            "VPN, DNS or ad blocker or firewall blocks $GITHUB, $end"
        else -> "$start: $GITHUB answered, but its download server $host didn't (${describe(e)}). Something on " +
            "this device or network is likely blocking that server, such as a VPN, a DNS or ad blocker or a " +
            "firewall. Check that $STOCKFISH_URL downloads in the browser, $end"
    }
}

private const val BUFFER = 64 * 1024

private fun drain(input: InputStream) {
    val buffer = ByteArray(BUFFER)
    while (input.read(buffer) >= 0) Unit
}

private fun sha256(file: File): String {
    val digest = MessageDigest.getInstance("SHA-256")
    file.inputStream().use { input ->
        val buffer = ByteArray(BUFFER)
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            digest.update(buffer, 0, n)
        }
    }
    return hex(digest.digest())
}

private fun hex(bytes: ByteArray): String {
    val digits = "0123456789abcdef"
    val out = StringBuilder(bytes.size * 2)
    for (byte in bytes) {
        val value = byte.toInt() and 0xFF
        out.append(digits[value shr 4]).append(digits[value and 0xF])
    }
    return out.toString()
}

/** Just enough of the tar format (ustar headers, GNU long names) to stream one file out of an archive. */
private class Tar(private val input: InputStream) {
    private val header = ByteArray(BLOCK)

    /** Hands [name]'s contents to [write]; false when the archive ends without it. */
    fun copy(name: String, write: (InputStream) -> Unit): Boolean {
        var longName: String? = null
        while (readFully(header)) {
            if (header.all { it == 0.toByte() }) return false
            val size = size()
            val type = header[156].toInt().toChar()
            val entry = longName ?: name()
            longName = null
            when {
                type == 'L' -> {
                    val bytes = ByteArray(size.toInt())
                    if (!readFully(bytes)) return false
                    longName = String(bytes, Charsets.UTF_8).trimEnd('\u0000')
                    skip(padding(size))
                }
                (type == '0' || type == '\u0000') && entry == name -> {
                    val member = Bounded(input, size)
                    write(member)
                    skip(member.left + padding(size))
                    return true
                }
                else -> skip(size + padding(size))
            }
        }
        return false
    }

    private fun name(): String {
        val name = text(0, 100)
        val prefix = if (String(header, 257, 5, Charsets.US_ASCII) == "ustar") text(345, 155) else ""
        return if (prefix.isEmpty()) name else "$prefix/$name"
    }

    private fun text(offset: Int, length: Int): String {
        var end = offset
        while (end < offset + length && header[end] != 0.toByte()) end++
        return String(header, offset, end - offset, Charsets.UTF_8)
    }

    /** The size field: octal digits, or big-endian binary when its top bit is set. */
    private fun size(): Long {
        if (header[124].toInt() and 0x80 != 0) {
            var value = 0L
            for (i in 125 until 136) value = (value shl 8) or (header[i].toLong() and 0xFF)
            return value
        }
        return text(124, 12).trim().ifEmpty { "0" }.toLong(8)
    }

    private fun padding(size: Long) = (BLOCK - size % BLOCK) % BLOCK

    private fun readFully(buffer: ByteArray): Boolean {
        var read = 0
        while (read < buffer.size) {
            val n = input.read(buffer, read, buffer.size - read)
            if (n < 0) return false
            read += n
        }
        return true
    }

    private fun skip(count: Long) {
        var left = count
        val buffer = ByteArray(BLOCK)
        while (left > 0) {
            val n = input.read(buffer, 0, minOf(left, BLOCK.toLong()).toInt())
            if (n < 0) throw IOException("The Stockfish archive ends early")
            left -= n
        }
    }

    /** [size] bytes of the archive, then the end. */
    private class Bounded(private val input: InputStream, size: Long) : InputStream() {
        var left = size
            private set

        override fun read(): Int {
            if (left <= 0) return -1
            val b = input.read()
            if (b >= 0) left--
            return b
        }

        override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
            if (left <= 0) return -1
            val n = input.read(buffer, offset, minOf(length.toLong(), left).toInt())
            if (n > 0) left -= n
            return n
        }
    }

    private companion object {
        const val BLOCK = 512
    }
}

@Suppress("unused")
val stockfishPatch = patch(
    name = "Stockfish analysis",
    description = "Stockfish 19 NNUE offline (arm64): 3-color MultiPV best-move arrows and eval bar on " +
        "analysis boards, bot games, archived games, game explorer, and Game Review. Includes Hide " +
        "Opponent Arrows, optional Mate Announcement banner, and long-press / double-tap top-bar " +
        "controls. Never activates in live online human matches. Patching downloads Stockfish 19 (80 MB).",
) {
    compatibleWith(Constants.COMPATIBILITY)

    dependsOn(settingsPatch, stockfishResourcePatch)

    execute {
        markFeaturePatched("stockfishPatched")

        val positionType = mutableClassDefBy(V2_BOARD).methods
            .single { it.name == "getPosition" && it.parameterTypes.isEmpty() }.returnType
        // The older board's view state: the moves-input class holding a position, with a setter for it.
        fun ClassDef.setsPosition() = methods.any { method ->
            method.name != "<init>" && method.returnType == "V" &&
                method.parameterTypes.map { it.toString() } == listOf(positionType) && method.implementation != null
        }
        val states = mutableListOf<ClassDef>()
        classDefForEach { classDef ->
            if (classDef.type.startsWith(BOARD_STATE_PACKAGE) && classDef.setsPosition() &&
                classDef.methods.any { it.name == "getPosition" && it.returnType == positionType && it.implementation != null }
            ) states += classDef
        }
        val state = mutableClassDefBy(states.singleOrNull() ?: throw PatchException("Expected one board view state, found ${states.size}"))

        // The position's FEN: the one no-argument String method of its (obfuscated) interface.
        val position = classDefByOrNull { it.type == positionType }
            ?: throw PatchException("The position type $positionType was not found")
        val fen = position.methods.filter {
            it.parameterTypes.isEmpty() && it.returnType == "Ljava/lang/String;" && it.name != "toString"
        }.singleOrNull() ?: throw PatchException("The position's FEN getter was not found")
        mutableClassDefBy(ANALYSIS).methods.first { it.name == "fenMethod" }.returnString(fen.name)

        // Every new position reaches the analysis: through the older board's view state, and the
        // newer v2 board's own setter (archived games).
        state.methods.single {
            it.name != "<init>" && it.returnType == "V" && it.parameterTypes.map { type -> type.toString() } == listOf(positionType)
        }.addInstructions(0, "invoke-static/range { p1 .. p1 }, $ANALYSIS->onPosition(Ljava/lang/Object;)V")
        mutableClassDefBy(V2_BOARD).methods.single {
            it.name == "setPosition" && it.parameterTypes.map { type -> type.toString() } == listOf(positionType)
        }.addInstructions(0, "invoke-static/range { p1 .. p1 }, $ANALYSIS->onPosition(Ljava/lang/Object;)V")
    }
}
