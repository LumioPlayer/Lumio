package org.lumio.media.playback.media3.extractor

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.extractor.Extractor
import androidx.media3.extractor.ExtractorInput
import androidx.media3.extractor.ExtractorOutput
import androidx.media3.extractor.PositionHolder
import androidx.media3.extractor.SeekMap
import androidx.media3.extractor.TrackOutput
import androidx.media3.extractor.mkv.MatroskaExtractor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.lumio.core.logging.LumioLog

private const val TAG = "ResilientMatroska"

/**
 * An [Extractor] wrapper around Media3's [MatroskaExtractor] that intercepts unseekable
 * seek maps emitted when MKV files lack a Cues index or suffer from tracks-after-clusters ordering bugs.
 *
 * Instead of exposing [SeekMap.Unseekable] (which causes ExoPlayer to coerce seeks to 0:00),
 * this extractor substitutes a [ClusterIndexSeekMap] and initiates fast cluster header indexing.
 */
@OptIn(UnstableApi::class)
class ResilientMatroskaExtractor(
    private val context: Context,
    private val delegate: MatroskaExtractor = MatroskaExtractor(),
    private val sourceUri: Uri? = null,
) : Extractor {

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var activeOutput: ExtractorOutput? = null
    private var activeSeekMap: ClusterIndexSeekMap? = null
    private var firstClusterPos: Long = 0L
    private var cachedDurationUs: Long = C.TIME_UNSET
    private var fileLength: Long = C.TIME_UNSET

    init {
        // Pre-warm index from cache if previously indexed
        sourceUri?.let { uri ->
            val cached = ClusterIndexCache.get(uri.toString())
            if (cached != null) {
                cachedDurationUs = cached.durationUs
                firstClusterPos = cached.firstClusterPosition
                activeSeekMap = ClusterIndexSeekMap(
                    durationUs = cached.durationUs,
                    firstClusterPosition = cached.firstClusterPosition,
                    timesUs = cached.timesUs,
                    positions = cached.positions,
                )
            }
        }
    }

    override fun init(output: ExtractorOutput) {
        activeOutput = output
        val wrappedOutput = object : ExtractorOutput {
            override fun track(id: Int, type: Int): TrackOutput = output.track(id, type)
            override fun endTracks() = output.endTracks()

            override fun seekMap(seekMap: SeekMap) {
                LumioLog.i(
                    TAG,
                    "seekMap received: isSeekable=${seekMap.isSeekable}, durationUs=${seekMap.durationUs}"
                )
                if (seekMap.durationUs > 0L) {
                    cachedDurationUs = seekMap.durationUs
                }

                if (seekMap.isSeekable) {
                    // Standard MKV with valid Cues: pass directly through
                    output.seekMap(seekMap)
                } else {
                    // Unseekable MKV (missing Cues or tracks-after-clusters):
                    // Intercept and provide a resilient ClusterIndexSeekMap
                    val existing = activeSeekMap
                    val clusterMap = if (existing != null) {
                        existing.updateIndex(
                            times = LongArray(0),
                            positions = LongArray(0),
                            durUs = if (seekMap.durationUs > 0L) seekMap.durationUs else cachedDurationUs,
                        )
                        existing
                    } else {
                        val newMap = ClusterIndexSeekMap(
                            durationUs = if (seekMap.durationUs > 0L) seekMap.durationUs else cachedDurationUs,
                            fileLength = fileLength,
                            firstClusterPosition = firstClusterPos,
                        )
                        activeSeekMap = newMap
                        newMap
                    }

                    output.seekMap(clusterMap)

                    // Asynchronously index clusters to populate frame-accurate seek points
                    sourceUri?.let { uri ->
                        scope.launch {
                            val index = FastClusterIndexer.index(context, uri)
                            if (index != null) {
                                clusterMap.updateIndex(
                                    times = index.timesUs,
                                    positions = index.positions,
                                    durUs = if (cachedDurationUs > 0L) cachedDurationUs else index.durationUs,
                                )
                                LumioLog.i(
                                    TAG,
                                    "ClusterIndexSeekMap updated with ${index.timesUs.size} clusters"
                                )
                            }
                        }
                    }
                }
            }
        }
        delegate.init(wrappedOutput)
    }

    override fun sniff(input: ExtractorInput): Boolean = delegate.sniff(input)

    override fun read(input: ExtractorInput, seekPosition: PositionHolder): Int {
        if (firstClusterPos == 0L && input.position > 0L) {
            firstClusterPos = input.position
        }
        if (fileLength <= 0L && input.length > 0L) {
            fileLength = input.length
        }
        return delegate.read(input, seekPosition)
    }

    override fun seek(position: Long, timeUs: Long) {
        delegate.seek(position, timeUs)
    }

    override fun release() {
        scope.cancel()
        delegate.release()
    }
}
