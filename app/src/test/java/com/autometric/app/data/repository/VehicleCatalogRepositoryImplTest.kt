package com.autometric.app.data.repository

import app.cash.turbine.test
import com.autometric.app.data.local.CachedMakeEntity
import com.autometric.app.data.local.CachedRecallEntity
import com.autometric.app.data.local.CachePreferencesDataStore
import com.autometric.app.data.local.CatalogCacheDao
import com.autometric.app.data.local.RecallSyncMetaEntity
import com.autometric.app.data.remote.NhtsaRecallsApi
import com.autometric.app.data.remote.NhtsaVpicApi
import com.autometric.app.data.remote.dto.MakeDto
import com.autometric.app.data.remote.dto.MakeListResponseDto
import com.autometric.app.data.remote.dto.ModelDto
import com.autometric.app.data.remote.dto.ModelListResponseDto
import com.autometric.app.data.remote.dto.VinDecodeResponseDto
import com.autometric.app.data.remote.dto.VinDecodedItemDto
import com.autometric.app.domain.model.FuelType
import com.autometric.app.domain.model.UserPreferences
import com.autometric.app.domain.util.AppResult
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.net.UnknownHostException

class VehicleCatalogRepositoryImplTest {

    private lateinit var vpicApi: NhtsaVpicApi
    private lateinit var recallsApi: NhtsaRecallsApi
    private lateinit var cacheDao: CatalogCacheDao
    private lateinit var prefsDataStore: CachePreferencesDataStore
    private lateinit var repository: VehicleCatalogRepositoryImpl

    @Before
    fun setUp() {
        vpicApi = mockk()
        recallsApi = mockk()
        cacheDao = mockk(relaxed = true)
        prefsDataStore = mockk(relaxed = true)
        coEvery { prefsDataStore.userPreferences } returns flowOf(UserPreferences())
        repository = VehicleCatalogRepositoryImpl(
            vpicApi = vpicApi,
            recallsApi = recallsApi,
            cacheDao = cacheDao,
            prefsDataStore = prefsDataStore
        )
    }

    @Test
    fun `observeMakes emits cached data without hitting network when TTL is valid`() = runTest {
        val now = System.currentTimeMillis()
        coEvery { cacheDao.getMakesOnce() } returns listOf(
            CachedMakeEntity(makeId = 482, makeName = "Toyota", cachedAtEpochMs = now)
        )
        coEvery { prefsDataStore.getSnapshot() } returns UserPreferences(
            cacheTtlHours = 24,
            makesLastSyncedAtMs = now - 60_000L
        )

        repository.observeMakes(forceRefresh = false).test {
            val first = awaitItem()
            assertTrue(first is AppResult.Success)
            val success = first as AppResult.Success
            assertTrue(success.isFromCache)
            assertEquals("Toyota", success.data.single().name)
            awaitComplete()
        }

        coVerify(exactly = 0) { vpicApi.getCarMakes() }
    }

    @Test
    fun `observeMakes emits cache first then updates from network when expired`() = runTest {
        val expiredTs = 1_000L
        coEvery { cacheDao.getMakesOnce() } returns listOf(
            CachedMakeEntity(makeId = 482, makeName = "Toyota", cachedAtEpochMs = expiredTs)
        )
        coEvery { prefsDataStore.getSnapshot() } returns UserPreferences(
            cacheTtlHours = 24,
            makesLastSyncedAtMs = expiredTs
        )
        coEvery { vpicApi.getCarMakes() } returns MakeListResponseDto(
            count = 2,
            results = listOf(
                MakeDto(482, "TOYOTA"),
                MakeDto(441, "TESLA")
            )
        )

        repository.observeMakes(forceRefresh = false).test {
            val cached = awaitItem() as AppResult.Success
            assertTrue(cached.isFromCache)
            assertEquals(1, cached.data.size)

            val fresh = awaitItem() as AppResult.Success
            assertFalse(fresh.isFromCache)
            assertEquals(listOf("Tesla", "Toyota"), fresh.data.map { it.name })
            awaitComplete()
        }

        coVerify(exactly = 1) { cacheDao.replaceMakes(any()) }
    }

    @Test
    fun `observeMakes emits Loading then Error when cache is empty and network fails`() = runTest {
        coEvery { cacheDao.getMakesOnce() } returns emptyList()
        coEvery { prefsDataStore.getSnapshot() } returns UserPreferences()
        coEvery { vpicApi.getCarMakes() } throws UnknownHostException("offline")

        repository.observeMakes(forceRefresh = false).test {
            assertTrue(awaitItem() is AppResult.Loading)
            val error = awaitItem()
            assertTrue(error is AppResult.Error)
            awaitComplete()
        }
    }

