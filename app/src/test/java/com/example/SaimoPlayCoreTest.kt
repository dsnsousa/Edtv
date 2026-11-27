package com.example

import com.example.data.security.CredentialCryptoManager
import com.example.domain.model.MediaType
import com.example.epg.XmlTvParser
import com.example.playlists.M3uParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class SaimoPlayCoreTest {

    @Test
    fun m3uParser_classifiesLiveMoviesSeriesAndRadios() {
        val sampleM3u = """
            #EXTM3U url-tvg="https://example.com/epg.xml"
            #EXTINF:-1 tvg-id="canal1" tvg-chno="10" group-title="Esportes",Canal Esporte HD
            https://stream.example.com/live/esporte.m3u8
            #EXTINF:-1 group-title="Filmes Ação" tvg-rating="14",Aventura Extrema (2024)
            https://vod.example.com/movie/aventura.mp4
            #EXTINF:-1 group-title="Animes",Herói Cósmico S01E03
            https://vod.example.com/series/heroi_s01e03.mp4
            #EXTINF:-1 radio="true" group-title="Rádios",Rádio Cidade FM
            https://radio.example.com/cidade.mp3
            #EXTINF:-1 group-title="Inválido",Link Inseguro
            javascript:alert(1)
        """.trimIndent()

        val parser = M3uParser()
        val parsed = parser.parse(sampleM3u.byteInputStream(), playlistId = 1L)

        assertEquals("https://example.com/epg.xml", parsed.detectedEpgUrl)
        assertEquals(4, parsed.items.size)

        val live = parsed.items[0]
        assertEquals(MediaType.LIVE, live.type)
        assertEquals(10, live.channelNumber)
        assertEquals("canal1", live.tvgId)

        val movie = parsed.items[1]
        assertEquals(MediaType.MOVIE, movie.type)
        assertEquals(2024, movie.year)
        assertEquals(14, movie.ageRatingNumeric)

        val series = parsed.items[2]
        assertEquals(MediaType.SERIES, series.type)
        assertTrue(series.isAnime)
        assertEquals("Herói Cósmico", series.seriesName)
        assertEquals(1, series.seasonNumber)
        assertEquals(3, series.episodeNumber)

        val radio = parsed.items[3]
        assertEquals(MediaType.RADIO, radio.type)
    }

    @Test
    fun xmlTvParser_extractsProgrammes() {
        val sampleXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <tv>
              <programme start="20261126180000 +0000" stop="20261126190000 +0000" channel="canal1">
                <title>Jornal da Noite</title>
                <desc>Resumo das notícias do dia.</desc>
                <category>Notícias</category>
              </programme>
            </tv>
        """.trimIndent()

        val parser = XmlTvParser()
        val programs = mutableListOf<com.example.data.local.db.EpgProgramEntity>()
        val count = parser.parse(sampleXml.byteInputStream()) { programs.addAll(it) }

        assertEquals(1, count)
        assertEquals("canal1", programs[0].channelId)
        assertEquals("Jornal da Noite", programs[0].title)
        assertTrue(programs[0].endTimeMs > programs[0].startTimeMs)
    }

    @Test
    fun pinHashing_verifiesCorrectPinAndRejectsWrongPin() {
        val crypto = CredentialCryptoManager()
        val hash = crypto.hashPin("4829")
        assertTrue(crypto.verifyPin("4829", hash))
        assertFalse(crypto.verifyPin("0000", hash))
    }
}
