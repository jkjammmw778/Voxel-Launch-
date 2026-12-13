package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AccountEntity
import com.example.data.local.InstanceEntity
import com.example.data.local.LauncherDatabase
import com.example.data.network.MinecraftServerPinger
import com.example.data.repository.LauncherRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("VoxelLaunch", appName)
    }

    @Test
    fun `buildJvmLaunchCommand formats fabric mainClass and memory flags`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = LauncherDatabase.getInstance(context)
        val repo = LauncherRepository(context, db)
        val instance = InstanceEntity(
            id = 42L,
            name = "Fabric Test",
            minecraftVersion = "1.21.4",
            loader = "FABRIC",
            allocatedRamMb = 3072,
            javaMajorVersion = 21
        )
        val account = AccountEntity(
            id = 1L,
            username = "Alex",
            uuid = "11111111-2222-3333-4444-555555555555"
        )

        val cmd = repo.buildJvmLaunchCommand(instance, account, modsCount = 4)
        assertTrue(cmd.contains("-Xmx3072M"))
        assertTrue(cmd.contains("net.fabricmc.loader.impl.launch.knot.KnotClient"))
        assertTrue(cmd.contains("--username \"Alex\""))
        assertTrue(cmd.contains("stagedMods=4"))
    }

    @Test
    fun `server pinger rejects blank host cleanly`() = runTest {
        val result = MinecraftServerPinger.pingServer("   ")
        assertFalse(result.isOnline)
    }
}