    @Test
    fun `observeRecalls keeps cached recalls and exposes warning when offline`() = runTest {
        val vehicleKey = "2018_HONDA_ACCORD"
        val expiredTs = 1_000L
        coEvery { cacheDao.getRecallsOnce(vehicleKey) } returns listOf(
            CachedRecallEntity(
                id = 1L,
                vehicleKey = vehicleKey,
                campaignNumber = "18V123000",
                reportDate = "2018-05-10",
                component = "FUEL SYSTEM",
                summary = "Fuel pump check",
                consequence = "Engine stall",
                remedy = "Replace module",
                cachedAtEpochMs = expiredTs
            )
        )
        coEvery { cacheDao.getRecallSyncMeta(vehicleKey) } returns RecallSyncMetaEntity(
            vehicleKey = vehicleKey,
            lastSyncedAtMs = expiredTs,
            recallCount = 1
        )
        coEvery { prefsDataStore.getSnapshot() } returns UserPreferences(cacheTtlHours = 24)
        coEvery { recallsApi.getRecallsByVehicle("Honda", "Accord", 2018) } throws UnknownHostException("no net")

        repository.observeRecalls("Honda", "Accord", 2018).test {
            val first = awaitItem() as AppResult.Success
            assertTrue(first.isFromCache)
            assertEquals(1, first.data.recalls.size)

            val offlineFallback = awaitItem() as AppResult.Success
            assertTrue(offlineFallback.isFromCache)
            assertEquals(1, offlineFallback.data.recalls.size)
            assertNotNull(offlineFallback.data.syncErrorMessage)
            awaitComplete()
        }
    }

    @Test
    fun `observeRecalls treats 404 from NHTSA as zero recalls and caches sync meta`() = runTest {
        val vehicleKey = "2021_LADA_VESTA"
        coEvery { cacheDao.getRecallsOnce(vehicleKey) } returns emptyList()
        coEvery { cacheDao.getRecallSyncMeta(vehicleKey) } returns null
        coEvery { prefsDataStore.getSnapshot() } returns UserPreferences()
        coEvery { recallsApi.getRecallsByVehicle("Lada", "Vesta", 2021) } returns Response.error(
            404,
            """{"Count":0,"Message":"No results"}""".toResponseBody("application/json".toMediaType())
        )

        repository.observeRecalls("Lada", "Vesta", 2021).test {
            assertTrue(awaitItem() is AppResult.Loading)
            val result = awaitItem() as AppResult.Success
            assertFalse(result.isFromCache)
            assertTrue(result.data.recalls.isEmpty())
            awaitComplete()
        }

        coVerify(exactly = 1) {
            cacheDao.replaceRecallsForVehicle(vehicleKey, emptyList(), any())
        }
    }

    @Test
    fun `decodeVin rejects short VIN locally and maps valid VIN response`() = runTest {
        val invalidResult = repository.decodeVin("12345")
        assertTrue(invalidResult is AppResult.Error)
        coVerify(exactly = 0) { vpicApi.decodeVin(any()) }

        coEvery { vpicApi.decodeVin("1HGCM82633A004352") } returns VinDecodeResponseDto(
            count = 1,
            results = listOf(
                VinDecodedItemDto(
                    make = "HONDA",
                    model = "Accord",
                    modelYear = "2003",
                    displacementL = "2.4",
                    engineCylinders = "4",
                    fuelTypePrimary = "Gasoline"
                )
            )
        )

        val validResult = repository.decodeVin("1hgcm82633a004352") as AppResult.Success
        assertEquals("Honda", validResult.data.make)
        assertEquals("Accord", validResult.data.model)
        assertEquals(2003, validResult.data.year)
        assertEquals("2.4 л • 4 цил.", validResult.data.engineInfo)
        assertEquals(FuelType.AI_95, validResult.data.fuelType)
    }

    @Test
    fun `observeModelsForMake filters out partial make matches when exact matches exist`() = runTest {
        coEvery { cacheDao.getModelsOnce("OPEL") } returns emptyList()
        coEvery { cacheDao.getModelsLastSyncedAt("OPEL") } returns null
        coEvery { prefsDataStore.getSnapshot() } returns UserPreferences()
        coEvery { vpicApi.getModelsForMake("Opel") } returns ModelListResponseDto(
            count = 2,
            results = listOf(
                ModelDto(modelId = 1, makeName = "Opel", modelName = "Ampera"),
                ModelDto(modelId = 2, makeName = "PROPEL ", modelName = "Scooter")
            )
        )

        repository.observeModelsForMake("Opel").test {
            assertTrue(awaitItem() is AppResult.Loading)
            val result = awaitItem() as AppResult.Success
            assertEquals(listOf("Ampera"), result.data.map { it.name })
            awaitComplete()
        }
    }
}
