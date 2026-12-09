package com.example

import com.example.data.remote.ExamViewResponseDto
import com.example.data.remote.ProfileDto
import com.example.data.repository.LmsSnapshot
import com.example.domain.DateUtils
import com.example.domain.LmsHelpers
import com.example.domain.model.Course
import com.example.domain.model.Materi
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun parseExamQuestions_parsesValidBlocks() {
        val raw = """
            Ibu kota Indonesia adalah...
            A. Bandung
            B. Jakarta
            C. Surabaya
            Jawaban: B

            2 + 3 = ...
            A. 4
            B. 5
            Jawaban: B
        """.trimIndent()

        val (qs, total) = LmsHelpers.parseExamQuestions(raw)
        assertEquals(2, total)
        assertEquals(2, qs.size)
        assertEquals("Ibu kota Indonesia adalah...", qs[0].q)
        assertEquals(1, qs[0].a)
        assertEquals(listOf("Bandung", "Jakarta", "Surabaya"), qs[0].o)
    }

    @Test
    fun courseProgressPct_calculatesCorrectly() {
        val course = Course(
            id = "c1",
            name = "Fiqih",
            cat = "Agama",
            kelas = "VIII",
            createdAt = 1L,
            materi = listOf(
                Materi("m1", "c1", 0, "Bab 1", "Isi", "", "", ""),
                Materi("m2", "c1", 1, "Bab 2", "Isi", "", "", "")
            )
        )
        val snapshot = LmsSnapshot(
            courses = listOf(course),
            progressByUser = mapOf("u1" to mapOf("c1" to listOf("m1")))
        )
        assertEquals(50, LmsHelpers.courseProgressPct(snapshot, "u1", course))
    }

    @Test
    fun dateUtils_parsesIsoAndDayMonth() {
        val ms = DateUtils.parseIsoMillis("2026-05-14T08:30:00.123456+00:00")
        assertTrue(ms > 0L)
        assertEquals("14" to "Mei", DateUtils.dayAndMonth("2026-05-14"))
    }

    @Test
    fun moshi_parsesDtosAndNullableScalarString() {
        val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
        val strAdapter = moshi.adapter(String::class.java)
        assertEquals("a@b.com", strAdapter.fromJson("\"a@b.com\""))
        assertNull(strAdapter.fromJson("null"))

        val profileAdapter = moshi.adapter(ProfileDto::class.java)
        val p = profileAdapter.fromJson("""{"id":"1","role":"siswa","name":"Ahmad","nis":"123","kelas":"VIII"}""")
        assertNotNull(p)
        assertEquals("Ahmad", p?.name)

        val examViewAdapter = moshi.adapter(ExamViewResponseDto::class.java)
        val ev = examViewAdapter.fromJson("""{"qs":[{"q":"1+1?","o":["1","2"]}],"left_ms":120000,"ans":{"0":1}}""")
        assertNotNull(ev)
        assertEquals(120000L, ev?.leftMs)
        assertEquals(1, ev?.ans?.get("0"))
    }

    @Test
    fun contentCodec_roundTripsCourseAndMateriMetadata() {
        val encodedCourse = com.example.domain.ContentCodec.encodeCourseName("Fiqih", isActive = false)
        assertEquals("[Nonaktif] Fiqih", encodedCourse)
        val (decodedName, activeFlag) = com.example.domain.ContentCodec.parseCourseName(encodedCourse)
        assertEquals("Fiqih", decodedName)
        assertEquals(false, activeFlag)

        val encodedBody = com.example.domain.ContentCodec.encodeMateriBody(
            body = "Penjelasan bab 1",
            slideUrl = "https://docs.google.com/presentation/d/abc123/edit",
            imageUrl = "https://example.com/chart.png",
            audioUrl = "https://example.com/recitation.mp3",
            isActive = false
        )
        val parsed = com.example.domain.ContentCodec.parseMateriBody(encodedBody)
        assertEquals("Penjelasan bab 1", parsed.cleanBody)
        assertEquals("https://docs.google.com/presentation/d/abc123/edit", parsed.slideUrl)
        assertEquals("https://example.com/chart.png", parsed.imageUrl)
        assertEquals("https://example.com/recitation.mp3", parsed.audioUrl)
        assertEquals(false, parsed.isActive)
    }

    @Test
    fun contentCodec_parsesCsvWithValidationAndDuplicates() {
        val csv = """
            Nama,NIS,Kelas,Kata Sandi
            Ahmad Fauzi,202601,7,siswa123
            Siti Aisyah,202602,VIII,pass999
            Duplikat NIS,202601,IX,siswa123
            Kelas Salah,202604,XI,siswa123
        """.trimIndent()
        val rows = com.example.domain.ContentCodec.parseStudentsCsv(csv, existingNis = setOf("2026099"))
        assertEquals(4, rows.size)
        assertTrue(rows[0].isValid)
        assertEquals("VII", rows[0].kelas)
        assertTrue(rows[1].isValid)
        assertTrue(!rows[2].isValid)
        assertTrue(!rows[3].isValid)
    }

    @Test
    fun lmsHelpers_extractsAtLinkAndVideoUrlsFromTaskOrSubmission() {
        val subText = "@link:https://youtu.be/-OhMFJ8cAvI?si=LyNuTIHq34N52L_8"
        val extracted = LmsHelpers.extractMediaFromText(subText)
        assertEquals("", extracted.displayText)
        assertEquals(listOf("https://youtu.be/-OhMFJ8cAvI?si=LyNuTIHq34N52L_8"), extracted.videoUrls)
        assertEquals("-OhMFJ8cAvI", LmsHelpers.extractYouTubeId(extracted.videoUrls.first()))

        val mixed = "Tonton video penjelasan berikut:\nhttps://www.youtube.com/watch?v=dQw4w9WgXcQ\nLalu buat ringkasan."
        val mixedRes = LmsHelpers.extractMediaFromText(mixed)
        assertEquals("Tonton video penjelasan berikut:\nLalu buat ringkasan.", mixedRes.displayText)
        assertEquals(listOf("https://www.youtube.com/watch?v=dQw4w9WgXcQ"), mixedRes.videoUrls)

        val encoded = com.example.domain.ContentCodec.encodeTaskDesc(
            cleanDesc = "Buat poster TIK",
            videoLink = "https://youtu.be/-OhMFJ8cAvI"
        )
        val (descPart, linkPart) = com.example.domain.ContentCodec.parseTaskDesc(encoded)
        assertEquals("Buat poster TIK", descPart)
        assertEquals("https://youtu.be/-OhMFJ8cAvI", linkPart)
    }
}
