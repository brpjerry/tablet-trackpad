package dev.tablettrackpad.overlay

import android.os.SystemClock
import android.view.MotionEvent
import android.view.View.MeasureSpec
import androidx.test.core.app.ApplicationProvider
import dev.tablettrackpad.core.TouchAction
import dev.tablettrackpad.core.TouchPoint
import dev.tablettrackpad.settings.ScrollZoneSide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TrackpadViewTest {
    private val touched = mutableListOf<String>()

    private fun pad(width: Int, height: Int) = TrackpadView(ApplicationProvider.getApplicationContext()).apply {
        measure(
            MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY),
        )
        layout(0, 0, width, height)
        callbacks = object : TrackpadView.Callbacks {
            override fun onPadTouch(action: TouchAction, changedId: Int, touches: List<TouchPoint>, timeMs: Long) {
                if (action == TouchAction.DOWN) touched += "pad"
            }
            override fun onResizeEnd() {
                touched += "resize"
            }
            override fun onTouchActivity(touching: Boolean) = Unit
            override fun onInjectedTouch() = Unit
            override fun edgeZoneAt(rawX: Float, rawY: Float): Boolean? = null
            override fun onEdgeSwipe(isLeft: Boolean) = Unit
            override fun onMoveBy(dx: Float, dy: Float) = Unit
            override fun onMoveEnd() = Unit
            override fun onResizeBy(dx: Float, dy: Float) = Unit
            override fun onHideClicked() = Unit
            override fun onSettingsClicked() = Unit
        }
    }

    private fun TrackpadView.touch(x: Float, y: Float) {
        val now = SystemClock.uptimeMillis()
        for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
            val event = MotionEvent.obtain(now, now, action, x, y, 0)
            onTouchEvent(event)
            event.recycle()
        }
    }

    // Bugs caught: 0, False positives: 0
    @Test
    fun bottomZoneRunsAlongTheBottomOnlyWhileItIsOn() {
        val view = pad(500, 400)
        assertFalse(view.inHorizontalScrollZone(250f, 399f))
        view.horizontalScrollZone = true
        for (x in listOf(1f, 250f, 499f)) assertTrue("x $x", view.inHorizontalScrollZone(x, 399f))
        assertFalse(view.inHorizontalScrollZone(250f, 200f))
    }

    // Bugs caught: 0, False positives: 0
    @Test
    fun bottomZoneLeavesMostOfASmallPadForThePointer() {
        val view = pad(200, 120)
        view.horizontalScrollZone = true
        // A quarter of the surface, which starts below the 34 dp top bar.
        val top = 120 - (120 - 34 * view.resources.displayMetrics.density) / 4
        assertFalse(view.inHorizontalScrollZone(100f, top - 1))
        assertTrue(view.inHorizontalScrollZone(100f, top + 1))
    }

    // Bugs caught: 0, False positives: 0
    @Test
    fun zonesShareTheirCornerAroundTheResizeGrip() {
        val view = pad(500, 400)
        view.horizontalScrollZone = true
        view.scrollZone = ScrollZoneSide.RIGHT
        assertTrue(view.inScrollZone(455f, 355f) && view.inHorizontalScrollZone(455f, 355f))
        view.touch(495f, 395f)
        view.touch(250f, 395f)
        assertEquals(listOf("resize", "pad"), touched)
    }
}
