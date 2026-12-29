package com.keepsake.app.ui.theme

import androidx.compose.ui.graphics.Color

// Core Keepsake palette (strictly preserved)
val MatteBlack = Color(0xFF000000)
val GlassTint = Color(0xFFFFFFFF)
val Bone = Color(0xFFF4F3EE)
val WarmGray = Color(0xFFB1ADA1)
val Terracotta = Color(0xFFB34F2B)

// Extended Material 3 dark surface & container tokens
val PrimaryContainer = Color(0xFF5D1900)
val OnPrimaryContainer = Color(0xFFFFDBD0)
val SurfaceContainer = Color(0xFF0F0F0E)
val SurfaceContainerHigh = Color(0xFF1A1917)
val OutlineVariant = Color(0xFF323028)
val ErrorRed = Color(0xFFBA1A1A)
val OnErrorWhite = Color(0xFFFFFFFF)

// StoryPad × shadcn/ui flat tonal surface tokens
val CardSurface = Color(0xFF131211).copy(alpha = 0.95f)
val DockSurface = Color(0xFF111110).copy(alpha = 0.96f)
val HairlineBorder = Bone.copy(alpha = 0.08f)
val HairlineStrong = Bone.copy(alpha = 0.14f)
val TimelineRail = Bone.copy(alpha = 0.10f)

// Compatibility aliases pointing to calm tonal tokens
val GlassBackingDark = CardSurface
val GlassSheenTop = Color.Transparent
val GlassSheenBottom = Color.Transparent
val GlassSurfaceDark = Color(0xFF181715).copy(alpha = 0.88f)
val GlassBorderDark = HairlineBorder
val GlassRimTopLeft = HairlineBorder
val GlassRimMid = HairlineBorder
val GlassRimBottomRight = HairlineBorder

// Quiet archival dot-matrix & accent tokens
val DotMatrixColorDark = WarmGray.copy(alpha = 0.11f)
val HighlightMatchBg = Terracotta.copy(alpha = 0.28f)
val TerracottaGlow = Terracotta.copy(alpha = 0.14f)
