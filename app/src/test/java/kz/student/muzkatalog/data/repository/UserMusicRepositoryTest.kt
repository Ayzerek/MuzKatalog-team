package kz.student.muzkatalog.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kz.student.muzkatalog.data.local.dao.UserMusicDao
import kz.student.muzkatalog.data.local.entity.FollowedArtistEntity
import kz.student.muzkatalog.data.local.entity.ListenHistoryEntity
import kz.student.muzkatalog.data.local.entity.LyricsEntity
import kz.student.muzkatalog.data.local.entity.TrackEntity
import kz.student.muzkatalog.data.local.entity.TrackReactionEntity
import kz.student.muzkatalog.data.remote.LrclibApi
import kz.student.muzkatalog.data.remote.dto.LrclibLyricsDto
import kz.student.muzkatalog.domain.model.Artist
import kz.student.muzkatalog.domain.model.Reaction
import kz.student.muzkatalog.testutil.FakeSessionStore
import kz.student.muzkatalog.testutil.testTrack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class UserMusicRepositoryTest {

    private class FakeDao : UserMusicDao {
        val tracks = mutableMapOf<Long, TrackEntity>()
        val reactions = MutableStateFlow<List<TrackReactionEntity>>(emptyList())
        val history = MutableStateFlow<List<ListenHistoryEntity>>(emptyList())
        val followed = MutableStateFlow<List<FollowedArtistEntity>>(emptyList())
        val lyrics = MutableStateFlow<Map<Long, LyricsEntity>>(emptyMap())

        override suspend fun insertTrackIfNew(track: TrackEntity): Long =
            if (tracks.putIfAbsent(track.trackId, track) == null) track.trackId else -1

        override suspend fun saveReaction(reaction: TrackReactionEntity) {
            deleteReaction(reaction.userId, reaction.trackId)
            reactions.value += reaction
        }

        override suspend fun deleteReaction(userId: Long, trackId: Long) {
            reactions.value = reactions.value.filterNot { it.userId == userId && it.trackId == trackId }
        }

        override fun observeReactions(userId: Long) = reactions.map { l -> l.filter { it.userId == userId } }
        override fun observeLiked(userId: Long): Flow<List<TrackEntity>> =
            observeReactions(userId).map { l -> l.filter { it.isLiked }.map { tracks.getValue(it.trackId) } }

        override suspend fun insertHistory(item: ListenHistoryEntity): Long {
            if (history.value.any { it.userId == item.userId && it.trackId == item.trackId }) return -1
            history.value += item
            return 1
        }

        override suspend fun bumpHistory(userId: Long, trackId: Long, time: Long) {
            history.value = history.value.map {
                if (it.userId == userId && it.trackId == trackId) it.copy(playCount = it.playCount + 1, lastPlayedAt = time) else it
            }
        }

        override fun observeHistory(userId: Long): Flow<List<TrackEntity>> = history.map { l ->
            l.filter { it.userId == userId }.sortedByDescending { it.lastPlayedAt }.map { tracks.getValue(it.trackId) }
        }

        override suspend fun clearHistory(userId: Long) {
            history.value = history.value.filterNot { it.userId == userId }
        }

        override suspend fun follow(artist: FollowedArtistEntity) {
            followed.value += artist
        }

        override suspend fun unfollow(userId: Long, name: String) {
            followed.value = followed.value.filterNot { it.userId == userId && it.artistName == name }
        }

        override fun observeFollowed(userId: Long) = followed.map { l -> l.filter { it.userId == userId } }
        override fun observeArtistTracks(name: String): Flow<List<TrackEntity>> = MutableStateFlow(emptyList())
        override fun observeLyrics(trackId: Long) = lyrics.map { it[trackId] }
        override suspend fun saveLyrics(lyrics: LyricsEntity) {
            this.lyrics.value += lyrics.trackId to lyrics
        }
    }

    private val dao = FakeDao()
    private val session = FakeSessionStore(userId = 1L)
    private val api = FakeJamendoApi()
    private var time = 0L

    private class FakeLrclib : LrclibApi {
        var items = emptyList<LrclibLyricsDto>()
        var isOffline = false
        var calls = 0
        override suspend fun search(title: String?, artist: String?, query: String?, agent: String): List<LrclibLyricsDto> {
            calls++
            if (isOffline) throw IOException()
            // Дәл атаумен табылмайды, жалпы іздеуден табылады
            return if (query == null) emptyList() else items
        }
    }

    private val lyricsApi = FakeLrclib()
    private val repository = UserMusicRepositoryImpl(dao, session, api, "key", lyricsApi, now = { ++time })

    @Test
    fun `ұнаған трек тізімге түседі, ұнамады десе шығады`() = runTest {
        val track = testTrack(1)
        repository.setReaction(track, Reaction.LIKE)
        assertEquals(listOf(1L), repository.observeLiked().first().map { it.id })

        repository.setReaction(track, Reaction.DISLIKE)
        assertTrue(repository.observeLiked().first().isEmpty())
        assertEquals(mapOf(1L to Reaction.DISLIKE), repository.observeReactions().first())

        repository.setReaction(track, null)
        assertTrue(repository.observeReactions().first().isEmpty())
    }

    @Test
    fun `тарихта соңғы тыңдалғаны бірінші, трек қайталанбайды`() = runTest {
        listOf(1L, 2L, 1L).forEach { repository.recordPlay(testTrack(it)) }

        assertEquals(listOf(1L, 2L), repository.observeHistory().first().map { it.id })
        assertEquals(2, dao.history.value.first { it.trackId == 1L }.playCount)
        repository.clearHistory()
        assertTrue(repository.observeHistory().first().isEmpty())
    }

    @Test
    fun `басқа аккаунт ұнағандар мен жазылымдарды көрмейді`() = runTest {
        repository.setReaction(testTrack(1), Reaction.LIKE)
        repository.setFollowed(Artist("Kairat Nurtas", null), followed = true)
        assertEquals(listOf("Kairat Nurtas"), repository.observeFollowed().first().map { it.name })

        session.login(2L)
        assertTrue(repository.observeLiked().first().isEmpty())
        assertTrue(repository.observeFollowed().first().isEmpty())
        session.logout()
        repository.recordPlay(testTrack(1)) // құламауы керек
        assertTrue(dao.history.value.isEmpty())
    }

    @Test
    fun `мәтін бір рет сұралады, жоқ болса да қайта сұралмайды`() = runTest {
        api.lyrics = "Бірінші жол<br />Екінші жол"
        repeat(2) { repository.loadLyrics(testTrack(-5L), "77") }
        assertEquals("Бірінші жол\nЕкінші жол", repository.observeLyrics(-5L).first()?.text)

        api.lyrics = null
        repeat(2) { repository.loadLyrics(testTrack(-6L), "78") }
        assertNull(repository.observeLyrics(-6L).first())
        assertEquals(2, api.lyricsCalls)

        // Өз файлының мәтінін пайдаланушы өзі жазады
        repository.loadLyrics(testTrack(-7L), null)
        repository.saveLyrics(-7L, "  Менің мәтінім ")
        assertEquals("Менің мәтінім", repository.observeLyrics(-7L).first()?.text)
        assertEquals(2, api.lyricsCalls)
    }

    @Test
    fun `iTunes әнінің мәтіні LRCLIB-тен табылады, желі жоқта қайта сұралады`() = runTest {
        val track = testTrack(9, "Арман").copy(artistName = "Қайрат Нұртас")
        lyricsApi.items = listOf(LrclibLyricsDto("Арман", "Kairat Nurtas", 266.0, "Жол", "[00:01.00]Жол"))
        lyricsApi.isOffline = true
        repository.loadLyrics(track, null)
        assertNull(repository.observeLyrics(9).first())

        lyricsApi.isOffline = false
        repeat(2) { repository.loadLyrics(track, null) }
        assertEquals("Жол", repository.observeLyrics(9).first()?.text)
        assertEquals(3, lyricsApi.calls) // желісіз бір, содан кейін екі сұраныс; үшінші рет базадан
    }
}
