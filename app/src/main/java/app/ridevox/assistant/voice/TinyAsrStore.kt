package app.ridevox.assistant.voice

import android.content.Context
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.zip.GZIPInputStream

/** Downloads, verifies, and stores TinyASR packs in app-private storage. */
object TinyAsrStore {
    fun root(ctx: Context): File = File(ctx.filesDir, "tinyasr").apply { mkdirs() }

    fun packFile(ctx: Context, pack: TinyAsrPack): File = File(root(ctx), "${pack.id}.tzf")

    fun vadFile(ctx: Context): File = File(root(ctx), "silero_vad.onnx")

    fun filesReady(ctx: Context, packId: String): Boolean {
        val pack = TinyAsrPacks.byId(packId)
        val marker = File(root(ctx), "${pack.id}.verified")
        return marker.isFile && packFile(ctx, pack).isFile && vadFile(ctx).isFile
    }

    fun isInstalled(ctx: Context, packId: String): Boolean =
        filesReady(ctx, packId) && TinyAsrNative.available

    fun deletePack(ctx: Context, packId: String) {
        val pack = TinyAsrPacks.byId(packId)
        packFile(ctx, pack).delete()
        File(root(ctx), "${pack.id}.verified").delete()
    }

    fun download(
        ctx: Context,
        http: OkHttpClient,
        packId: String,
        onProgress: (downloadedBytes: Long, totalBytes: Long, label: String) -> Unit,
    ): Result<File> = runCatching {
        val pack = TinyAsrPacks.byId(packId)
        val dir = root(ctx)
        val total = pack.gzipBytes + TinyAsrPacks.VAD_BYTES
        var done = 0L
        if (!vadReady(ctx)) {
            downloadGzip(
                http = http,
                url = TinyAsrPacks.url(TinyAsrPacks.VAD_FILE),
                gzipBytes = TinyAsrPacks.VAD_BYTES,
                sha256 = TinyAsrPacks.VAD_SHA256,
                dest = vadFile(ctx),
                label = "Silero VAD",
                onProgress = { written, label -> onProgress(done + written, total, label) },
            )
        }
        done += TinyAsrPacks.VAD_BYTES
        onProgress(done, total, "Verified Silero VAD")
        downloadGzip(
            http = http,
            url = TinyAsrPacks.url(pack.fileName),
            gzipBytes = pack.gzipBytes,
            sha256 = pack.gzipSha256,
            dest = packFile(ctx, pack),
            label = pack.label,
            onProgress = { written, label -> onProgress(done + written, total, label) },
        )
        File(dir, "${pack.id}.verified").writeText(pack.gzipSha256)
        onProgress(total, total, "${pack.label} ready.")
        packFile(ctx, pack)
    }

    private fun vadReady(ctx: Context): Boolean {
        val vad = vadFile(ctx)
        return vad.isFile && vad.length() > 0L
    }

    private fun downloadGzip(
        http: OkHttpClient,
        url: String,
        gzipBytes: Long,
        sha256: String,
        dest: File,
        label: String,
        onProgress: (written: Long, label: String) -> Unit,
    ) {
        val part = File(dest.parentFile, dest.name + ".gz.part")
        val client = http.newBuilder()
            .followRedirects(true)
            .followSslRedirects(true)
            .readTimeout(5, java.util.concurrent.TimeUnit.MINUTES)
            .build()
        val req = Request.Builder().url(url).get().header("User-Agent", "Ridevox/0.1.1").build()
        client.newCall(req).execute().use { resp ->
            if (resp.code !in 200..299) error("Download failed for $label: HTTP ${resp.code}")
            val body = resp.body ?: error("Empty response for $label")
            val buf = ByteArray(64 * 1024)
            var written = 0L
            var last = 0L
            body.byteStream().use { input ->
                FileOutputStream(part).use { out ->
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        written += n
                        val now = System.currentTimeMillis()
                        if (now - last > 200) {
                            last = now
                            onProgress(written, "Downloading $label…")
                        }
                    }
                }
            }
        }
        val gotBytes = part.length()
        if (gotBytes != gzipBytes) {
            part.delete()
            error("Size mismatch for $label: got $gotBytes, expected $gzipBytes")
        }
        onProgress(gzipBytes, "Verifying SHA-256 for $label…")
        val got = LocalModelManager.sha256File(part)
        if (!got.equals(sha256, ignoreCase = true)) {
            part.delete()
            error("SHA-256 mismatch for $label")
        }
        val tmp = File(dest.parentFile, dest.name + ".tmp")
        GZIPInputStream(part.inputStream()).use { input ->
            FileOutputStream(tmp).use { output -> input.copyTo(output) }
        }
        if (dest.exists()) dest.delete()
        if (!tmp.renameTo(dest)) {
            tmp.copyTo(dest, overwrite = true)
            tmp.delete()
        }
        part.delete()
    }
}
