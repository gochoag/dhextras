package com.dhextras.app.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.dhextras.app.R
import com.dhextras.app.core.domain.LotCode
import com.dhextras.app.core.domain.SyncBadgeStatus
import com.dhextras.app.core.ui.theme.DhColors
import com.dhextras.app.core.ui.theme.DhTextStyles
import com.dhextras.app.core.ui.theme.LocalWorldPalette
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun CalmStatusBadge(
    status: SyncBadgeStatus,
    compact: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val bg: Color
    val ink: Color
    val border: Color
    val icon: ImageVector
    val labelRes: Int

    when (status) {
        SyncBadgeStatus.SYNCED -> {
            bg = DhColors.PrimaryContainer
            ink = DhColors.OnPrimaryContainer
            border = DhColors.Primary
            icon = DhIcons.Check
            labelRes = R.string.status_synced
        }
        SyncBadgeStatus.OFFLINE -> {
            bg = DhColors.WarningBg
            ink = DhColors.WarningInk
            border = DhColors.WarningBorder
            icon = DhIcons.Exclamation
            labelRes = R.string.status_offline
        }
        SyncBadgeStatus.ERROR -> {
            bg = DhColors.ErrorContainer
            ink = DhColors.OnErrorContainer
            border = DhColors.Error
            icon = DhIcons.Cross
            labelRes = R.string.status_error
        }
    }

    val shape = RoundedCornerShape(8.dp)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(bg)
            .border(1.5.dp, border, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = if (compact) 8.dp else 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = ink,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = stringResource(labelRes),
            style = if (compact) DhTextStyles.LabelCompact else DhTextStyles.LabelMedium,
            color = ink,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
fun PrimaryActionButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 64.dp,
    containerColor: Color = LocalWorldPalette.current.accent,
    contentColor: Color = LocalWorldPalette.current.onAccent,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = height),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = containerColor.copy(alpha = 0.50f),
            disabledContentColor = contentColor.copy(alpha = 0.85f),
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = text,
            style = if (height >= 64.dp) DhTextStyles.TitleLarge else DhTextStyles.TitleMedium,
            maxLines = 2,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun TonalActionButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 60.dp,
    containerColor: Color = LocalWorldPalette.current.accentContainer,
    contentColor: Color = LocalWorldPalette.current.onAccentContainer,
    borderColor: Color = LocalWorldPalette.current.accent,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = height),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(2.dp, if (enabled) borderColor else borderColor.copy(alpha = 0.45f)),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = containerColor.copy(alpha = 0.55f),
            disabledContentColor = contentColor.copy(alpha = 0.55f),
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = text,
            style = DhTextStyles.TitleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun OutlinedActionButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 54.dp,
    borderColor: Color = LocalWorldPalette.current.outline,
    contentColor: Color = LocalWorldPalette.current.ink,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.defaultMinSize(minHeight = height),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(2.dp, if (enabled) borderColor else borderColor.copy(alpha = 0.45f)),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = DhColors.SurfaceContainer,
            contentColor = contentColor,
        ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            style = DhTextStyles.LabelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun DangerOutlinedButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 54.dp,
) {
    OutlinedActionButton(
        text = text,
        icon = icon,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        height = height,
        borderColor = DhColors.Error,
        contentColor = DhColors.Error,
    )
}

@Composable
fun DangerFilledButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 54.dp,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = height),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = DhColors.Error,
            contentColor = DhColors.OnError,
        ),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            style = DhTextStyles.LabelLarge,
            maxLines = 1,
        )
    }
}

