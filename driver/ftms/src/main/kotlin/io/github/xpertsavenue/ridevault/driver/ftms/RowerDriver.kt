package io.github.xpertsavenue.ridevault.driver.ftms

import io.github.xpertsavenue.ridevault.device.BikeComputerDriver
import io.github.xpertsavenue.ridevault.device.BikeComputerSession
import io.github.xpertsavenue.ridevault.device.Capability
import io.github.xpertsavenue.ridevault.device.DeviceInfo
import io.github.xpertsavenue.ridevault.device.DeviceModel
import io.github.xpertsavenue.ridevault.device.DeviceRef
import io.github.xpertsavenue.ridevault.device.DeviceSetting
import io.github.xpertsavenue.ridevault.device.GattChannel
import io.github.xpertsavenue.ridevault.device.GattProfile
import io.github.xpertsavenue.ridevault.device.RowerData
import io.github.xpertsavenue.ridevault.device.RowingSession
import io.github.xpertsavenue.ridevault.device.ScanInfo
import io.github.xpertsavenue.ridevault.device.SyncEvent
import io.github.xpertsavenue.ridevault.model.RideKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.mapNotNull

/**
 * Rudergerät "(FTMS) RW-3863": sendet seine Messwerte über den Bluetooth-Standarddienst Fitness Machine Service.
 * Das Gerät wird nur gelesen; es gibt nichts abzurufen oder einzustellen.
 */
class RowerDriver : BikeComputerDriver {
    override val id = "ftms-rower"
    override val displayName = "Rower"

    // Nur lesen: Rower Data meldet per Notify, einen Schreibkanal braucht es nicht
    override val gattProfile = GattProfile(
        serviceContains = RowerProtocol.SERVICE,
        notifyContains = RowerProtocol.ROWER_DATA,
        writeContains = "",
    )

    override fun identify(scan: ScanInfo): DeviceModel? {
        val name = scan.name ?: return null
        return if (name.contains(SUPPORTED_NAME, ignoreCase = true)) DeviceModel("FTMS", SUPPORTED_NAME) else null
    }

    override fun open(device: DeviceRef, channel: GattChannel): BikeComputerSession = RowerSession(channel)

    companion object {
        /** Das einzige unterstützte Gerät; erkannt am Bluetooth-Namen. */
        const val SUPPORTED_NAME = "RW-3863"
    }
}

class RowerSession(private val channel: GattChannel) : BikeComputerSession, RowingSession {
    override val capabilities: Set<Capability> = emptySet()

    override suspend fun deviceInfo(): DeviceInfo {
        suspend fun read(short: String) = channel.readValue("0000$short-0000-1000-8000-00805f9b34fb")
            ?.toString(Charsets.UTF_8)?.trim { it <= ' ' }?.takeIf { it.isNotEmpty() }
        return DeviceInfo(
            batteryPercent = null,
            firmware = read("2a28"),
            firmwareDate = null,
            hardware = read("2a27") ?: read("2a24"),
            manufacturer = read("2a29"),
            serial = read("2a25"),
        )
    }

    override fun syncRides(isKnown: suspend (RideKey) -> Boolean): Flow<SyncEvent> = emptyFlow()

    override suspend fun apply(setting: DeviceSetting) = throw UnsupportedOperationException("Rower has no settings")

    override fun rowerData(): Flow<RowerData> = channel.notifications.mapNotNull { RowerProtocol.decode(it) }
}
