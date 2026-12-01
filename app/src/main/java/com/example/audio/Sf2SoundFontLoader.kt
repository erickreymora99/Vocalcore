package com.example.audio

import android.content.Context
import android.net.Uri
import com.example.model.TimbreType
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.min

/**
 * Lightweight, memory-bounded SoundFont (.sf2) parser supporting standard PCM16 RIFF/sfbk files.
 *
 * Extracts instrument zones mapped to VocalCor's timbres:
 * - Supports standard GM program numbers (0/1/2 Piano, 4/5 Rhodes, 16..20 Organ, 52..54 Choir)
 * - Also detects standalone / single-instrument SoundFonts via preset names ("Choir", "Grand", etc.)
 * - Supports global preset bags (pbag) and global instrument bags (ibag)
 * - Enforces a hard 48 MB PCM pool cap to prevent OOM on mobile devices.
 */
class Sf2SoundFontLoader {

    data class Sf2Zone(
        val pcmData: ShortArray,
        val sampleRate: Int,
        val rootMidi: Int,
        val loKey: Int,
        val hiKey: Int,
        val loopStart: Int,
        val loopEnd: Int,
        val looped: Boolean,
        val fineTuneCents: Int,
        val attenuationGain: Float
    )

    data class LoadResult(
        val loaded: Boolean,
        val bankName: String?,
        val timbreZonesCount: Map<TimbreType, Int> = emptyMap(),
        val errorMessage: String? = null
    ) {
        val totalZones: Int get() = timbreZonesCount.values.sum()

        fun formatSummary(): String? {
            if (!loaded || timbreZonesCount.isEmpty()) return null
            return timbreZonesCount.entries.joinToString(" · ") { (t, count) ->
                val shortName = when (t) {
                    TimbreType.PIANO -> "Piano"
                    TimbreType.CHOIR_VOICE -> "Coro"
                    TimbreType.RHODES -> "Rhodes"
                    TimbreType.ORGAN -> "Órgano"
                    TimbreType.PIANO_AND_CHOIR -> "Mix"
                }
                "$shortName ($count)"
            }
        }
    }

    @Volatile
    private var zonesByTimbre: Map<TimbreType, List<Sf2Zone>> = emptyMap()

    @Volatile
    var loadedBankName: String? = null
        private set

    @Volatile
    var loadedSummary: String? = null
        private set

    fun hasZonesFor(timbre: TimbreType): Boolean = !zonesByTimbre[timbre].isNullOrEmpty()

    fun findZone(timbre: TimbreType, midi: Int): Sf2Zone? {
        val list = zonesByTimbre[timbre] ?: return null
        if (list.isEmpty()) return null
        val exact = list.firstOrNull { midi in it.loKey..it.hiKey }
        if (exact != null) return exact
        return list.minByOrNull { kotlin.math.abs(it.rootMidi - midi) }
    }

    fun clear() {
        zonesByTimbre = emptyMap()
        loadedBankName = null
        loadedSummary = null
    }

    fun loadBestAvailable(context: Context): LoadResult {
        val customFile = customSoundFontFile(context)
        if (customFile.exists() && customFile.length() > 1024L) {
            val res = tryLoadFile(customFile, customFile.name)
            if (res.loaded) return res
        }

        try {
            val assetList = context.assets.list("soundfonts")?.filter {
                it.endsWith(".sf2", ignoreCase = true)
            }.orEmpty()
            for (name in assetList) {
                context.assets.open("soundfonts/$name").use { stream ->
                    val res = parseStream(stream, name)
                    if (res.loaded) return res
                }
            }
        } catch (_: Throwable) {
        }

        clear()
        return LoadResult(loaded = false, bankName = null)
    }

