package kz.fueltracker.work

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import kz.fueltracker.MainActivity
import kz.fueltracker.R
import kz.fueltracker.data.repository.CarOverview
import kz.fueltracker.domain.DueState
import kz.fueltracker.ui.label

class MaintenanceNotifier(private val context: Context) {

    fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.channel_maintenance),
            NotificationManager.IMPORTANCE_DEFAULT,
        )
        NotificationManagerCompat.from(context).createNotificationChannel(channel)
    }

    /** Мерзімі жақындаған әр жұмысқа бір хабарландыру. Жұмыс жасалса, ескі хабарландыру алынады. */
    @SuppressLint("MissingPermission") // areNotificationsEnabled() рұқсатты да тексереді
    fun show(overview: CarOverview) {
        val manager = NotificationManagerCompat.from(context)
        val carTag = "car-${overview.car.id}"
        val carName = overview.car.name.ifBlank { context.getString(R.string.my_car) }

        for (item in overview.maintenance) {
            val id = item.plan.type.ordinal
            val due = item.status.state == DueState.SOON || item.status.state == DueState.OVERDUE
            if (!item.plan.enabled || !due) {
                manager.cancel(carTag, id)
                continue
            }
            if (!manager.areNotificationsEnabled()) continue

            val work = context.getString(item.plan.type.label())
            val text = if (item.status.state == DueState.OVERDUE) {
                R.string.notification_overdue
            } else {
                R.string.notification_soon
            }
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_fuel)
                .setContentTitle("$carName: $work")
                .setContentText(context.getString(text))
                .setContentIntent(openApp())
                .setAutoCancel(true)
                .build()
            manager.notify(carTag, id, notification)
        }
    }

    private fun openApp(): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private companion object {
        const val CHANNEL_ID = "maintenance"
    }
}
