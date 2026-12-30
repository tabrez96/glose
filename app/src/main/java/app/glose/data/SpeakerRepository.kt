package app.glose.data

import app.glose.data.db.SpeakerDao
import app.glose.data.db.SpeakerEntity
import app.glose.data.db.toDomain
import app.glose.domain.model.Speaker
import app.glose.domain.model.SpeakerStatus
import app.glose.domain.speakers.SpeakerCluster
import app.glose.domain.speakers.encodeClipStarts
import app.glose.domain.speakers.toBytes
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SpeakerRepository
    @Inject
    constructor(
        private val speakerDao: SpeakerDao,
    ) {
        suspend fun getSpeakers(recordingId: Long): List<Speaker> = speakerDao.getForRecording(recordingId).map { it.toDomain() }

        fun observeSpeakers(recordingId: Long): Flow<List<Speaker>> =
            speakerDao.observeForRecording(recordingId).map { list -> list.map { it.toDomain() } }

        suspend fun setStatus(
            recordingId: Long,
            status: SpeakerStatus,
        ) = speakerDao.setSpeakerStatus(recordingId, status)

        /** Stores [clusters] as Speaker 1..N, assigns their segments and sets NEEDS_NAMES (NONE when there are none). */
        suspend fun saveClusters(
            recordingId: Long,
            clusters: List<SpeakerCluster>,
        ) {
            val rows =
                clusters.mapIndexed { i, c ->
                    SpeakerEntity(
                        recordingId = recordingId,
                        number = i + 1,
                        name = null,
                        role = null,
                        personId = null,
                        centroid = c.centroid.toBytes(),
                        clipStartsMs = encodeClipStarts(c.clipStartsMs),
                    ) to c.segmentIds
                }
            speakerDao.replaceForRecording(recordingId, rows, if (rows.isEmpty()) SpeakerStatus.NONE else SpeakerStatus.NEEDS_NAMES)
        }
    }
