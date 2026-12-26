package me.blog.korn123.easydiary.extensions

import android.view.View
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.blog.korn123.easydiary.api.models.CommitRequest
import me.blog.korn123.easydiary.api.models.Contents
import me.blog.korn123.easydiary.api.services.GitHubRepos
import me.blog.korn123.easydiary.databinding.ActivityBaseDevBinding
import me.blog.korn123.easydiary.domain.model.Diary
import me.blog.korn123.easydiary.helper.DEV_SYNC_MARKDOWN_ALL
import me.blog.korn123.easydiary.helper.DEV_SYNC_MARKDOWN_DEV
import me.blog.korn123.easydiary.helper.DEV_SYNC_MARKDOWN_ETC
import me.blog.korn123.easydiary.helper.DEV_SYNC_MARKDOWN_LIFE
import me.blog.korn123.easydiary.helper.DEV_SYNC_MARKDOWN_STOCK_ETF
import me.blog.korn123.easydiary.helper.DEV_SYNC_MARKDOWN_STOCK_FICS
import me.blog.korn123.easydiary.helper.DEV_SYNC_MARKDOWN_STOCK_KNOWLEDGE
import me.blog.korn123.easydiary.helper.DEV_SYNC_SYMBOL_USER_CUSTOM_SYNC_DOCS
import me.blog.korn123.easydiary.helper.DEV_SYNC_SYMBOL_USER_CUSTOM_SYNC_ETF
import me.blog.korn123.easydiary.helper.DEV_SYNC_SYMBOL_USER_CUSTOM_SYNC_FICS
import me.blog.korn123.easydiary.helper.DateUtilConstants
import me.blog.korn123.easydiary.utils.DateUtils
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.converter.scalars.ScalarsConverterFactory
import java.io.IOException

suspend fun ComponentActivity.pushMarkDown(
    path: String,
    contents: String,
) {
    getToken()
        ?.let {
            lifecycleScope.launch(Dispatchers.IO) {
                val baseUrl = "https://api.github.com"
                val retrofitApi: Retrofit =
                    Retrofit
                        .Builder()
                        .baseUrl(baseUrl)
                        .addConverterFactory(GsonConverterFactory.create())
                        .build()
                val retrofitApiService = retrofitApi.create(GitHubRepos::class.java)

                // 1. 파일의 sha 값 조회
                var sha: String? = null
                val findCall =
                    retrofitApiService.getContentsDetail(
                        it,
                        "hanjoongcho",
                        "self-development",
                        path,
                    )
                val findResponse = findCall.execute()
                if (findResponse.isSuccessful) {
                    val contentsList = findResponse.body()
                    if (contentsList != null) {
                        sha = contentsList.sha // 파일이 존재하면 sha 값 세팅
                    }
                }

                // 2. CommitRequest 생성 및 푸시
                val commitRequest =
                    CommitRequest(
                        "AUTOMATIC COMMIT: Easy Diary",
                        contents.toByteArray(Charsets.UTF_8).toBase64(),
                        "main",
                        sha,
                    )
                val call =
                    retrofitApiService.pushFile(
                        it,
                        "hanjoongcho",
                        "self-development",
                        path,
                        commitRequest,
                    )
                val response = call.execute()

                runOnUiThread {
                    if (response.isSuccessful) {
                        val commitResponse = response.body()
                        if (commitResponse != null) {
                            makeToast(
                                "Commit successful: ${commitResponse.commit?.message}",
                                Toast.LENGTH_LONG,
                            )
                        } else {
                            makeToast("Commit response is null", Toast.LENGTH_LONG)
                        }
                    } else {
                        showAlertDialog("Commit failed[$sha]: ${response.errorBody()?.string()}")
                    }
                }
            }
        } ?: run {
        runOnUiThread { makeToast("Token is null") }
    }
}

suspend fun ComponentActivity.getToken(): String? {
    val result = diaryRepository.getDiariesWithPhotos("GitHub Personal Access Token")
    return if (result.size == 1) result[0].contents else null
}

/**
 * Downloads the markdown files under [syncMode] from the `hanjoongcho/self-development` repository and
 * inserts or updates the matching diaries.
 *
 * The outcome is reported to [onComplete] on the main thread as a [MarkDownSyncResult], including the
 * token-missing path and unexpected errors, so the caller can show a summary dialog. [onComplete] is
 * called exactly once for every run.
 */
