package com.jpweytjens.barberfish.screens

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle

/** Opens Barberfish's page in the Karoo extension store. */
fun Context.storeIntent(): Intent =
    Intent("io.hammerhead.action.APP_INFO").putExtra("packageName", packageName)

/**
 * The update banner's tap target. The Karoo starts a banner's action by name alone, without extras,
 * so the banner names this activity, which opens the store page for our package and closes.
 */
class OpenStoreActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // In the store's own task, so this one ends empty and the next tap starts it afresh.
        startActivity(storeIntent().addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        finish()
    }

    companion object {
        const val ACTION = "com.jpweytjens.barberfish.action.OPEN_STORE"
    }
}
