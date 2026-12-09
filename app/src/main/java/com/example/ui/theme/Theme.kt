package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Immutable
data class SwissSemanticColors(
    val grade5Text: Color,
    val grade5Container: Color,
    val grade4Text: Color,
    val grade4Container: Color,
    val grade3Text: Color,
    val grade3Container: Color,
    val grade2Text: Color,
    val grade2Container: Color,
    val adminAccent: Color,
    val adminContainer: Color,
    val hairline: Color
)

val LocalSwissColors = staticCompositionLocalOf {
    SwissSemanticColors(
        grade5Text = Grade5TextLight,
        grade5Container = Grade5ContainerLight,
        grade4Text = Grade4TextLight,
        grade4Container = Grade4ContainerLight,
        grade3Text = Grade3TextLight,
        grade3Container = Grade3ContainerLight,
        grade2Text = Grade2TextLight,
        grade2Container = Grade2ContainerLight,
        adminAccent = AdminAccentLight,
        adminContainer = AdminContainerLight,
        hairline = SwissHairlineLight
    )
}

private val SwissLightColorScheme = lightColorScheme(
    primary = SwissCobalt,
    onPrimary = Color.White,
    primaryContainer = SwissCobaltLight,
    onPrimaryContainer = Color(0xFF061B66),
    secondary = SwissVermilion,
    onSecondary = Color.White,
    secondaryContainer = SwissVermilionLight,
    onSecondaryContainer = Color(0xFF5D0707),
    tertiary = Color(0xFF146C34),
    onTertiary = Color.White,
    background = SwissAlabaster,
    onBackground = SwissInk,
    surface = SwissPaperWhite,
    onSurface = SwissInk,
    surfaceVariant = SwissPaperMuted,
    onSurfaceVariant = SwissInkSecondary,
    surfaceContainerLowest = SwissPaperWhite,
    surfaceContainerLow = Color(0xFFF4F2EC),
    surfaceContainer = Color(0xFFEEECE5),
    surfaceContainerHigh = Color(0xFFE7E4DC),
    outline = SwissInkSecondary,
    outlineVariant = SwissHairlineLight,
    error = SwissVermilion,
    onError = Color.White
)

private val SwissDarkColorScheme = darkColorScheme(
    primary = SwissCobaltDark,
    onPrimary = Color(0xFF002375),
    primaryContainer = SwissCobaltContainerDark,
    onPrimaryContainer = SwissCobaltLight,
    secondary = SwissVermilionDark,
    onSecondary = Color(0xFF690005),
    secondaryContainer = SwissVermilionContainerDark,
    onSecondaryContainer = SwissVermilionLight,
    tertiary = Grade5TextDark,
    onTertiary = Color(0xFF003919),
    background = SwissObsidian,
    onBackground = SwissPaperOnDark,
    surface = SwissSlateSurface,
    onSurface = SwissPaperOnDark,
    surfaceVariant = SwissSlateElevated,
    onSurfaceVariant = SwissPaperMutedOnDark,
    surfaceContainerLowest = Color(0xFF0B0C0E),
    surfaceContainerLow = SwissSlateSurface,
    surfaceContainer = SwissSlateElevated,
    surfaceContainerHigh = Color(0xFF2B3039),
    outline = SwissPaperMutedOnDark,
    outlineVariant = SwissHairlineDark,
    error = SwissVermilionDark,
    onError = Color(0xFF690005)
)

val SwissShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DnevnikLoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> SwissDarkColorScheme
        else -> SwissLightColorScheme
    }

    val swissSemantic = if (darkTheme) {
        SwissSemanticColors(
            grade5Text = Grade5TextDark,
            grade5Container = Grade5ContainerDark,
            grade4Text = Grade4TextDark,
            grade4Container = Grade4ContainerDark,
            grade3Text = Grade3TextDark,
            grade3Container = Grade3ContainerDark,
            grade2Text = Grade2TextDark,
            grade2Container = Grade2ContainerDark,
            adminAccent = AdminAccentDark,
            adminContainer = AdminContainerDark,
            hairline = SwissHairlineDark
        )
    } else {
        SwissSemanticColors(
            grade5Text = Grade5TextLight,
            grade5Container = Grade5ContainerLight,
            grade4Text = Grade4TextLight,
            grade4Container = Grade4ContainerLight,
            grade3Text = Grade3TextLight,
            grade3Container = Grade3ContainerLight,
            grade2Text = Grade2TextLight,
            grade2Container = Grade2ContainerLight,
            adminAccent = AdminAccentLight,
            adminContainer = AdminContainerLight,
            hairline = SwissHairlineLight
        )
    }

    CompositionLocalProvider(LocalSwissColors provides swissSemantic) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SwissTypography,
            shapes = SwissShapes,
            content = content
        )
    }
}
