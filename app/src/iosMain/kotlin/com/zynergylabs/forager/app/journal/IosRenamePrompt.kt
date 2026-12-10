package com.zynergylabs.forager.app.journal

import platform.UIKit.UIAlertAction
import platform.UIKit.UIAlertActionStyleCancel
import platform.UIKit.UIAlertActionStyleDefault
import platform.UIKit.UIAlertController
import platform.UIKit.UIAlertControllerStyleAlert
import platform.UIKit.UIApplication
import platform.UIKit.UITextAutocapitalizationType
import platform.UIKit.UITextField
import platform.UIKit.UIViewController

/**
 * "Rename track" as iPhone's own prompt (RECORD -339's words; the coder's form, accepted by the planner, RECORD -348): an
 * alert with one text field holding the current name (or, asked again after a failed save, what was typed, with "Couldn't
 * rename track." as the alert's message), its placeholder the start time as the title shows it, "Cancel" and "Save"; Save is always offered, since an empty field clears the name and the placeholder shows what the track will then
 * be called (Android's rule). Presented from the key window's top view controller. [onPresented] is the UI tests' hook.
 */
class IosRenamePrompt : RenamePrompt {
    @Suppress("DEPRECATION")
    override fun ask(text: String, placeholder: String, error: String?, onSave: (String) -> Unit) {
        var top: UIViewController = UIApplication.sharedApplication.keyWindow?.rootViewController ?: run {
            println("JOURNAL: no view controller to present the rename prompt from")
            return
        }
        while (true) top = top.presentedViewController ?: break
        // Never one rename alert over another (the follow-up): an older one still up is closed first, without its Save.
        if (top is UIAlertController && top.title == RENAME_TITLE) {
            val under = top.presentingViewController
            top.dismissViewControllerAnimated(false, null)
            if (under != null) top = under
        }
        // A failed save comes back with the message under the title (the owner, 2026-12-08: "Keep the prompt open, error inside").
        val alert = UIAlertController.alertControllerWithTitle(RENAME_TITLE, error, UIAlertControllerStyleAlert)
        alert.addTextFieldWithConfigurationHandler { field: UITextField? ->
            field?.text = text
            field?.placeholder = placeholder
            field?.autocapitalizationType = UITextAutocapitalizationType.UITextAutocapitalizationTypeSentences
            field?.clearButtonMode = platform.UIKit.UITextFieldViewMode.UITextFieldViewModeWhileEditing
        }
        alert.addAction(UIAlertAction.actionWithTitle(CANCEL_LABEL, UIAlertActionStyleCancel, null))
        val save = UIAlertAction.actionWithTitle(SAVE_LABEL, UIAlertActionStyleDefault) { _ ->
            val typed = (alert.textFields?.firstOrNull() as? UITextField)?.text.orEmpty()
            onSave(typed)
        }
        alert.addAction(save)
        alert.preferredAction = save
        top.presentViewController(alert, animated = true) { onPresented?.invoke() }
    }

    companion object {

        /** The UI tests' hook: called once the prompt is on screen. */
        var onPresented: (() -> Unit)? = null
    }
}
