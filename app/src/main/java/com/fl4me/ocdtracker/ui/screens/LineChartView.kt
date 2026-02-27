package com.fl4me.ocdtracker.ui.screens

import android.graphics.Color
import android.view.ViewGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.Description
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.ValueFormatter
import java.time.format.DateTimeFormatter
import java.time.LocalDate
import androidx.compose.ui.graphics.toArgb
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import com.fl4me.ocdtracker.ui.components.DateValueMarkerView
import com.github.mikephil.charting.highlight.Highlight
import com.github.mikephil.charting.listener.OnChartValueSelectedListener

@Composable
fun LineChartView(
    modifier: Modifier = Modifier,
    dataPoints: List<Pair<LocalDate, Float>>,
    chartTitle: String,
    lineColor: Int = Color.BLUE,
    labelTextColor: Int = MaterialTheme.colorScheme.onSurface.toArgb(),
    dateFormat: String = "MM/dd/yyyy",
    onChartReady: ((LineChart) -> Unit)? = null
) {
    // Insert a LineChart view inside Compose
    AndroidView(
        modifier = modifier,
        factory = { context ->
            // Create a LineChart instance and configure it
            LineChart(context).apply {
                // Width fills the parent, and the height is 600 pixels
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    600
                )
                // Enable touch and zoom interactions
                setTouchEnabled(true)
                setPinchZoom(true)
                // Disable grid background
                setDrawGridBackground(false)
                // Add space above the chart content area
                setExtraOffsets(0f, 0f, 0f, 0f)
                // Prevent clipping within padding
                setClipToPadding(false)
                setClipChildren(false)
                // Set the chart's title
                description = Description().apply { text = chartTitle }
                // Hide the legend
                legend.isEnabled = false

                setOnTouchListener { view, event ->
                    view.parent?.requestDisallowInterceptTouchEvent(true)
                    false
                }

                // x-axis setup
                xAxis.apply {
                    // Position the x-axis at the bottom
                    position = XAxis.XAxisPosition.BOTTOM
                    // Hide grid lines
                    setDrawGridLines(false)
                    // Set the spacing between values to 1
                    granularity = 1f
                    // Rotate the labels to -45°
                    labelRotationAngle = -45f
                }

                // Disable the right y-axis
                axisRight.isEnabled = false

                // Configure the y-axis to show values from 0 to 10 with a step of 1
                axisLeft.apply {
                    axisMinimum = 0f
                    axisMaximum = 10f
                    granularity = 1f
                }

                setOnChartValueSelectedListener(object : OnChartValueSelectedListener {
                    override fun onValueSelected(e: Entry?, h: Highlight?) {
                        highlightValue(h)
                        invalidate()
                    }

                    override fun onNothingSelected() {
                        highlightValue(null)
                    }
                })

                onChartReady?.invoke(this)
            }
        },
        // Update the chart's data dynamically whenever dataPoints changes
        update = { chart ->
            // Convert each dataPoint to an Entry, using the index as the x-value
            val entries = dataPoints.mapIndexed { index, (date, value) ->
                Entry(index.toFloat(), value)
            }

            // Create a line dataset and add styling
            val dataSet = LineDataSet(entries, chartTitle).apply {
                color = lineColor
                valueTextColor = labelTextColor
                lineWidth = 2f
                circleRadius = 4f
                setDrawValues(false)
                setDrawCircles(true)
                mode = LineDataSet.Mode.CUBIC_BEZIER
                cubicIntensity = 0.1f
            }

            // Set the chart's data
            chart.data = LineData(dataSet)

            // Date formatter for the x-axis to display dates instead of index numbers
            val formatter = object : ValueFormatter() {
                private val dateFormatter = DateTimeFormatter.ofPattern(dateFormat)
                override fun getFormattedValue(value: Float): String {
                    val index = value.toInt()
                    return if (index in dataPoints.indices) {
                        dataPoints[index].first.format(dateFormatter)
                    } else {
                        ""
                    }
                }
            }

            chart.xAxis.apply {
                valueFormatter = formatter
                textColor = labelTextColor
            }

            chart.axisLeft.apply {
                axisMinimum = 0f
                axisMaximum = 10f
                granularity = 1f
                textColor = labelTextColor
            }

            chart.xAxis.valueFormatter = formatter

            val marker = DateValueMarkerView(chart.context, dataPoints, dateFormat)
            marker.chartView = chart
            chart.marker = marker

            // Add axis labels using Description (MPAndroidChart does not have direct axis titles)
            chart.description.text = "" // clear default description

            // Workaround: You can add labels manually via extra views in Compose or use markers.

            chart.notifyDataSetChanged()

            chart.setViewPortOffsets(30f, 70f, 30f, 30f)

            chart.invalidate()
        }
    )
}