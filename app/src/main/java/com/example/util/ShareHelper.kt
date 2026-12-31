package com.example.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import com.example.R

object ShareHelper {

    private const val WHATSAPP_PACKAGE = "com.whatsapp"
    private const val WHATSAPP_BUSINESS_PACKAGE = "com.whatsapp.w4b"

    /**
     * Shares a formatted currency calculation summary directly on WhatsApp if installed,
     * otherwise gracefully opens the standard Android Share Sheet.
     */
    fun shareOnWhatsAppOrChooser(context: Context, text: String): Boolean {
        return try {
            val installedWhatsApp = findInstalledWhatsAppPackage(context)
            if (installedWhatsApp != null) {
                val waIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    setPackage(installedWhatsApp)
                    putExtra(Intent.EXTRA_TEXT, text)
                }
                context.startActivity(waIntent)
                true
            } else {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.app_name))
                    putExtra(Intent.EXTRA_TEXT, text)
                }
                val chooser = Intent.createChooser(
                    shareIntent,
                    context.getString(R.string.action_share_whatsapp)
                )
                context.startActivity(chooser)
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun findInstalledWhatsAppPackage(context: Context): String? {
        val pm = context.packageManager
        return listOf(WHATSAPP_PACKAGE, WHATSAPP_BUSINESS_PACKAGE).firstOrNull { pkg ->
            try {
                pm.getPackageInfo(pkg, PackageManager.GET_ACTIVITIES)
                true
            } catch (_: PackageManager.NameNotFoundException) {
                false
            }
        }
    }
}
