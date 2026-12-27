package com.hacknyang.pvm.autofill

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.hacknyang.pvm.R
import com.hacknyang.pvm.session.UnlockResult
import com.hacknyang.pvm.ui.Warning
import com.hacknyang.pvm.ui.durationText

/** Why the vault did not open, on the small screens of autofill and passkeys. Null: the fingerprint did not fit. */
@Composable
internal fun UnlockTrouble(result: UnlockResult?) = Warning(
    when (result) {
        is UnlockResult.Wrong ->
            if (result.waitMs > 0) stringResource(R.string.autofill_wrong_wait, durationText((result.waitMs + 999) / 1000)) else stringResource(R.string.lock_wrong, result.failuresInARow)
        is UnlockResult.MustWait -> stringResource(R.string.lock_wait, durationText((result.remainingMs + 999) / 1000))
        UnlockResult.DeviceKeyUnavailable -> stringResource(R.string.autofill_device_key)
        UnlockResult.Damaged -> stringResource(R.string.autofill_damaged)
        else -> stringResource(R.string.bio_error_failed)
    },
)
