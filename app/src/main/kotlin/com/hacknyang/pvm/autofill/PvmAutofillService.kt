package com.hacknyang.pvm.autofill

import android.app.PendingIntent
import android.app.assist.AssistStructure
import android.content.Intent
import android.os.Build
import android.os.CancellationSignal
import android.service.autofill.AutofillService
import android.service.autofill.Dataset
import android.service.autofill.FillCallback
import android.service.autofill.FillRequest
import android.service.autofill.FillResponse
import android.service.autofill.SaveCallback
import android.service.autofill.SaveRequest
import android.view.View
import android.view.autofill.AutofillId
import android.widget.RemoteViews
import com.hacknyang.pvm.R

/**
 * Android's autofill: when a login form appears in another app or a browser, offers one line,
 * "금고냥으로 채우기". Nothing from the vault is read here and the vault is not opened: tapping the
 * line starts [FillActivity], which asks for the fingerprint or the vault password, lets the person
 * pick an item and hands back only that item's id and password. Saving new logins is not offered.
 */
class PvmAutofillService : AutofillService() {

    override fun onFillRequest(request: FillRequest, cancellationSignal: CancellationSignal, callback: FillCallback) {
        val structure = request.fillContexts.lastOrNull()?.structure ?: return callback.onSuccess(null)
        val target = FormParser.parse(structure)
        // Never fill into this app's own screens (their fields also opt out of autofill), and only
        // when there is a password field to fill.
        val own = structure.activityComponent.className.let { it.startsWith("com.hacknyang.pvm.ui.") || it.startsWith("com.hacknyang.pvm.autofill.") }
        if (target == null || own) return callback.onSuccess(null)

        val intent = Intent(this, FillActivity::class.java)
            .putExtra(FillActivity.EXTRA_USERNAME_IDS, target.usernameIds.toTypedArray())
            .putExtra(FillActivity.EXTRA_PASSWORD_IDS, target.passwordIds.toTypedArray())
            .putExtra(FillActivity.EXTRA_WEB_DOMAIN, target.webDomain)
            .putExtra(FillActivity.EXTRA_WEB_SCHEME, target.webScheme)
            .putExtra(FillActivity.EXTRA_PACKAGE, target.packageName)
        // Each request gets its own PendingIntent: a later form must not reuse an earlier one's fields.
        val sender = PendingIntent.getActivity(
            this, request.id, intent,
            PendingIntent.FLAG_CANCEL_CURRENT or PendingIntent.FLAG_MUTABLE,
        ).intentSender

        val views = RemoteViews(packageName, R.layout.autofill_item).apply {
            setTextViewText(R.id.autofill_text, getString(R.string.autofill_offer))
        }
        val ids = target.usernameIds + target.passwordIds
        // The menu-presentation builder is deprecated from Android 13 but works on every version this app supports.
        @Suppress("DEPRECATION")
        val dataset = Dataset.Builder(views).apply {
            for (id in ids) setValue(id, null)
            setAuthentication(sender)
        }.build()
        callback.onSuccess(FillResponse.Builder().addDataset(dataset).build())
    }

    override fun onSaveRequest(request: SaveRequest, callback: SaveCallback) {
        // No SaveInfo is ever sent, so this is not called; answer it anyway without reading anything.
        callback.onSuccess()
    }
}

/** The fields of one login form, and where it is. */
data class FormTarget(
    val usernameIds: List<AutofillId>,
    val passwordIds: List<AutofillId>,
    val webDomain: String?,
    val webScheme: String?,
    val packageName: String,
)

object FormParser {
    fun parse(structure: AssistStructure): FormTarget? {
        val fields = ArrayList<SeenField<AutofillId>>()
        // A frame says its own address; everything else belongs to the page around it.
        fun visit(node: AssistStructure.ViewNode, outerDomain: String?, outerScheme: String?) {
            val own = node.webDomain?.takeIf { it.isNotBlank() }
            val domain = own ?: outerDomain
            val scheme = if (own == null) outerScheme else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) node.webScheme else null
            val id = node.autofillId
            if (id != null && node.autofillType == View.AUTOFILL_TYPE_TEXT && node.visibility == View.VISIBLE) {
                fields += SeenField(id, LoginForms.kindOf(facts(node)), domain, scheme, node.isFocused)
            }
            for (i in 0 until node.childCount) visit(node.getChildAt(i), domain, scheme)
        }
        for (i in 0 until structure.windowNodeCount) visit(structure.getWindowNodeAt(i).rootViewNode, null, null)
        val form = LoginForms.pick(fields) ?: return null
        return FormTarget(form.usernames, form.passwords, form.domain, form.scheme, structure.activityComponent.packageName)
    }

    private fun facts(node: AssistStructure.ViewNode): FieldFacts {
        val html = node.htmlInfo?.takeIf { it.tag.equals("input", ignoreCase = true) }
        return FieldFacts(
            hints = node.autofillHints?.toList().orEmpty(),
            inputType = node.inputType,
            htmlType = html?.attributes?.firstOrNull { it.first.equals("type", ignoreCase = true) }?.second,
            names = listOfNotNull(node.idEntry, node.hint, node.contentDescription?.toString()),
        )
    }
}
