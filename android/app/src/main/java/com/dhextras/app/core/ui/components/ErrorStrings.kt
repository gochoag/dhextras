package com.dhextras.app.core.ui.components

import androidx.annotation.StringRes
import com.dhextras.app.R
import com.dhextras.app.core.domain.AppError

@StringRes
fun AppError.toSpanishMessageRes(): Int = when (this) {
    AppError.InvalidCredentials -> R.string.error_invalid_credentials
    AppError.AccountDisabled -> R.string.error_account_disabled
    AppError.SessionExpired -> R.string.error_session_expired
    AppError.NoInternet -> R.string.error_no_internet
    AppError.ServerUnavailable -> R.string.error_server_unavailable
    is AppError.RateLimited -> R.string.error_rate_limited
    AppError.PastMonthLocked -> R.string.error_past_month_locked
    AppError.FutureDateNotAllowed -> R.string.error_future_date
    AppError.InvalidLotCode -> R.string.error_invalid_lot
    AppError.DuplicateUsername -> R.string.error_duplicate_username
    AppError.NotFound -> R.string.error_not_found
    AppError.Forbidden -> R.string.error_forbidden
    AppError.InvalidFullName -> R.string.error_fullname_invalid
    AppError.InvalidUsername -> R.string.error_username_invalid
    AppError.InvalidPassword -> R.string.error_password_invalid
    AppError.LoginFieldsRequired -> R.string.error_login_required
    AppError.EmptyLots -> R.string.editor_error_no_lots
    AppError.TooManyLots -> R.string.editor_lot_error_max
    AppError.MissingTargetWorker -> R.string.admin_error_select_worker
    AppError.Unexpected -> R.string.error_generic
}
