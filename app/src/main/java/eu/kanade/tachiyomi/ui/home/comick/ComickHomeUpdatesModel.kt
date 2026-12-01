package eu.kanade.tachiyomi.ui.home.comick

import cafe.adriel.voyager.core.model.StateScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import eu.kanade.tachiyomi.ui.home.HomeHubSection
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.domain.updates.manga.interactor.GetMangaUpdates
import tachiyomi.domain.updates.novel.interactor.GetNovelUpdates
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.time.Instant
import java.time.temporal.ChronoUnit

internal enum class ComickMediaFilter(val label: String) {
    ALL("All"),
    MANGA("Manga"),
    NOVEL("Novel"),
}

internal data class ComickUpdateItem(
    val entryId: Long,
    val title: String,
    val chapterName: String,
    val scanlator: String?,
    val read: Boolean,
    val dateFetch: Long,
    val coverData: Any?,
    val section: HomeHubSection,
)

internal data class ComickUpdatesState(
    val items: List<ComickUpdateItem> = emptyList(),
    val isLoading: Boolean = true,
)

internal class ComickHomeUpdatesModel(
    private val getMangaUpdates: GetMangaUpdates = Injekt.get(),
    private val getNovelUpdates: GetNovelUpdates = Injekt.get(),
) : StateScreenModel<ComickUpdatesState>(ComickUpdatesState()) {

    init {
        screenModelScope.launchIO {
            val since = Instant.now().minus(30, ChronoUnit.DAYS)
            combine(
                getMangaUpdates.subscribe(since),
                getNovelUpdates.subscribe(since),
            ) { mangaUpdates, novelUpdates ->
                val mangaItems = mangaUpdates.map { item ->
                    ComickUpdateItem(
                        entryId = item.mangaId,
                        title = item.mangaTitle,
                        chapterName = item.chapterName,
                        scanlator = item.scanlator,
                        read = item.read,
                        dateFetch = item.dateFetch,
                        coverData = item.coverData,
                        section = HomeHubSection.Manga,
                    )
                }
                val novelItems = novelUpdates.map { item ->
                    ComickUpdateItem(
                        entryId = item.novelId,
                        title = item.novelTitle,
                        chapterName = item.chapterName,
                        scanlator = item.scanlator,
                        read = item.read,
                        dateFetch = item.dateFetch,
                        coverData = item.coverData,
                        section = HomeHubSection.Novel,
                    )
                }
                (mangaItems + novelItems)
                    .sortedByDescending { it.dateFetch }
                    .distinctBy { it.section to it.entryId }
                    .take(24)
            }.collectLatest { combined ->
                mutableState.update {
                    it.copy(
                        items = combined,
                        isLoading = false,
                    )
                }
            }
        }
    }
}
