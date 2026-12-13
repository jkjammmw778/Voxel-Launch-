package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.UUID

@Database(
    entities = [
        InstanceEntity::class,
        AccountEntity::class,
        InstalledModEntity::class,
        SavedServerEntity::class,
        CachedVersionEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class LauncherDatabase : RoomDatabase() {
    abstract fun instanceDao(): InstanceDao
    abstract fun accountDao(): AccountDao
    abstract fun installedModDao(): InstalledModDao
    abstract fun savedServerDao(): SavedServerDao
    abstract fun cachedVersionDao(): CachedVersionDao

    companion object {
        @Volatile
        private var INSTANCE: LauncherDatabase? = null

        fun getInstance(context: Context): LauncherDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(appContext: Context): LauncherDatabase {
            return Room.databaseBuilder(
                appContext,
                LauncherDatabase::class.java,
                "voxellaunch.db"
            )
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(Dispatchers.IO).launch {
                            seedInitialDefaults(getInstance(appContext))
                        }
                    }
                })
                .build()
        }

        private suspend fun seedInitialDefaults(db: LauncherDatabase) {
            if (db.instanceDao().countInstances() == 0) {
                db.instanceDao().insertInstance(
                    InstanceEntity(
                        name = "Vanilla Survival",
                        minecraftVersion = "1.21.4",
                        loader = "VANILLA",
                        allocatedRamMb = 1536,
                        renderer = "GL4ES",
                        resolutionWidth = 1024,
                        resolutionHeight = 600,
                        javaMajorVersion = 21,
                        lastPlayedAt = System.currentTimeMillis()
                    )
                )
                db.instanceDao().insertInstance(
                    InstanceEntity(
                        name = "Fabric Optimization",
                        minecraftVersion = "1.21.4",
                        loader = "FABRIC",
                        loaderVersion = "0.16.10",
                        allocatedRamMb = 1536,
                        renderer = "GL4ES",
                        resolutionWidth = 1024,
                        resolutionHeight = 600,
                        javaMajorVersion = 21
                    )
                )
                db.instanceDao().insertInstance(
                    InstanceEntity(
                        name = "Classic 1.12.2 Modded",
                        minecraftVersion = "1.12.2",
                        loader = "FORGE",
                        loaderVersion = "14.23.5.2860",
                        allocatedRamMb = 1280,
                        renderer = "GL4ES",
                        resolutionWidth = 1024,
                        resolutionHeight = 600,
                        javaMajorVersion = 8
                    )
                )
            }

            if (db.accountDao().countAccounts() == 0) {
                val defaultName = "Steve"
                val offlineUuid = UUID.nameUUIDFromBytes("OfflinePlayer:$defaultName".toByteArray()).toString()
                db.accountDao().insertAccount(
                    AccountEntity(
                        username = defaultName,
                        uuid = offlineUuid,
                        accountType = "OFFLINE"
                    )
                )
            }

            if (db.savedServerDao().countServers() == 0) {
                db.savedServerDao().insertServer(
                    SavedServerEntity(name = "Hypixel Network", host = "mc.hypixel.net", port = 25565)
                )
                db.savedServerDao().insertServer(
                    SavedServerEntity(name = "CubeCraft Games", host = "play.cubecraft.net", port = 25565)
                )
                db.savedServerDao().insertServer(
                    SavedServerEntity(name = "Wynncraft RPG", host = "play.wynncraft.com", port = 25565)
                )
                db.savedServerDao().insertServer(
                    SavedServerEntity(name = "2b2t Anarchy", host = "2b2t.org", port = 25565)
                )
            }
        }
    }
}
