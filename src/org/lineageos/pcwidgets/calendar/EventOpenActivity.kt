package org.lineageos.pcwidgets.calendar

import android.app.Activity
import android.content.Intent
import android.os.Bundle

/** Opens a tapped agenda event in the calendar app and closes at once, with no window of its own. */
class EventOpenActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val event = Intent(Intent.ACTION_VIEW, intent.data).putExtras(intent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { startActivity(event) }
        finish()
    }
}
