package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface InstanceDao {
    @Query("SELECT * FROM instances ORDER BY lastPlayedAt DESC, createdAt DESC")
    fun observeInstances(): Flow<List<InstanceEntity>>

    @Query("SELECT * FROM instances WHERE id = :id")
    suspend fun getInstanceById(id: Long): InstanceEntity?

    @Query("SELECT COUNT(*) FROM instances")
    suspend fun countInstances(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInstance(instance: InstanceEntity): Long

    @Update
    suspend fun updateInstance(instance: InstanceEntity)

    @Query("DELETE FROM instances WHERE id = :id")
    suspend fun deleteInstanceById(id: Long)
}

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts ORDER BY lastUsedAt DESC")
    fun observeAccounts(): Flow<List<AccountEntity>>

    @Query("SELECT COUNT(*) FROM accounts")
    suspend fun countAccounts(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccount(account: AccountEntity): Long

    @Update
    suspend fun updateAccount(account: AccountEntity)

    @Query("DELETE FROM accounts WHERE id = :id")
    suspend fun deleteAccountById(id: Long)
}

@Dao
interface InstalledModDao {
    @Query("SELECT * FROM installed_mods WHERE instanceId = :instanceId ORDER BY installedAt DESC")
    fun observeModsForInstance(instanceId: Long): Flow<List<InstalledModEntity>>

    @Query("SELECT * FROM installed_mods ORDER BY installedAt DESC")
    fun observeAllMods(): Flow<List<InstalledModEntity>>

    @Query("SELECT * FROM installed_mods WHERE instanceId = :instanceId")
    suspend fun getModsForInstance(instanceId: Long): List<InstalledModEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMod(mod: InstalledModEntity): Long

    @Update
    suspend fun updateMod(mod: InstalledModEntity)

    @Query("DELETE FROM installed_mods WHERE id = :id")
    suspend fun deleteModById(id: Long)

    @Query("DELETE FROM installed_mods WHERE instanceId = :instanceId")
    suspend fun deleteModsForInstance(instanceId: Long)
}

@Dao
interface SavedServerDao {
    @Query("SELECT * FROM saved_servers ORDER BY id ASC")
    fun observeServers(): Flow<List<SavedServerEntity>>

    @Query("SELECT COUNT(*) FROM saved_servers")
    suspend fun countServers(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertServer(server: SavedServerEntity): Long

    @Update
    suspend fun updateServer(server: SavedServerEntity)

    @Query("DELETE FROM saved_servers WHERE id = :id")
    suspend fun deleteServerById(id: Long)
}

@Dao
interface CachedVersionDao {
    @Query("SELECT * FROM cached_versions ORDER BY sortOrder ASC")
    fun observeVersions(): Flow<List<CachedVersionEntity>>

    @Query("DELETE FROM cached_versions")
    suspend fun clearAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(versions: List<CachedVersionEntity>)
}
