package com.autometric.app.data.repository

import com.autometric.app.data.local.CachePreferencesDataStore
import com.autometric.app.data.local.CatalogCacheDao
import com.autometric.app.data.mapper.buildVehicleRecallKey
import com.autometric.app.data.mapper.toCachedEntity
import com.autometric.app.data.mapper.toDomain
import com.autometric.app.data.remote.NhtsaRecallsApi
import com.autometric.app.data.remote.NhtsaVpicApi
import com.autometric.app.domain.model.CacheStats
import com.autometric.app.domain.model.RecallFeed
import com.autometric.app.domain.model.ThemeMode
import com.autometric.app.domain.model.UserPreferences
import com.autometric.app.domain.model.VehicleMake
import com.autometric.app.domain.model.VehicleModel
import com.autometric.app.domain.model.VinDecodedInfo
import com.autometric.app.domain.repository.VehicleCatalogRepository
import com.autometric.app.domain.util.AppResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Репозиторий справочника авто и отзывов NHTSA (Single Source of Truth).
 * Реализует стратегию «сначала кэш, потом сеть» с проверкой TTL и оффлайн-фолбэком.
 */
@Singleton
class VehicleCatalogRepositoryImpl @Inject constructor(
    private val vpicApi: NhtsaVpicApi,
    private val recallsApi: NhtsaRecallsApi,
    private val cacheDao: CatalogCacheDao,
    private val prefsDataStore: CachePreferencesDataStore
) : VehicleCatalogRepository {

    override fun observeMakes(forceRefresh: Boolean): Flow<AppResult<List<VehicleMake>>> = flow {
        val cachedEntities = cacheDao.getMakesOnce()
        val cachedMakes = cachedEntities.map { it.toDomain() }

        if (cachedMakes.isNotEmpty()) {
            emit(AppResult.Success(cachedMakes, isFromCache = true))
        } else {
            emit(AppResult.Loading)
        }

        val prefs = prefsDataStore.getSnapshot()
        val ttlMs = prefs.cacheTtlHours * MILLIS_PER_HOUR * MAKES_TTL_MULTIPLIER
        val lastSyncedAt = prefs.makesLastSyncedAtMs ?: cachedEntities.maxOfOrNull { it.cachedAtEpochMs }
        val isExpired = lastSyncedAt == null || (System.currentTimeMillis() - lastSyncedAt) > ttlMs

        if (forceRefresh || cachedMakes.isEmpty() || isExpired) {
            try {
                val response = vpicApi.getCarMakes()
                val now = System.currentTimeMillis()
                val entities = response.results
                    .distinctBy { it.makeId }
                    .map { it.toCachedEntity(now) }
                    .sortedBy { it.makeName }

                if (entities.isNotEmpty()) {
                    cacheDao.replaceMakes(entities)
                    prefsDataStore.updateMakesLastSyncedAt(now)
                    emit(AppResult.Success(entities.map { it.toDomain() }, isFromCache = false))
                } else if (cachedMakes.isEmpty()) {
                    emit(AppResult.Error("Сервер NHTSA вернул пустой список марок."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emit(AppResult.Error(e.toReadableNetworkMessage(), e))
            }
        }
    }.flowOn(Dispatchers.IO)

    override fun observeModelsForMake(
        makeName: String,
        forceRefresh: Boolean
    ): Flow<AppResult<List<VehicleModel>>> = flow {
        val normalizedKey = makeName.trim().uppercase(Locale.ROOT)
        if (normalizedKey.isEmpty()) {
            emit(AppResult.Success(emptyList()))
            return@flow
        }

        val cachedEntities = cacheDao.getModelsOnce(normalizedKey)
        val cachedModels = cachedEntities.map { it.toDomain() }

        if (cachedModels.isNotEmpty()) {
            emit(AppResult.Success(cachedModels, isFromCache = true))
        } else {
            emit(AppResult.Loading)
        }

        val prefs = prefsDataStore.getSnapshot()
        val ttlMs = prefs.cacheTtlHours * MILLIS_PER_HOUR * MAKES_TTL_MULTIPLIER
        val lastSynced = cacheDao.getModelsLastSyncedAt(normalizedKey)
        val isExpired = lastSynced == null || (System.currentTimeMillis() - lastSynced) > ttlMs

        if (forceRefresh || cachedModels.isEmpty() || isExpired) {
            try {
                val response = vpicApi.getModelsForMake(makeName.trim())
                val now = System.currentTimeMillis()
                val rawModels = response.results
                val exactModels = rawModels.filter {
                    it.makeName.trim().equals(makeName.trim(), ignoreCase = true)
                }
                val entities = (if (exactModels.isNotEmpty()) exactModels else rawModels)
                    .distinctBy { it.modelId }
                    .map { it.toCachedEntity(normalizedKey, now) }
                    .sortedBy { it.modelName }

                cacheDao.replaceModelsForMake(normalizedKey, entities)
                emit(AppResult.Success(entities.map { it.toDomain() }, isFromCache = false))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emit(AppResult.Error(e.toReadableNetworkMessage(), e))
            }
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun decodeVin(vin: String): AppResult<VinDecodedInfo> =
        withContext(Dispatchers.IO) {
            val cleanedVin = vin.trim().uppercase(Locale.ROOT)
            if (cleanedVin.length < 11) {
                return@withContext AppResult.Error("VIN должен содержать минимум 11 символов (обычно 17).")
            }
            try {
                val response = vpicApi.decodeVin(cleanedVin)
                val first = response.results.firstOrNull()
                    ?: return@withContext AppResult.Error("NHTSA не вернула данных по этому VIN.")

                if (first.make.isBlank() && first.model.isBlank()) {
                    val detail = first.errorText.takeIf { it.isNotBlank() }
                        ?: "Не удалось распознать автомобиль по указанному VIN."
                    return@withContext AppResult.Error(detail)
                }

                AppResult.Success(first.toDomain(cleanedVin), isFromCache = false)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppResult.Error(e.toReadableNetworkMessage(), e)
            }
        }

    override fun observeRecalls(
        make: String,
        model: String,
        year: Int,
        forceRefresh: Boolean
    ): Flow<AppResult<RecallFeed>> = flow {
        val vehicleKey = buildVehicleRecallKey(make, model, year)
        val cachedEntities = cacheDao.getRecallsOnce(vehicleKey)
        val syncMeta = cacheDao.getRecallSyncMeta(vehicleKey)
        val hasCachedSync = syncMeta != null || cachedEntities.isNotEmpty()

        if (hasCachedSync) {
            emit(
                AppResult.Success(
                    RecallFeed(
                        recalls = cachedEntities.map { it.toDomain() },
                        lastSyncedAtMs = syncMeta?.lastSyncedAtMs,
                        isFromCache = true
                    ),
                    isFromCache = true
                )
            )
        } else {
            emit(AppResult.Loading)
        }

        val prefs = prefsDataStore.getSnapshot()
        val ttlMs = prefs.cacheTtlHours * MILLIS_PER_HOUR
        val lastSyncedAt = syncMeta?.lastSyncedAtMs
        val isExpired = lastSyncedAt == null || (System.currentTimeMillis() - lastSyncedAt) > ttlMs

        if (forceRefresh || !hasCachedSync || isExpired) {
            try {
                val response = recallsApi.getRecallsByVehicle(
                    make = make.trim(),
                    model = model.trim(),
                    modelYear = year
                )
                val now = System.currentTimeMillis()
                // NHTSA API возвращает 400/404, если для указанной модели в США нет записей об отзывах.
                val entities = when {
                    response.isSuccessful -> {
                        response.body()?.results.orEmpty()
                            .map { it.toCachedEntity(vehicleKey, now) }
                    }
                    response.code() == 400 || response.code() == 404 -> emptyList()
                    else -> {
                        throw retrofit2.HttpException(response)
                    }
                }

                cacheDao.replaceRecallsForVehicle(vehicleKey, entities, now)
                emit(
                    AppResult.Success(
                        RecallFeed(
                            recalls = entities.map { it.toDomain() },
                            lastSyncedAtMs = now,
                            isFromCache = false
                        ),
                        isFromCache = false
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val readableError = e.toReadableNetworkMessage()
                if (hasCachedSync) {
                    emit(
                        AppResult.Success(
                            RecallFeed(
                                recalls = cachedEntities.map { it.toDomain() },
                                lastSyncedAtMs = syncMeta?.lastSyncedAtMs,
                                isFromCache = true,
                                syncErrorMessage = readableError
                            ),
                            isFromCache = true
                        )
                    )
                } else {
                    emit(AppResult.Error(readableError, e))
                }
            }
        }
    }.flowOn(Dispatchers.IO)

    override fun observeUserPreferences(): Flow<UserPreferences> = prefsDataStore.userPreferences

    override fun observeCacheStats(): Flow<CacheStats> = combine(
        cacheDao.observeMakesCount(),
        cacheDao.observeModelsCount(),
        cacheDao.observeRecallsCount(),
        prefsDataStore.userPreferences
    ) { makesCount, modelsCount, recallsCount, prefs ->
        CacheStats(
            makesCount = makesCount,
            modelsCount = modelsCount,
            recallsCount = recallsCount,
            makesLastSyncedAtMs = prefs.makesLastSyncedAtMs
        )
    }.flowOn(Dispatchers.IO)

    override suspend fun updateCurrency(symbol: String) {
        prefsDataStore.updateCurrencySymbol(symbol)
    }

    override suspend fun updateCacheTtlHours(hours: Int) {
        prefsDataStore.updateCacheTtlHours(hours)
    }

    override suspend fun updateThemeMode(mode: ThemeMode) {
        prefsDataStore.updateThemeMode(mode)
    }

    override suspend fun clearNetworkCache() {
        withContext(Dispatchers.IO) {
            cacheDao.clearNetworkCache()
            prefsDataStore.updateMakesLastSyncedAt(null)
        }
    }

    companion object {
        private const val MILLIS_PER_HOUR = 3_600_000L
        private const val MAKES_TTL_MULTIPLIER = 7L
    }
}
