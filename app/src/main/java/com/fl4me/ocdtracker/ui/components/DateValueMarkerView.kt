package com.fl4me.ocdtracker.ui.components

import android.content.Context
import android.widget.TextView
import com.fl4me.ocdtracker.R
import com.github.mikephil.charting.components.MarkerView
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.highlight.Highlight
import com.github.mikephil.charting.utils.MPPointF
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class DateValueMarkerView(
    context: Context,
    private val dataPoints: List<Pair<LocalDate, Float>>,
    private val dateFormat: String
) : MarkerView(context, R.layout.marker_view_layout) {

    private val textView: TextView = findViewById(R.id.marker_text)
    private val formatter = DateTimeFormatter.ofPattern(dateFormat)

    override fun refreshContent(e: Entry?, highlight: Highlight?) {
        e?.let {
            val index = e.x.toInt()
            if (index in dataPoints.indices) {
                val (date, value) = dataPoints[index]
                val formattedDate = date.format(formatter)
                val roundedValue = value.toInt()
                textView.text = "Date: $formattedDate\nSuccess rating: ${roundedValue}"
            }
        }
        super.refreshContent(e, highlight)
    }

    override fun getOffset(): MPPointF = MPPointF(-(width / 2f), -height.toFloat())
}