    fun importFromUri(context: Context, uri: Uri, displayName: String?): LoadResult {
        val safeName = (displayName?.takeIf { it.isNotBlank() } ?: "custom.sf2").take(64)
        val dir = File(context.filesDir, "soundfonts").apply { mkdirs() }
        val tmpFile = File(dir, "temp_import.sf2")
        val targetFile = customSoundFontFile(context)

        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val maxFileBytes = 72L * 1024L * 1024L
                FileOutputStream(tmpFile).use { out ->
                    val buf = ByteArray(16 * 1024)
                    var total = 0L
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        total += read
                        if (total > maxFileBytes) {
                            tmpFile.delete()
                            return LoadResult(
                                loaded = false,
                                bankName = null,
                                errorMessage = "Archivo demasiado grande (máximo ~64 MB en móviles)."
                            )
                        }
                        out.write(buf, 0, read)
                    }
                }
            } ?: return LoadResult(false, null, errorMessage = "No se pudo abrir el archivo seleccionado.")

            val result = tryLoadFile(tmpFile, safeName)
            if (result.loaded) {
                if (targetFile.exists()) targetFile.delete()
                tmpFile.renameTo(targetFile)
                loadedBankName = safeName
                loadedSummary = result.formatSummary()
                result.copy(bankName = safeName)
            } else {
                tmpFile.delete()
                result
            }
        } catch (t: Throwable) {
            tmpFile.delete()
            LoadResult(false, null, errorMessage = t.message ?: "Error leyendo el archivo .sf2")
        }
    }

    fun deleteCustomSoundFont(context: Context) {
        val file = customSoundFontFile(context)
        if (file.exists()) file.delete()
        clear()
    }

    private fun customSoundFontFile(context: Context): File {
        return File(File(context.filesDir, "soundfonts"), "custom.sf2")
    }

    private fun tryLoadFile(file: File, label: String): LoadResult {
        return try {
            BufferedInputStream(FileInputStream(file), 32 * 1024).use { stream ->
                parseStream(stream, label)
            }
        } catch (t: Throwable) {
            LoadResult(false, null, errorMessage = t.message ?: "No se pudo cargar $label")
        }
    }

    private fun parseStream(rawStream: InputStream, label: String): LoadResult {
        val stream = if (rawStream.markSupported()) rawStream else BufferedInputStream(rawStream, 32 * 1024)
        val header = readExact(stream, 12)
            ?: return LoadResult(false, null, errorMessage = "Archivo demasiado corto o corrupto.")
        val riffId = String(header, 0, 4, Charsets.US_ASCII)
        val formType = String(header, 8, 4, Charsets.US_ASCII)
        if (riffId != "RIFF" || formType != "sfbk") {
            return LoadResult(false, null, errorMessage = "Formato inválido: debe ser SoundFont2 (.sf2).")
        }

        var smplRaw: ByteArray? = null
        var pdtaChunks: Map<String, ByteArray> = emptyMap()
        var bankTitle = label

        while (true) {
            val chunkHdr = readExact(stream, 8) ?: break
            val chunkId = String(chunkHdr, 0, 4, Charsets.US_ASCII)
            val chunkSize = leInt(chunkHdr, 4).toLong() and 0xFFFFFFFFL
            val paddedSize = chunkSize + (chunkSize and 1L)

            if (chunkId == "LIST") {
                if (chunkSize < 4L) {
                    skipFully(stream, paddedSize)
                    continue
                }
                val listTypeBytes = readExact(stream, 4) ?: break
                val listType = String(listTypeBytes, 0, 4, Charsets.US_ASCII)
                val bodyLen = (chunkSize - 4L).coerceAtLeast(0L)

                when (listType) {
                    "INFO" -> {
                        val infoBytes = readExact(stream, bodyLen.toInt().coerceAtMost(256 * 1024))
                        if (infoBytes != null) {
                            val sub = parseSubChunks(infoBytes)
                            sub["INAM"]?.let { nameBytes ->
                                val parsed = cString(nameBytes)
                                if (parsed.isNotBlank()) bankTitle = parsed
                            }
                        }
                        val leftover = bodyLen - (infoBytes?.size ?: 0)
                        if (leftover > 0) skipFully(stream, leftover)
                        if ((chunkSize and 1L) != 0L) skipFully(stream, 1L)
                    }

                    "sdta" -> {
                        var consumed = 0L
                        while (consumed + 8L <= bodyLen) {
                            val subHdr = readExact(stream, 8) ?: break
                            consumed += 8L
                            val subId = String(subHdr, 0, 4, Charsets.US_ASCII)
                            val subSize = leInt(subHdr, 4).toLong() and 0xFFFFFFFFL
                            val subPad = subSize + (subSize and 1L)
                            if (subId == "smpl") {
                                if (subSize > MAX_SMPL_POOL_BYTES) {
                                    return LoadResult(
                                        false,
                                        null,
                                        errorMessage = "El banco de muestras supera el límite seguro de 48 MB en RAM."
                                    )
                                }
                                smplRaw = readExact(stream, subSize.toInt())
                                if ((subSize and 1L) != 0L) skipFully(stream, 1L)
                            } else {
                                skipFully(stream, subPad)
                            }
                            consumed += subPad
                        }
                        if (bodyLen > consumed) skipFully(stream, bodyLen - consumed)
                        if ((chunkSize and 1L) != 0L) skipFully(stream, 1L)
                    }

                    "pdta" -> {
                        if (bodyLen > 12L * 1024L * 1024L) {
                            return LoadResult(false, null, errorMessage = "Metadatos pdta demasiado extensos.")
                        }
                        val pdtaBytes = readExact(stream, bodyLen.toInt()) ?: break
                        pdtaChunks = parseSubChunks(pdtaBytes)
                        if ((chunkSize and 1L) != 0L) skipFully(stream, 1L)
                    }

                    else -> skipFully(stream, paddedSize - 4L)
                }
            } else {
                skipFully(stream, paddedSize)
            }
        }

        val smpl = smplRaw
            ?: return LoadResult(false, null, errorMessage = "No se encontró el bloque de muestras PCM (smpl).")
        if (pdtaChunks.isEmpty()) {
            return LoadResult(false, null, errorMessage = "Faltan tablas de instrumentos (pdta) en el .sf2.")
        }

        val parsedMap = buildZones(smpl, pdtaChunks, label)
        if (parsedMap.values.sumOf { it.size } == 0) {
            return LoadResult(
                false,
                null,
                errorMessage = "No se encontraron zonas de audio válidas dentro del .sf2."
            )
        }

        zonesByTimbre = parsedMap
        loadedBankName = label
        val res = LoadResult(
            loaded = true,
            bankName = bankTitle,
            timbreZonesCount = parsedMap.mapValues { it.value.size }
        )
        loadedSummary = res.formatSummary()
        return res
    }

    private data class Phdr(val name: String, val preset: Int, val bank: Int, val bagIdx: Int)
    private data class Pbag(val genIdx: Int)
    private data class Ibag(val genIdx: Int)
    private data class Gen(val oper: Int, val amountLo: Int, val amountHi: Int, val signedVal: Int)
    private data class Shdr(
        val name: String,
        val start: Int,
        val end: Int,
        val loopStart: Int,
        val loopEnd: Int,
        val sampleRate: Int,
        val originalPitch: Int,
        val pitchCorrection: Int,
        val sampleType: Int
    )

    private fun buildZones(
        smplBytes: ByteArray,
        pdta: Map<String, ByteArray>,
        fileName: String
    ): Map<TimbreType, List<Sf2Zone>> {
        val phdrBytes = pdta["phdr"] ?: return emptyMap()
        val pbagBytes = pdta["pbag"] ?: return emptyMap()
        val pgenBytes = pdta["pgen"] ?: return emptyMap()
        val instBytes = pdta["inst"] ?: return emptyMap()
        val ibagBytes = pdta["ibag"] ?: return emptyMap()
        val igenBytes = pdta["igen"] ?: return emptyMap()
        val shdrBytes = pdta["shdr"] ?: return emptyMap()

        val smplShorts = ShortArray(smplBytes.size / 2)
        ByteBuffer.wrap(smplBytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(smplShorts)

        val phdrs = (0 until phdrBytes.size / 38).map { i ->
            val o = i * 38
            Phdr(
                name = cString(phdrBytes, o, 20),
                preset = u16(phdrBytes, o + 20),
                bank = u16(phdrBytes, o + 22),
                bagIdx = u16(phdrBytes, o + 24)
            )
        }
        val pbags = (0 until pbagBytes.size / 4).map { i -> Pbag(u16(pbagBytes, i * 4)) }
        val pgens = (0 until pgenBytes.size / 4).map { i -> parseGen(pgenBytes, i * 4) }

        val instBagStarts = (0 until instBytes.size / 22).map { i -> u16(instBytes, i * 22 + 20) }
        val ibags = (0 until ibagBytes.size / 4).map { i -> Ibag(u16(ibagBytes, i * 4)) }
        val igens = (0 until igenBytes.size / 4).map { i -> parseGen(igenBytes, i * 4) }

        val shdrs = (0 until shdrBytes.size / 46).map { i ->
            val o = i * 46
            Shdr(
                name = cString(shdrBytes, o, 20),
                start = leInt(shdrBytes, o + 20),
                end = leInt(shdrBytes, o + 24),
                loopStart = leInt(shdrBytes, o + 28),
                loopEnd = leInt(shdrBytes, o + 32),
                sampleRate = leInt(shdrBytes, o + 36).coerceIn(8000, 96000),
                originalPitch = shdrBytes[o + 40].toInt() and 0xFF,
                pitchCorrection = shdrBytes[o + 41].toInt(),
                sampleType = u16(shdrBytes, o + 44)
            )
        }

        val realPresets = phdrs.dropLast(1)
        if (realPresets.isEmpty()) return emptyMap()

        val pcmCache = HashMap<Int, ShortArray>()
        val result = mutableMapOf<TimbreType, List<Sf2Zone>>()

        // 1. Standard GM mapping by program number or preset name keywords
        val programTargets: Map<TimbreType, Pair<List<Int>, List<String>>> = mapOf(
            TimbreType.PIANO to (listOf(0, 1, 2) to listOf("piano", "grand", "steinway", "yamaha", "bosendorfer")),
            TimbreType.RHODES to (listOf(4, 5, 6) to listOf("rhodes", "e.p", "ep ", "electric", "tine", "wurl")),
            TimbreType.ORGAN to (listOf(19, 16, 17, 18, 20) to listOf("organ", "pipe", "church", "órgano", "principal")),
            TimbreType.CHOIR_VOICE to (listOf(52, 53, 54) to listOf("choir", "chor", "voice", "vocal", "aah", "ooh", "coro", "soprano"))
        )

        val singlePresetBank = realPresets.size == 1

        if (singlePresetBank) {
            val onlyPreset = realPresets.first()
            val zones = extractPresetZones(
                preset = onlyPreset,
                phdrs = phdrs,
                pbags = pbags,
                pgens = pgens,
                instBagStarts = instBagStarts,
                ibags = ibags,
                igens = igens,
                shdrs = shdrs,
                smplShorts = smplShorts,
                pcmCache = pcmCache
            )
            if (zones.isNotEmpty()) {
                val hint = (onlyPreset.name + " " + fileName).lowercase()
                val detectedTimbre = programTargets.entries.firstOrNull { (_, pair) ->
                    pair.second.any { kw -> hint.contains(kw) }
                }?.key ?: TimbreType.PIANO
                result[detectedTimbre] = zones
            }
            return result
        }

        for ((timbre, spec) in programTargets) {
            val (candidates, keywords) = spec
            var chosenPreset: Phdr? = null

            // Prefer name match in multi-instrument non-GM banks if exact GM slot missing, or GM bank 0 match
            for (prog in candidates) {
                val p = realPresets.firstOrNull { it.bank == 0 && it.preset == prog }
                    ?: realPresets.firstOrNull { it.preset == prog && it.bank < 128 }
                if (p != null) {
                    chosenPreset = p
                    break
                }
            }
            if (chosenPreset == null) {
                chosenPreset = realPresets.firstOrNull { p ->
                    val lower = p.name.lowercase()
                    keywords.any { kw -> lower.contains(kw) }
                }
            }
            if (chosenPreset == null) continue

            val zones = extractPresetZones(
                preset = chosenPreset,
                phdrs = phdrs,
                pbags = pbags,
                pgens = pgens,
                instBagStarts = instBagStarts,
                ibags = ibags,
                igens = igens,
                shdrs = shdrs,
                smplShorts = smplShorts,
                pcmCache = pcmCache
            )
            if (zones.isNotEmpty()) {
                result[timbre] = zones
            }
        }
        return result
    }

    private fun extractPresetZones(
        preset: Phdr,
        phdrs: List<Phdr>,
        pbags: List<Pbag>,
        pgens: List<Gen>,
        instBagStarts: List<Int>,
        ibags: List<Ibag>,
        igens: List<Gen>,
        shdrs: List<Shdr>,
        smplShorts: ShortArray,
        pcmCache: HashMap<Int, ShortArray>
    ): List<Sf2Zone> {
        val pIdx = phdrs.indexOf(preset)
        val pBagStart = preset.bagIdx
        val pBagEnd = phdrs.getOrNull(pIdx + 1)?.bagIdx ?: pBagStart
        val zones = mutableListOf<Sf2Zone>()

        var globalPLoKey = 0
        var globalPHiKey = 127

        for (pb in pBagStart until pBagEnd) {
            val gStart = pbags.getOrNull(pb)?.genIdx ?: continue
            val gEnd = pbags.getOrNull(pb + 1)?.genIdx ?: pgens.size
            var instIndex = -1
            var pLoKey = globalPLoKey
            var pHiKey = globalPHiKey
            for (gi in gStart until gEnd) {
                val g = pgens.getOrNull(gi) ?: continue
                when (g.oper) {
                    GEN_KEY_RANGE -> {
                        pLoKey = g.amountLo
                        pHiKey = g.amountHi
                    }
                    GEN_INSTRUMENT -> instIndex = g.signedVal and 0xFFFF
                }
            }
            if (instIndex < 0) {
                // Global preset zone
                globalPLoKey = pLoKey
                globalPHiKey = pHiKey
                continue
            }
            if (instIndex !in 0 until instBagStarts.size - 1) continue

            val iBagStart = instBagStarts[instIndex]
            val iBagEnd = instBagStarts[instIndex + 1]

            var globalLoKey = 0
            var globalHiKey = 127
            var globalRootOverride = -1
            var globalSampleMode = 0
            var globalFineTune = 0
            var globalAttenCb = 0

            for (ib in iBagStart until iBagEnd) {
                val igStart = ibags.getOrNull(ib)?.genIdx ?: continue
                val igEnd = ibags.getOrNull(ib + 1)?.genIdx ?: igens.size

                var sampleId = -1
                var loKey = globalLoKey
                var hiKey = globalHiKey
                var rootOverride = globalRootOverride
                var sampleMode = globalSampleMode
                var fineTune = globalFineTune
                var attenCb = globalAttenCb

                for (gi in igStart until igEnd) {
                    val g = igens.getOrNull(gi) ?: continue
                    when (g.oper) {
                        GEN_KEY_RANGE -> {
                            loKey = g.amountLo
                            hiKey = g.amountHi
                        }
                        GEN_FINE_TUNE -> fineTune = g.signedVal
                        GEN_INITIAL_ATTENUATION -> attenCb = g.signedVal
                        GEN_SAMPLE_MODES -> sampleMode = g.signedVal and 3
                        GEN_OVERRIDING_ROOT_KEY -> rootOverride = g.signedVal
                        GEN_SAMPLE_ID -> sampleId = g.signedVal and 0xFFFF
                    }
                }

                if (sampleId < 0) {
                    globalLoKey = loKey
                    globalHiKey = hiKey
                    globalRootOverride = rootOverride
                    globalSampleMode = sampleMode
                    globalFineTune = fineTune
                    globalAttenCb = attenCb
                    continue
                }

                val sh = shdrs.getOrNull(sampleId) ?: continue
                if ((sh.sampleType and 0x8000) != 0 || sh.sampleType == 2) continue
                if (sh.start < 0 || sh.end <= sh.start || sh.end > smplShorts.size) continue

                val mergedLo = maxOf(loKey, pLoKey)
                val mergedHi = minOf(hiKey, pHiKey)
                if (mergedLo > mergedHi) continue

                val slice = pcmCache.getOrPut(sampleId) {
                    smplShorts.copyOfRange(sh.start, sh.end)
                }
                val relLoopStart = (sh.loopStart - sh.start).coerceIn(0, (slice.size - 2).coerceAtLeast(0))
                val relLoopEnd = (sh.loopEnd - sh.start).coerceIn(relLoopStart + 1, slice.size)
                val looped = (sampleMode == 1 || sampleMode == 3) && (relLoopEnd - relLoopStart > 16)
                val rootKey = if (rootOverride in 0..127) rootOverride else {
                    if (sh.originalPitch in 0..127) sh.originalPitch else 60
                }
                val attenDb = (attenCb / 10f).coerceIn(0f, 30f)
                val gain = Math.pow(10.0, (-attenDb / 20.0)).toFloat().coerceIn(0.15f, 1.0f)

                zones.add(
                    Sf2Zone(
                        pcmData = slice,
                        sampleRate = sh.sampleRate,
                        rootMidi = rootKey,
                        loKey = mergedLo,
                        hiKey = mergedHi,
                        loopStart = relLoopStart,
                        loopEnd = relLoopEnd,
                        looped = looped,
                        fineTuneCents = fineTune + sh.pitchCorrection,
                        attenuationGain = gain
                    )
                )
            }
        }
        return zones
    }

    private fun parseGen(bytes: ByteArray, offset: Int): Gen {
        val oper = u16(bytes, offset)
        val lo = bytes[offset + 2].toInt() and 0xFF
        val hi = bytes[offset + 3].toInt() and 0xFF
        val signed = ((bytes[offset + 3].toInt() shl 8) or lo)
        return Gen(oper, lo, hi, signed)
    }

    private fun parseSubChunks(bytes: ByteArray): Map<String, ByteArray> {
        val map = LinkedHashMap<String, ByteArray>()
        var idx = 0
        while (idx + 8 <= bytes.size) {
            val id = String(bytes, idx, 4, Charsets.US_ASCII)
            val size = leInt(bytes, idx + 4)
            idx += 8
            if (size < 0 || idx + size > bytes.size) break
            map[id] = bytes.copyOfRange(idx, idx + size)
            idx += size + (size and 1)
        }
        return map
    }

    private fun readExact(stream: InputStream, count: Int): ByteArray? {
        if (count <= 0) return ByteArray(0)
        val out = ByteArray(count)
        var off = 0
        while (off < count) {
            val r = stream.read(out, off, count - off)
            if (r <= 0) return if (off == 0) null else out.copyOf(off)
            off += r
        }
        return out
    }

    private fun skipFully(stream: InputStream, bytesToSkip: Long) {
        var remaining = bytesToSkip
        val discard = ByteArray(4096)
        while (remaining > 0L) {
            val skipped = stream.skip(remaining)
            if (skipped > 0L) {
                remaining -= skipped
            } else {
                val r = stream.read(discard, 0, min(discard.size.toLong(), remaining).toInt())
                if (r <= 0) break
                remaining -= r
            }
        }
    }

    private fun leInt(b: ByteArray, o: Int): Int {
        return (b[o].toInt() and 0xFF) or
            ((b[o + 1].toInt() and 0xFF) shl 8) or
            ((b[o + 2].toInt() and 0xFF) shl 16) or
            ((b[o + 3].toInt() and 0xFF) shl 24)
    }

    private fun u16(b: ByteArray, o: Int): Int {
        return (b[o].toInt() and 0xFF) or ((b[o + 1].toInt() and 0xFF) shl 8)
    }

    private fun cString(b: ByteArray, offset: Int = 0, len: Int = b.size): String {
        val end = min(b.size, offset + len)
        var i = offset
        while (i < end && b[i] != 0.toByte()) i++
        return String(b, offset, i - offset, Charsets.UTF_8).trim()
    }

    private companion object {
        const val MAX_SMPL_POOL_BYTES = 48L * 1024L * 1024L
        const val GEN_INSTRUMENT = 41
        const val GEN_KEY_RANGE = 43
        const val GEN_INITIAL_ATTENUATION = 48
        const val GEN_FINE_TUNE = 52
        const val GEN_SAMPLE_ID = 53
        const val GEN_SAMPLE_MODES = 54
        const val GEN_OVERRIDING_ROOT_KEY = 58
    }
}
