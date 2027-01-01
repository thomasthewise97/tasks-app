package app.tasks.domain

object AppLayout {
    const val WIDE_MIN_DP = 600f
    const val CORNER_SAFE_DP = 20f

    fun usesWideLayout(widthDp: Float): Boolean = widthDp >= WIDE_MIN_DP

    fun usesNavigationRail(widthDp: Float): Boolean = usesWideLayout(widthDp)

    fun usesListDetail(widthDp: Float): Boolean = usesWideLayout(widthDp)

    fun extraBottomPaddingDp(gestureInsetDp: Float, cornerSafeDp: Float = CORNER_SAFE_DP): Float =
        gestureInsetDp.coerceAtLeast(0f) + cornerSafeDp.coerceAtLeast(0f)
}
