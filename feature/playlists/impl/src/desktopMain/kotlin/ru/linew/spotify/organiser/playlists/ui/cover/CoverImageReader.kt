package ru.linew.spotify.organiser.playlists.ui.cover

import java.awt.Rectangle
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.File
import javax.imageio.IIOImage
import javax.imageio.ImageIO
import javax.imageio.ImageWriteParam
import javax.imageio.ImageWriter

internal object CoverImageReader {
    private const val PERCENT_SCALE = 100f
    private const val FORMAT = "jpeg"
    private const val TOO_LARGE = "Cover exceeds the Spotify upload limit"

    fun read(file: File): ByteArray {
        val source = readSquareRegion(file)
        val square = BufferedImage(COVER_SIZE, COVER_SIZE, BufferedImage.TYPE_INT_RGB)
        val graphics = square.createGraphics()
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
            graphics.drawImage(source, 0, 0, COVER_SIZE, COVER_SIZE, null)
        } finally {
            graphics.dispose()
        }
        return encodeCover(square)
    }

    private fun readSquareRegion(file: File): BufferedImage =
        ImageIO.createImageInputStream(file).use { input ->
            val reader = ImageIO.getImageReaders(input).next()
            try {
                reader.input = input
                val width = reader.getWidth(0)
                val height = reader.getHeight(0)
                val side = minOf(width, height)
                val step = (side / COVER_SIZE).coerceAtLeast(1)
                reader.read(
                    0,
                    reader.defaultReadParam.apply {
                        sourceRegion = Rectangle((width - side) / 2, (height - side) / 2, side, side)
                        setSourceSubsampling(step, step, 0, 0)
                    }
                )
            } finally {
                reader.dispose()
            }
        }

    private fun encodeCover(square: BufferedImage): ByteArray {
        val writer = ImageIO.getImageWritersByFormatName(FORMAT).next()
        try {
            for (quality in jpegQualities) {
                val bytes = writer.jpegBytes(square, quality / PERCENT_SCALE)
                if (bytes.size <= MAX_COVER_BYTES) return bytes
            }
        } finally {
            writer.dispose()
        }
        error(TOO_LARGE)
    }

    private fun ImageWriter.jpegBytes(image: BufferedImage, quality: Float): ByteArray {
        val bytes = ByteArrayOutputStream()
        ImageIO.createImageOutputStream(bytes).use { stream ->
            output = stream
            val params = defaultWriteParam.apply {
                compressionMode = ImageWriteParam.MODE_EXPLICIT
                compressionQuality = quality
            }
            write(null, IIOImage(image, null, null), params)
        }
        return bytes.toByteArray()
    }
}
