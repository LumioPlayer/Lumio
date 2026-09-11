package org.lumio.media.playback.media3.extractor

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.Extractor
import androidx.media3.extractor.ExtractorsFactory
import androidx.media3.extractor.mkv.MatroskaExtractor

/**
 * An [ExtractorsFactory] that decorates Media3's [DefaultExtractorsFactory] to inject
 * [ResilientMatroskaExtractor] for Matroska/WebM containers while leaving all other formats untouched.
 */
@OptIn(UnstableApi::class)
class LumioExtractorsFactory(
    private val context: Context,
    private val defaultExtractorsFactory: DefaultExtractorsFactory = DefaultExtractorsFactory(),
) : ExtractorsFactory {

    override fun createExtractors(): Array<Extractor> {
        return wrapExtractors(defaultExtractorsFactory.createExtractors(), null)
    }

    override fun createExtractors(
        uri: Uri,
        responseHeaders: Map<String, List<String>>,
    ): Array<Extractor> {
        return wrapExtractors(defaultExtractorsFactory.createExtractors(uri, responseHeaders), uri)
    }

    private fun wrapExtractors(extractors: Array<Extractor>, uri: Uri?): Array<Extractor> {
        return extractors.map { extractor ->
            if (extractor is MatroskaExtractor) {
                ResilientMatroskaExtractor(context, extractor, uri)
            } else {
                extractor
            }
        }.toTypedArray()
    }
}