fun ComponentActivity.syncMarkDown(
    mBinding: ActivityBaseDevBinding? = null,
    syncMode: String = DEV_SYNC_MARKDOWN_ALL,
    onComplete: (MarkDownSyncResult) -> Unit = {},
) {
    mBinding?.partialSettingsProgress?.progressContainer?.visibility = View.VISIBLE
    lifecycleScope.launch(Dispatchers.IO) {
        var createdCount = 0
        var updatedCount = 0
        var unchangedCount = 0
        var skippedCount = 0
        var failedCount = 0
        val errors = mutableListOf<String>()

        suspend fun finish(result: MarkDownSyncResult) {
            withContext(Dispatchers.Main) {
                mBinding?.partialSettingsProgress?.progressContainer?.visibility = View.GONE
                onComplete(result)
            }
        }

        val token: String? =
            try {
                getToken()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                failedCount++
                errors.add("Token read failed: ${e.message ?: e.javaClass.simpleName}")
                null
            }
        if (token == null) {
            finish(
                MarkDownSyncResult(
                    targetPath = syncMode,
                    status = MarkDownSyncResult.Status.TOKEN_MISSING,
                    failedCount = failedCount,
                    errors = errors.ifEmpty { listOf("Token is null or duplicate") },
                ),
            )
            return@launch
        }

        val authToken: String = token
        var fatalError: String? = null
        try {
            val baseUrl = "https://api.github.com"
            val retrofitApi: Retrofit =
                Retrofit
                    .Builder()
                    .baseUrl(baseUrl)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build()
            val downloadApi: Retrofit =
                Retrofit
                    .Builder()
                    .baseUrl(baseUrl)
                    .addConverterFactory(ScalarsConverterFactory.create())
                    .build()
            val retrofitApiService = retrofitApi.create(GitHubRepos::class.java)
            val downloadApiService = downloadApi.create(GitHubRepos::class.java)

            suspend fun fetchContents(
                path: String,
                usingPathTitle: Boolean,
                symbolSequence: Int = DEV_SYNC_SYMBOL_USER_CUSTOM_SYNC_DOCS,
            ) {
                val call =
                    retrofitApiService.findContents(
                        token = authToken,
                        owner = "hanjoongcho",
                        repo = "self-development",
                        path = path,
                    )
                val response =
                    try {
                        call.execute()
                    } catch (e: IOException) {
                        failedCount++
                        errors.add("GET $path: ${e.message ?: e.javaClass.simpleName}")
                        return
                    }
                if (!response.isSuccessful) {
                    failedCount++
                    errors.add("GET $path: HTTP ${response.code()}")
                    return
                }
                val contentsItems: List<Contents>? = response.body()
                if (contentsItems == null) {
                    failedCount++
                    errors.add("GET $path: empty response")
                    return
                }
                contentsItems.forEach { content ->
                    if (content.download_url == null) {
                        fetchContents(content.path, usingPathTitle, symbolSequence)
                    } else {
                        val title =
                            when (usingPathTitle) {
                                true -> {
                                    content.path
                                }

                                false -> {
                                    if (usingPathTitle) {
                                        content.name
                                    } else {
                                        content.name.split(
                                            ".",
                                        )[0]
                                    }
                                }
                            }

                        fun getUpdateDate(body: String): String {
                            val regex = Regex("""UPDATE:\s(\d{4}-\d{2}-\d{2})""")
                            val matchResult = regex.find(body)
                            if (matchResult != null) {
                                val dateString = matchResult.groupValues[1]
                                return dateString
                            } else {
                                return String.EMPTY
                            }
                        }

                        val checkedSymbolSequence =
                            when {
                                title.startsWith("stock/FICS") -> DEV_SYNC_SYMBOL_USER_CUSTOM_SYNC_FICS
                                title.startsWith("stock/ETF") -> DEV_SYNC_SYMBOL_USER_CUSTOM_SYNC_ETF
                                else -> symbolSequence
                            }

                        try {
                            val items = diaryRepository.getDiariesWithPhotos(title)
                            if (items.size == 1) {
                                runOnUiThread {
                                    mBinding?.partialSettingsProgress?.message?.text =
                                        "Sync $title…"
                                }
                                val re =
                                    downloadApiService
                                        .downloadContents(
                                            authToken,
                                            content.download_url,
                                        ).execute()
                                if (!re.isSuccessful) {
                                    failedCount++
                                    errors.add("GET ${content.path}: HTTP ${re.code()}")
                                    return@forEach
                                }
                                val body = re.body()
                                if (body == null) {
                                    failedCount++
                                    errors.add("GET ${content.path}: empty response")
                                    return@forEach
                                }
                                var diary = items[0]
                                diary =
                                    diary.copy(
                                        contents = body,
                                        symbolSequence = checkedSymbolSequence,
                                    )
                                val updateDateString = getUpdateDate(diary.contents)
                                if (updateDateString.isNotEmpty()) {
                                    diary =
                                        diary.copy(
                                            currentTimeMillis =
                                                DateUtils.dateStringToTimeStamp(
                                                    updateDateString,
                                                ),
                                            dateString =
                                                DateUtils.timeMillisToDate(
                                                    DateUtils.dateStringToTimeStamp(
                                                        updateDateString,
                                                    ),
                                                    DateUtilConstants.DATE_PATTERN_DASH,
                                                ),
                                        )
                                    diaryRepository.updateDiaryWithPhotos(diary)
                                    updatedCount++
                                } else {
                                    unchangedCount++
                                }
                            } else if (items.isEmpty()) {
                                runOnUiThread {
                                    mBinding?.partialSettingsProgress?.message?.text =
                                        "Download $title…"
                                }
                                val re =
                                    downloadApiService
                                        .downloadContents(
                                            authToken,
                                            content.download_url,
                                        ).execute()
                                if (!re.isSuccessful) {
                                    failedCount++
                                    errors.add("GET ${content.path}: HTTP ${re.code()}")
                                    return@forEach
                                }
                                val body = re.body()
                                if (body == null) {
                                    failedCount++
                                    errors.add("GET ${content.path}: empty response")
                                    return@forEach
                                }
                                diaryRepository.insertDiary(
                                    Diary(
                                        currentTimeMillis = System.currentTimeMillis(),
                                        title = title,
                                        contents = body,
                                        symbolSequence = checkedSymbolSequence,
                                        isAllDay = true,
                                    ),
                                )
                                createdCount++
                            } else {
                                // 여러 일기가 같은 제목을 쓰면 어느 쪽을 갱신할지 정할 수 없어 건너뛴다.
                                skippedCount++
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            failedCount++
                            errors.add("${content.path}: ${e.message ?: e.javaClass.simpleName}")
                        }
                    }
                }
            }
            if (syncMode == DEV_SYNC_MARKDOWN_ALL || syncMode == DEV_SYNC_MARKDOWN_DEV) {
                fetchContents(
                    "dev-vault",
                    true,
                )
            }
            if (syncMode == DEV_SYNC_MARKDOWN_ALL || syncMode == DEV_SYNC_MARKDOWN_ETC) {
                fetchContents(
                    "etc",
                    true,
                )
            }
            if (syncMode == DEV_SYNC_MARKDOWN_ALL || syncMode == DEV_SYNC_MARKDOWN_LIFE) {
                fetchContents(
                    "life",
                    true,
                )
            }
//                fetchContents("stock/KOSPI", true, 10031)
//                fetchContents("stock/KOSDAQ", true, 10032)
            if (syncMode == DEV_SYNC_MARKDOWN_ALL || syncMode == DEV_SYNC_MARKDOWN_STOCK_FICS) {
                fetchContents(
                    "stock/FICS",
                    true,
                    10030,
                )
            }
            if (syncMode == DEV_SYNC_MARKDOWN_ALL || syncMode == DEV_SYNC_MARKDOWN_STOCK_ETF) {
                fetchContents(
                    "stock/ETF",
                    true,
                    10033,
                )
            }
            if (syncMode == DEV_SYNC_MARKDOWN_ALL || syncMode == DEV_SYNC_MARKDOWN_STOCK_KNOWLEDGE) {
                fetchContents(
                    "stock/knowledge",
                    true,
                )
            }

            if (!listOf(
                    DEV_SYNC_MARKDOWN_ALL,
                    DEV_SYNC_MARKDOWN_DEV,
                    DEV_SYNC_MARKDOWN_ETC,
                    DEV_SYNC_MARKDOWN_LIFE,
                    DEV_SYNC_MARKDOWN_STOCK_FICS,
                    DEV_SYNC_MARKDOWN_STOCK_ETF,
                    DEV_SYNC_MARKDOWN_STOCK_KNOWLEDGE,
                ).contains(syncMode)
            ) {
                fetchContents(syncMode, true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            fatalError = e.message ?: e.javaClass.simpleName
        }

        val processedCount = createdCount + updatedCount + unchangedCount + skippedCount
        val status =
            when {
                fatalError != null -> MarkDownSyncResult.Status.FAILED
                failedCount == 0 -> MarkDownSyncResult.Status.SUCCESS
                processedCount > 0 -> MarkDownSyncResult.Status.PARTIAL
                else -> MarkDownSyncResult.Status.FAILED
            }
        finish(
            MarkDownSyncResult(
                targetPath = syncMode,
                status = status,
                createdCount = createdCount,
                updatedCount = updatedCount,
                unchangedCount = unchangedCount,
                skippedCount = skippedCount,
                failedCount = failedCount + if (fatalError != null) 1 else 0,
                errors =
                    buildList {
                        fatalError?.let { add(it) }
                        addAll(errors)
                    },
            ),
        )
    }
}