@Composable
fun LabeledTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    leadingIcon: ImageVector? = null,
) {
    val palette = LocalWorldPalette.current
    val shape = RoundedCornerShape(12.dp)
    val minHeight = if (compact) 48.dp else 58.dp
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp),
    ) {
        Text(
            text = label,
            style = if (compact) DhTextStyles.LabelCompact else DhTextStyles.TitleMedium,
            color = if (compact) palette.inkVariant else palette.ink,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = minHeight)
                .clip(shape)
                .background(DhColors.SurfaceContainer)
                .border(2.dp, palette.outline, shape)
                .padding(horizontal = if (compact) 10.dp else 14.dp, vertical = if (compact) 8.dp else 12.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = palette.inkVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = if (compact) DhTextStyles.Body else DhTextStyles.Input,
                            color = palette.inkVariant.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = true,
                        textStyle = (if (compact) DhTextStyles.Body else DhTextStyles.Input).copy(
                            color = palette.ink,
                        ),
                        cursorBrush = SolidColor(palette.accent),
                        visualTransformation = visualTransformation,
                        keyboardOptions = keyboardOptions,
                        keyboardActions = keyboardActions,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
fun ErrorAlertBox(
    message: String,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(DhColors.ErrorContainer)
            .border(2.dp, DhColors.Error, shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = DhIcons.Exclamation,
            contentDescription = null,
            tint = DhColors.OnErrorContainer,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = message,
            style = DhTextStyles.LabelMedium,
            color = DhColors.OnErrorContainer,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
fun MonthNavigatorBar(
    yearMonth: YearMonth,
    canGoNext: Boolean,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalWorldPalette.current
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .clip(shape)
                .background(DhColors.SurfaceContainer)
                .border(2.dp, palette.outline, shape)
                .clickable(onClick = onPreviousMonth)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Icon(
                imageVector = DhIcons.ChevronLeft,
                contentDescription = null,
                tint = palette.ink,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = stringResource(R.string.month_prev),
                style = DhTextStyles.LabelMedium,
                color = palette.ink,
                maxLines = 1,
                softWrap = false,
            )
        }

        Text(
            text = "${spanishMonthLabel(yearMonth.month)} ${yearMonth.year}",
            style = DhTextStyles.LabelLarge.copy(fontFeatureSettings = "tnum"),
            color = palette.ink,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )

        // Hidden in place on current month so month label stays optically centered.
        Row(
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .then(
                    if (canGoNext) {
                        Modifier
                            .clip(shape)
                            .background(DhColors.SurfaceContainer)
                            .border(2.dp, palette.outline, shape)
                            .clickable(onClick = onNextMonth)
                    } else {
                        Modifier
                            .alpha(0f)
                            .clearAndSetSemantics {}
                    },
                )
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = stringResource(R.string.month_next),
                style = DhTextStyles.LabelMedium,
                color = palette.ink,
                maxLines = 1,
                softWrap = false,
            )
            Icon(
                imageVector = DhIcons.ChevronRight,
                contentDescription = null,
                tint = palette.ink,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
fun UndoSnackbarBanner(
    message: String,
    canUndo: Boolean,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        shape = RoundedCornerShape(12.dp),
        color = DhColors.OnSurface,
        shadowElevation = 8.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = message,
                style = DhTextStyles.LabelLarge,
                color = DhColors.Surface,
                modifier = Modifier.weight(1f),
            )
            if (canUndo) {
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onUndo)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.action_undo),
                        style = DhTextStyles.LabelLarge,
                        color = DhColors.SnackbarAction,
                    )
                }
            }
        }
    }
}

@Composable
fun SeniorConfirmDialog(
    title: String,
    body: String,
    confirmText: String,
    confirmIcon: ImageVector,
    isDestructive: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalWorldPalette.current
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(DhColors.SurfaceContainer)
                .border(2.dp, palette.outline, RoundedCornerShape(16.dp))
                .padding(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = title,
                style = DhTextStyles.TitleLarge,
                color = palette.ink,
            )
            Text(
                text = body,
                style = DhTextStyles.Body,
                color = palette.inkVariant,
            )
            Spacer(Modifier.height(2.dp))
            if (isDestructive) {
                DangerFilledButton(
                    text = confirmText,
                    icon = confirmIcon,
                    onClick = onConfirm,
                )
            } else {
                PrimaryActionButton(
                    text = confirmText,
                    icon = confirmIcon,
                    onClick = onConfirm,
                    height = 56.dp,
                )
            }
            OutlinedActionButton(
                text = stringResource(R.string.action_cancel),
                icon = DhIcons.Cross,
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
fun spanishMonthLabel(month: java.time.Month): String = when (month) {
    java.time.Month.JANUARY -> stringResource(R.string.month_january)
    java.time.Month.FEBRUARY -> stringResource(R.string.month_february)
    java.time.Month.MARCH -> stringResource(R.string.month_march)
    java.time.Month.APRIL -> stringResource(R.string.month_april)
    java.time.Month.MAY -> stringResource(R.string.month_may)
    java.time.Month.JUNE -> stringResource(R.string.month_june)
    java.time.Month.JULY -> stringResource(R.string.month_july)
    java.time.Month.AUGUST -> stringResource(R.string.month_august)
    java.time.Month.SEPTEMBER -> stringResource(R.string.month_september)
    java.time.Month.OCTOBER -> stringResource(R.string.month_october)
    java.time.Month.NOVEMBER -> stringResource(R.string.month_november)
    java.time.Month.DECEMBER -> stringResource(R.string.month_december)
}

@Composable
fun formatSpanishWeekdayDate(workDate: LocalDate): String {
    val weekdayRes = when (workDate.dayOfWeek) {
        DayOfWeek.MONDAY -> R.string.weekday_monday
        DayOfWeek.TUESDAY -> R.string.weekday_tuesday
        DayOfWeek.WEDNESDAY -> R.string.weekday_wednesday
        DayOfWeek.THURSDAY -> R.string.weekday_thursday
        DayOfWeek.FRIDAY -> R.string.weekday_friday
        DayOfWeek.SATURDAY -> R.string.weekday_saturday
        DayOfWeek.SUNDAY -> R.string.weekday_sunday
    }
    return "${stringResource(weekdayRes)} ${LotCode.formatDateDisplay(workDate)}"
}
