package app.aresbot.sms.sms

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.telephony.SubscriptionManager
import app.aresbot.sms.R

/** [slot] is zero based; people see it as SIM 1 or SIM 2. */
data class Sim(val subscriptionId: Int, val slot: Int, val operator: String, val country: String)

fun Context.hasPermission(permission: String) =
    checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

fun activeSims(context: Context): List<Sim> {
    if (!context.hasPermission(Manifest.permission.READ_PHONE_STATE)) return emptyList()
    val manager = context.getSystemService(SubscriptionManager::class.java) ?: return emptyList()
    return try {
        manager.activeSubscriptionInfoList.orEmpty()
            .map { Sim(it.subscriptionId, it.simSlotIndex, it.carrierName?.toString().orEmpty(), it.countryIso.orEmpty()) }
            .sortedBy { it.slot }
    } catch (_: SecurityException) {
        emptyList()
    } catch (_: UnsupportedOperationException) {
        emptyList()
    }
}

// Keyed by subscription id: a new SIM in the same slot never inherits the old number.
private fun numbers(context: Context) = context.getSharedPreferences("sims", Context.MODE_PRIVATE)

fun savedNumber(context: Context, subscriptionId: Int): String? =
    numbers(context).getString("number_$subscriptionId", null)

fun saveNumber(context: Context, subscriptionId: Int, number: String?) {
    numbers(context).edit().putString("number_$subscriptionId", number).apply()
}

fun simLabel(context: Context, sims: List<Sim>, subscriptionId: Int): String {
    val sim = sims.firstOrNull { it.subscriptionId == subscriptionId }
        ?: return context.getString(R.string.sim_unknown)
    return listOfNotNull(
        context.getString(R.string.sim_name, sim.slot + 1),
        savedNumber(context, subscriptionId),
    ).joinToString(" · ")
}
